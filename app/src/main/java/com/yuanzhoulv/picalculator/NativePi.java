package com.yuanzhoulv.picalculator;

/**
 * JNI bridge to native C pi computation (libpicore.so).
 * Falls back to Java SpigotPiCalculator if native library is unavailable.
 */
public class NativePi {

    private static boolean nativeAvailable = false;

    static {
        try {
            System.loadLibrary("picore");
            nativeAvailable = true;
        } catch (UnsatisfiedLinkError e) {
            nativeAvailable = false;
        }
    }

    public static boolean isAvailable() {
        return nativeAvailable;
    }

    /**
     * Compute pi using native C spigot algorithm.
     * @param digits   number of decimal digits
     * @param callback object with onProgress(int,int) and onComplete(int)
     * @return pi string like "3.14159..."
     */
    public static native String nativeComputePi(int digits, Object callback);

    /** Signal the native computation to stop at the next check point. */
    public static native void nativeRequestStop();
}
