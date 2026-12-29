#define DISCORDPP_IMPLEMENTATION
#if __has_include(<discord_partner_sdk/discordpp.h>)
#include <discord_partner_sdk/discordpp.h>
#else
#include <discordpp.h>
#endif
#include <android/log.h>
#include <jni.h>
#include <memory>
#include <string>

// APPLICATION_ID is set by the build (-PdiscordAppId=...)
static std::shared_ptr<discordpp::Client> client;

static std::string str(JNIEnv *env, jstring s) {
    const char *c = env->GetStringUTFChars(s, nullptr);
    std::string out(c);
    env->ReleaseStringUTFChars(s, c);
    return out;
}

extern "C" JNIEXPORT void JNICALL
Java_dev_blink_Rpc_update(JNIEnv *env, jobject, jstring details, jstring state,
                          jstring image, jlong start) {
    if (!client) {
        client = std::make_shared<discordpp::Client>();
        client->SetApplicationId(APPLICATION_ID);
    }
    discordpp::Activity activity;
    activity.SetType(discordpp::ActivityTypes::Playing);
    activity.SetName("OpenCode");
    activity.SetDetails(str(env, details));
    activity.SetState(str(env, state));

    discordpp::ActivityAssets assets;
    assets.SetLargeImage(str(env, image));
    assets.SetLargeText("Blink");
    activity.SetAssets(assets);

    if (start > 0) {
        discordpp::ActivityTimestamps times;
        times.SetStart(static_cast<uint64_t>(start));
        activity.SetTimestamps(times);
    }
    client->UpdateRichPresence(activity, [](const discordpp::ClientResult &r) {
        if (!r.Successful())
            __android_log_print(ANDROID_LOG_WARN, "Blink", "%s", r.ToString().c_str());
    });
}

extern "C" JNIEXPORT void JNICALL Java_dev_blink_Rpc_pump(JNIEnv *, jobject) {
    discordpp::RunCallbacks();
}

extern "C" JNIEXPORT void JNICALL Java_dev_blink_Rpc_clear(JNIEnv *, jobject) {
    if (client) client->ClearRichPresence();
}
