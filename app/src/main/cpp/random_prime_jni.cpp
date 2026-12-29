#include <jni.h>
#include <string>
#include "ppf_engine.h"

// Dedicated Android random-card engine. The same parameters as the iOS C API
// and the validated diagnostic APK; other cards retain their original engine.
extern "C" JNIEXPORT jboolean JNICALL
Java_com_primeprofast_app_RandomPrimeNative_start(JNIEnv* env, jclass, jint bits,
        jint quantity, jint threads, jstring file, jboolean certified) {
    if (!file || bits < 13 || bits > 33000 || quantity < 1 || quantity > 50 ||
        threads < 1 || threads > 8) return JNI_FALSE;
    const char* path = env->GetStringUTFChars(file, nullptr);
    if (!path) return JNI_FALSE;
    std::string output;
    try { output.assign(path); }
    catch (...) { env->ReleaseStringUTFChars(file, path); return JNI_FALSE; }
    env->ReleaseStringUTFChars(file, path);
    if (output.empty()) return JNI_FALSE;
    try {
        ppf::iniciar_geracao_primos_gigantes_job(bits, quantity, threads, output,
                bits <= 8192, true, certified == JNI_TRUE);
        return JNI_TRUE;
    } catch (...) { return JNI_FALSE; }
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_primeprofast_app_RandomPrimeNative_done(JNIEnv*, jclass) {
    return ppf::geracao_primos_gigantes_job_concluido() ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_primeprofast_app_RandomPrimeNative_status(JNIEnv* env, jclass) {
    return env->NewStringUTF(ppf::obter_status_geracao_primos_gigantes_job().c_str());
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_primeprofast_app_RandomPrimeNative_result(JNIEnv* env, jclass) {
    return env->NewStringUTF(ppf::obter_resultado_geracao_primos_gigantes_job().c_str());
}

extern "C" JNIEXPORT void JNICALL
Java_com_primeprofast_app_RandomPrimeNative_cancel(JNIEnv*, jclass) {
    ppf::cancelar_geracao_primos_gigantes_job();
}
