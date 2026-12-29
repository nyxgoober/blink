import { Plugin } from "@opencode/plugin"
import { appendFileSync } from "node:fs"

const APP_URL = "http://127.0.0.1:47800/state" // the Android app listens here
const LOG = process.env.HOME + "/blink-state.log"
const HIDE_TITLE = false
const ERROR_MS = 10_000

type S = { title: string; tokens: number; workedMs: number; busySince?: number }

// adds up every number in the token usage object (input, output, cache...)
const count = (v: unknown): number =>
  typeof v === "number" ? v
  : v && typeof v === "object" ? Object.values(v).reduce((a: number, b) => a + count(b), 0)
  : 0

export default Plugin.define({
  id: "blink",
  async setup(ctx) {
    const sessions = new Map<string, S>()
    let current: string | undefined
    let errorUntil = 0
    let timer: ReturnType<typeof setTimeout> | undefined

    const get = (id: string) => {
      let s = sessions.get(id)
      if (!s) sessions.set(id, (s = { title: "OpenCode", tokens: 0, workedMs: 0 }))
      return s
    }

    const send = async () => {
      if (!current) return
      const s = get(current)
      const now = Date.now()
      const body = JSON.stringify({
        state: now < errorUntil ? "error" : s.busySince ? "working" : "idle",
        title: HIDE_TITLE ? "OpenCode" : s.title,
        tokens: s.tokens,
        workedMs: s.workedMs + (s.busySince ? now - s.busySince : 0),
      })
      try { appendFileSync(LOG, body + "\n") } catch {}
      try {
        await fetch(APP_URL, { method: "POST", body, signal: AbortSignal.timeout(1000) })
      } catch {} // app not running yet: ignore
    }

    const showError = () => {
      errorUntil = Date.now() + ERROR_MS
      clearTimeout(timer)
      timer = setTimeout(() => void send(), ERROR_MS + 100)
      void send()
    }

    const refreshTitle = async (id: string) => {
      try {
        const info = await ctx.session.get({ sessionID: id })
        get(id).title = info.title || "OpenCode"
        if (info.tokens) get(id).tokens = count(info.tokens)
      } catch {}
    }

    await ctx.tool.hook("execute.after", (e) => {
      if (e.status === "error") showError()
    })

    const stop = new AbortController()
    void (async () => {
      for await (const ev of ctx.event.subscribe({ signal: stop.signal })) {
        const data = (ev as any).data
        const id: string | undefined = data?.sessionID
        if (!id) continue
        const type: string = ev.type
        if (type === "session.execution.started") {
          current = id
          get(id).busySince ??= Date.now()
        } else if (/^session\.execution\.(succeeded|failed|interrupted)$/.test(type)) {
          const s = get(id)
          if (s.busySince) s.workedMs += Date.now() - s.busySince
          s.busySince = undefined
          if (type.endsWith("failed")) { current = id; showError(); continue }
        } else if (type === "session.step.ended" || type === "session.step.failed") {
          // the total comes from the session record in refreshTitle
        } else if (type !== "session.renamed") continue
        await refreshTitle(id)
        await send()
      }
    })().catch((err) => { try { appendFileSync(LOG, "stream error " + err + "\n") } catch {} })

    return () => { stop.abort(); clearTimeout(timer) }
  },
})
