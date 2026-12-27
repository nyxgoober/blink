package dev.blink

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.TextView
import com.discord.socialsdk.DiscordSocialSdkInit

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DiscordSocialSdkInit.setEngineActivity(this)
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        setContentView(TextView(this).apply {
            text = "Blink is listening on 127.0.0.1:47800"
            setPadding(48, 96, 48, 48)
        })
        startForegroundService(Intent(this, BlinkService::class.java))
    }
}
