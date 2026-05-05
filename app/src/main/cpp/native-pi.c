/**
 * Native C pi computation using the Rabinowitz-Wagon spigot algorithm.
 * Pure integer arithmetic — much faster than Java BigDecimal.
 *
 * Build: Android NDK 26+ with CMake 3.22+
 */
#include <stdint.h>
#include <stdlib.h>
#include <string.h>
#include <jni.h>
#include <android/log.h>

#include <stdatomic.h>

#define TAG "PiCore"
#define LOGD(...) __android_log_print(ANDROID_LOG_DEBUG, TAG, __VA_ARGS__)

// Global stop flag — set by nativeRequestStop()
static atomic_int g_stopFlag = 0;

JNIEXPORT void JNICALL
Java_com_yuanzhoulv_picalculator_NativePi_nativeRequestStop(
    JNIEnv *env, jclass clazz) {
    atomic_store(&g_stopFlag, 1);
    LOGD("PiCore: stop requested");
}

/**
 * Spigot algorithm for pi digits.
 * Pure integer arithmetic — O(n²) but very fast in native C.
 * Checks g_stopFlag periodically to support cancellation.
 */
JNIEXPORT jstring JNICALL
Java_com_yuanzhoulv_picalculator_NativePi_nativeComputePi(
    JNIEnv *env, jclass clazz, jint digits, jobject callback) {

    atomic_store(&g_stopFlag, 0);  // reset stop flag

    jclass cbClass = (*env)->GetObjectClass(env, callback);
    jmethodID onProgress = (*env)->GetMethodID(env, cbClass, "onProgress", "(II)V");
    jmethodID onComplete  = (*env)->GetMethodID(env, cbClass, "onComplete", "(I)V");
    jmethodID onStopped   = (*env)->GetMethodID(env, cbClass, "onStopped", "(II)V");

    int n = digits;
    // Array length formula from the spigot algorithm
    int len = (10 * n) / 3 + 2;
    int *a = (int *)calloc(len, sizeof(int));
    if (!a) return (*env)->NewStringUTF(env, "3.14");

    // Initialize with 2
    for (int i = 0; i < len; i++) a[i] = 2;

    // Output buffer
    char *result = (char *)malloc(n + 3);
    if (!result) { free(a); return (*env)->NewStringUTF(env, "3.14"); }
    result[0] = '3'; result[1] = '.'; result[2] = '\0';
    int outPos = 2;

    // Predigit buffer
    int *pre = (int *)malloc(n * sizeof(int));
    int preCount = 0;

    // Get callback method IDs
    // (already done above)

    for (int m = 0; m < n; m++) {
        // Check stop flag every 100 iterations
        if (m % 100 == 0) {
            if (atomic_load(&g_stopFlag)) {
                result[outPos] = '\0';
                if (onStopped) {
                    int committed = outPos - 2;
                    (*env)->CallVoidMethod(env, callback, onStopped, committed, n);
                }
                LOGD("PiCore: stopped at %d digits", outPos - 2);
                jstring jresult = (*env)->NewStringUTF(env, result);
                free(pre);
                free(result);
                free(a);
                return jresult;
            }
            // Progress callback
            if (onProgress) {
                int committed = outPos - 2;
                (*env)->CallVoidMethod(env, callback, onProgress, committed, n);
            }
        }

        // === Core spigot computation ===
        // Multiply all entries by 10
        for (int j = 0; j < len; j++) a[j] *= 10;

        // Carry from right to left
        int carry = 0;
        for (int j = len - 1; j > 0; j--) {
            int denom = 2 * j + 1;
            int sum = a[j] + carry * 10;
            carry = sum / denom;
            a[j] = sum - carry * denom;
        }

        // Extract digit from position 0
        int a0 = a[0] + carry * 10;
        int q = a0 / 10;
        a[0] = a0 - q * 10;

        // Handle predigits
        if (q < 9) {
            for (int i = 0; i < preCount; i++)
                result[outPos++] = (char)('0' + pre[i]);
            preCount = 0;
            result[outPos++] = (char)('0' + q);
        } else if (q == 9) {
            pre[preCount++] = 9;
        } else { // q == 10
            for (int i = 0; i < preCount; i++)
                result[outPos++] = '0';
            preCount = 0;
            result[outPos++] = '0';
        }
    }

    // Flush remaining predigits
    for (int i = 0; i < preCount; i++) {
        result[outPos++] = (char)('0' + pre[i]);
    }
    result[outPos] = '\0';

    if (onComplete) {
        (*env)->CallVoidMethod(env, callback, onComplete, n);
    }

    jstring jresult = (*env)->NewStringUTF(env, result);

    free(pre);
    free(result);
    free(a);

    LOGD("PiCore: computed %d digits, length=%d", n, outPos);
    return jresult;
}
