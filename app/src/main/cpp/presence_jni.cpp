// Thin bridge between Kotlin and the Discord Social SDK (C++).
// All SDK calls are made from one Kotlin thread; status is read from others under g_mu.
#include <jni.h>
#include <android/log.h>
#include <memory>
#include <mutex>
#include <string>

#define DISCORDPP_IMPLEMENTATION
#include "discordpp.h"

#define TAG "pvppresence"

static std::shared_ptr<discordpp::Client> g_client;
static std::mutex g_mu;
static std::string g_status = "starting";
static std::string g_error;
static std::string g_tokens;   // "access\nrefresh", handed to Kotlin once
static uint64_t g_app = 0;

static void setStatus(const std::string& s) { std::lock_guard<std::mutex> l(g_mu); g_status = s; }
static void setError(const std::string& s) {
    __android_log_print(ANDROID_LOG_WARN, TAG, "%s", s.c_str());
    std::lock_guard<std::mutex> l(g_mu);
    g_error = s;
}
static void clearError() { std::lock_guard<std::mutex> l(g_mu); g_error.clear(); }

static std::string jstr(JNIEnv* e, jstring s) {
    if (!s) return "";
    const char* c = e->GetStringUTFChars(s, nullptr);
    std::string r(c ? c : "");
    if (c) e->ReleaseStringUTFChars(s, c);
    return r;
}

// access/refresh token received -> hand to Kotlin for saving, give to the SDK, connect
static void onTokens(const std::string& access, const std::string& refresh) {
    {
        std::lock_guard<std::mutex> l(g_mu);
        g_tokens = access + "\n" + refresh;
    }
    g_client->UpdateToken(discordpp::AuthorizationTokenType::Bearer, access,
                          [](discordpp::ClientResult r) {
                              if (r.Successful()) {
                                  clearError();
                                  g_client->Connect();
                              } else {
                                  setError("UpdateToken: " + r.Error());
                              }
                          });
}

// Sends the presence. If Discord rejects it because the image key was never uploaded to the application's
// art assets, it is sent again without an image so the status still shows.
static void sendPresence(const std::string& details, const std::string& state, uint64_t startMs,
                         const std::string& key, const std::string& text, const std::string& note) {
    discordpp::Activity a;
    a.SetType(discordpp::ActivityTypes::Playing);
    a.SetDetails(details);
    a.SetState(state);
    a.SetStatusDisplayType(discordpp::StatusDisplayTypes::Details);   // status line shows the launcher name
    discordpp::ActivityTimestamps ts;
    ts.SetStart(startMs);
    a.SetTimestamps(ts);
    if (!key.empty()) {
        discordpp::ActivityAssets as;
        as.SetLargeImage(key);
        as.SetLargeText(text);
        a.SetAssets(as);
    }
    g_client->UpdateRichPresence(std::move(a), [=](discordpp::ClientResult r) {
        if (r.Successful()) {
            if (!note.empty()) setError(note);
            return;
        }
        if (!key.empty()) {
            sendPresence(details, state, startMs, "", "",
                         "no image '" + key + "' in your Discord app (upload an art asset with that name for a logo)");
            return;
        }
        setError("Presence: " + r.Error());
    });
}

extern "C" {

JNIEXPORT jboolean JNICALL
Java_dev_pvppresence_app_DiscordBridge_nativeInit(JNIEnv*, jobject, jlong appId) {
    if (g_client) return JNI_TRUE;
    g_app = static_cast<uint64_t>(appId);
    g_client = std::make_shared<discordpp::Client>();
    g_client->SetApplicationId(g_app);
    g_client->AddLogCallback(
        [](std::string msg, discordpp::LoggingSeverity) {
            __android_log_print(ANDROID_LOG_INFO, TAG, "sdk: %s", msg.c_str());
        },
        discordpp::LoggingSeverity::Warning);
    g_client->SetStatusChangedCallback(
        [](discordpp::Client::Status s, discordpp::Client::Error e, int32_t detail) {
            setStatus(discordpp::Client::StatusToString(s));
            if (static_cast<int>(e) != 0) {
                setError("connection error " + std::to_string(static_cast<int>(e)) + " / " + std::to_string(detail));
            }
        });
    setStatus("signed out");
    return JNI_TRUE;
}

JNIEXPORT void JNICALL
Java_dev_pvppresence_app_DiscordBridge_nativeRunCallbacks(JNIEnv*, jobject) {
    discordpp::RunCallbacks();
}

// Starts the Discord login (browser or Discord app). The user comes back through AuthenticationActivity.
JNIEXPORT void JNICALL
Java_dev_pvppresence_app_DiscordBridge_nativeAuthorize(JNIEnv*, jobject) {
    if (!g_client) return;
    auto verifier = g_client->CreateAuthorizationCodeVerifier();
    discordpp::AuthorizationArgs args;
    args.SetClientId(g_app);
    args.SetScopes(discordpp::Client::GetDefaultPresenceScopes());
    args.SetCodeChallenge(verifier.Challenge());
    setStatus("waiting for Discord login");
    clearError();
    g_client->Authorize(args, [verifier](discordpp::ClientResult result, std::string code, std::string redirectUri) {
        if (!result.Successful()) {
            setStatus("signed out");
            setError("Login: " + result.Error());
            return;
        }
        g_client->GetToken(g_app, code, verifier.Verifier(), redirectUri,
                           [](discordpp::ClientResult r, std::string access, std::string refresh,
                              discordpp::AuthorizationTokenType, int32_t, std::string) {
                               if (!r.Successful()) {
                                   setStatus("signed out");
                                   setError("Token: " + r.Error());
                                   return;
                               }
                               onTokens(access, refresh);
                           });
    });
}

// Use a saved refresh token to get fresh tokens, then connect.
JNIEXPORT void JNICALL
Java_dev_pvppresence_app_DiscordBridge_nativeRefresh(JNIEnv* env, jobject, jstring refreshToken) {
    if (!g_client) return;
    std::string rt = jstr(env, refreshToken);
    setStatus("signing in");
    g_client->RefreshToken(g_app, rt,
                           [](discordpp::ClientResult r, std::string access, std::string refresh,
                              discordpp::AuthorizationTokenType, int32_t, std::string) {
                               if (!r.Successful()) {
                                   setStatus("signed out");
                                   setError("Refresh: " + r.Error());
                                   return;
                               }
                               onTokens(access, refresh);
                           });
}

JNIEXPORT void JNICALL
Java_dev_pvppresence_app_DiscordBridge_nativeSetPresence(JNIEnv* env, jobject, jstring details, jstring state,
                                                         jlong startMs, jstring imageKey, jstring imageText) {
    if (!g_client) return;
    sendPresence(jstr(env, details), jstr(env, state), static_cast<uint64_t>(startMs),
                 jstr(env, imageKey), jstr(env, imageText), "");
}

JNIEXPORT void JNICALL
Java_dev_pvppresence_app_DiscordBridge_nativeClear(JNIEnv*, jobject) {
    if (g_client) g_client->ClearRichPresence();
}

JNIEXPORT void JNICALL
Java_dev_pvppresence_app_DiscordBridge_nativeDisconnect(JNIEnv*, jobject) {
    if (!g_client) return;
    g_client->ClearRichPresence();
    g_client->Disconnect();
    setStatus("signed out");
}

JNIEXPORT jstring JNICALL
Java_dev_pvppresence_app_DiscordBridge_nativeStatus(JNIEnv* env, jobject) {
    std::lock_guard<std::mutex> l(g_mu);
    return env->NewStringUTF(g_status.c_str());
}

JNIEXPORT jstring JNICALL
Java_dev_pvppresence_app_DiscordBridge_nativeLastError(JNIEnv* env, jobject) {
    std::lock_guard<std::mutex> l(g_mu);
    return env->NewStringUTF(g_error.c_str());
}

// Returns "access\nrefresh" once after a successful login, otherwise null.
JNIEXPORT jstring JNICALL
Java_dev_pvppresence_app_DiscordBridge_nativeTakeTokens(JNIEnv* env, jobject) {
    std::lock_guard<std::mutex> l(g_mu);
    if (g_tokens.empty()) return nullptr;
    jstring s = env->NewStringUTF(g_tokens.c_str());
    g_tokens.clear();
    return s;
}

}  // extern "C"
