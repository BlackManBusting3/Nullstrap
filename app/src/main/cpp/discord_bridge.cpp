#define DISCORDPP_IMPLEMENTATION
#include <discordpp.h>
#include <jni.h>
#include <memory>
#include <queue>
#include <string>

namespace {
std::shared_ptr<discordpp::Client> client;
std::queue<std::string> results;

std::string text(JNIEnv* env, jobjectArray values, int index) {
    auto value = static_cast<jstring>(env->GetObjectArrayElement(values, index));
    if (!value) return {};
    const char* chars = env->GetStringUTFChars(value, nullptr);
    std::string result = chars ? chars : "";
    if (chars) env->ReleaseStringUTFChars(value, chars);
    env->DeleteLocalRef(value);
    return result;
}

std::string hoverText(JNIEnv* env, jobjectArray values, int index) {
    auto value = static_cast<jstring>(env->GetObjectArrayElement(values, index));
    if (!value) return {};
    const auto length = env->GetStringLength(value);
    env->DeleteLocalRef(value);
    return length >= 2 && length <= 128 ? text(env, values, index) : std::string{};
}
}

extern "C" JNIEXPORT void JNICALL
Java_com_chevstrap_rbx_integrations_DiscordSocialPresence_nativeStart(JNIEnv*, jobject, jlong appId) {
    if (client) return;
    client = std::make_shared<discordpp::Client>();
    client->SetApplicationId(static_cast<uint64_t>(appId));
}

extern "C" JNIEXPORT void JNICALL
Java_com_chevstrap_rbx_integrations_DiscordSocialPresence_nativeUpdate(
    JNIEnv* env, jobject, jobjectArray values, jlong start, jlong end, jlong requestId) {
    if (!client) return;
    discordpp::Activity activity;
    activity.SetType(discordpp::ActivityTypes::Playing);
    activity.SetName(text(env, values, 0));
    activity.SetDetails(text(env, values, 1));
    activity.SetState(text(env, values, 2));
    discordpp::ActivityAssets assets;
    auto largeImage = text(env, values, 3);
    auto largeText = hoverText(env, values, 4);
    auto smallImage = text(env, values, 5);
    auto smallText = hoverText(env, values, 6);
    if (!largeImage.empty()) assets.SetLargeImage(largeImage);
    if (!largeText.empty()) assets.SetLargeText(largeText);
    if (!smallImage.empty()) assets.SetSmallImage(smallImage);
    if (!smallText.empty()) assets.SetSmallText(smallText);
    activity.SetAssets(assets);
    if (start > 0 || end > 0) {
        discordpp::ActivityTimestamps timestamps;
        if (start > 0) timestamps.SetStart(start);
        if (end > 0) timestamps.SetEnd(end);
        activity.SetTimestamps(timestamps);
    }
    for (int i = 7; i < 11; i += 2) {
        auto label = text(env, values, i);
        auto url = text(env, values, i + 1);
        if (!label.empty() && !url.empty()) {
            discordpp::ActivityButton button;
            button.SetLabel(label);
            button.SetUrl(url);
            activity.AddButton(button);
        }
    }
    client->UpdateRichPresence(activity, [requestId](discordpp::ClientResult result) {
        results.push(std::to_string(requestId) + ":" +
            (result.Successful() ? "OK" : result.Error()));
    });
}

extern "C" JNIEXPORT void JNICALL
Java_com_chevstrap_rbx_integrations_DiscordSocialPresence_nativeClear(JNIEnv*, jobject) {
    if (client) client->ClearRichPresence();
}

extern "C" JNIEXPORT void JNICALL
Java_com_chevstrap_rbx_integrations_DiscordSocialPresence_nativeStop(JNIEnv*, jobject) {
    if (client) client->ClearRichPresence();
    client.reset();
    while (!results.empty()) results.pop();
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_chevstrap_rbx_integrations_DiscordSocialPresence_nativePoll(JNIEnv* env, jobject) {
    discordpp::RunCallbacks();
    if (results.empty()) return nullptr;
    auto result = results.front();
    results.pop();
    return env->NewStringUTF(result.c_str());
}
