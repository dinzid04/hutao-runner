#include <jni.h>
#include <string>
#include <vector>
#include <cstdlib>
#include <cstring>
#include <unistd.h>
#include <pthread.h>
#include <android/log.h>
#include "node.h"

#define LOG_TAG "HuTaoNode"

static int pfdStdout[2];
static int pfdStderr[2];

static void* redirectLogThread(void* arg) {
    int fd = *static_cast<int*>(arg);
    char buf[2048];
    ssize_t n;
    while ((n = read(fd, buf, sizeof(buf) - 1)) > 0) {
        buf[n] = '\0';
        __android_log_print(ANDROID_LOG_INFO, LOG_TAG, "%s", buf);
    }
    return nullptr;
}

static void startStdioRedirect() {
    if (pipe(pfdStdout) == 0) {
        dup2(pfdStdout[1], STDOUT_FILENO);
        setvbuf(stdout, nullptr, _IONBF, 0);
        pthread_t t;
        pthread_create(&t, nullptr, redirectLogThread, &pfdStdout[0]);
        pthread_detach(t);
    }
    if (pipe(pfdStderr) == 0) {
        dup2(pfdStderr[1], STDERR_FILENO);
        setvbuf(stderr, nullptr, _IONBF, 0);
        pthread_t t;
        pthread_create(&t, nullptr, redirectLogThread, &pfdStderr[0]);
        pthread_detach(t);
    }
}

extern "C" JNIEXPORT void JNICALL
Java_id_dinzid_hutaorunner_runtime_NodeBridge_setEnv(
    JNIEnv* env,
    jobject,
    jstring key,
    jstring value
) {
    const char* k = env->GetStringUTFChars(key, nullptr);
    const char* v = env->GetStringUTFChars(value, nullptr);
    if (k && v) {
        setenv(k, v, 1);
    }
    if (k) env->ReleaseStringUTFChars(key, k);
    if (v) env->ReleaseStringUTFChars(value, v);
}

extern "C" JNIEXPORT jint JNICALL
Java_id_dinzid_hutaorunner_runtime_NodeBridge_startNodeWithArguments(
    JNIEnv* env,
    jobject,
    jobjectArray arguments
) {
    startStdioRedirect();

    jsize argCount = env->GetArrayLength(arguments);
    std::vector<std::string> storage;
    storage.reserve(static_cast<size_t>(argCount));

    size_t totalBytes = 0;
    for (jsize i = 0; i < argCount; i++) {
        auto jstr = static_cast<jstring>(env->GetObjectArrayElement(arguments, i));
        const char* chars = env->GetStringUTFChars(jstr, nullptr);
        storage.emplace_back(chars ? chars : "");
        totalBytes += storage.back().size() + 1;
        if (chars) env->ReleaseStringUTFChars(jstr, chars);
        env->DeleteLocalRef(jstr);
    }

    std::vector<char> contiguous(totalBytes);
    std::vector<char*> argv(static_cast<size_t>(argCount));

    char* cursor = contiguous.data();
    for (size_t i = 0; i < storage.size(); i++) {
        argv[i] = cursor;
        memcpy(cursor, storage[i].c_str(), storage[i].size() + 1);
        cursor += storage[i].size() + 1;
    }

    return static_cast<jint>(node::Start(static_cast<int>(argv.size()), argv.data()));
}
