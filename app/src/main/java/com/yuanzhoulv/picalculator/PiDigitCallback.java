package com.yuanzhoulv.picalculator;

public interface PiDigitCallback {
    /** Progress update with estimated correct digits so far */
    void onProgress(int digitsComputed, int totalDigits);

    /** Computation complete */
    void onComplete(int totalDigits, long elapsedMillis);

    /** Computation stopped by user */
    void onStopped(int digitsComputed, int totalDigits, long elapsedMillis);
}
