package com.yuanzhoulv.picalculator;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

public class PiCalculationEngine {

    private Thread workerThread;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private volatile boolean stopRequested;
    private long calculationStartTime;
    private SpigotPiCalculator javaCalculator;

    public void start(int numDigits,
                      final ProgressListener onProgress,
                      final CompleteListener onComplete,
                      final StopListener onStopped) {
        stop();
        stopRequested = false;

        if (NativePi.isAvailable()) {
            startNative(numDigits, onProgress, onComplete, onStopped);
        } else {
            startJava(numDigits, onProgress, onComplete, onStopped);
        }
    }

    // --- Native C path ---
    private void startNative(int numDigits,
                             ProgressListener onProgress,
                             CompleteListener onComplete,
                             StopListener onStopped) {
        // Callback object for JNI
        Object cb = new Object() {
            @SuppressWarnings("unused")
            public void onProgress(int committed, int total) {
                long elapsed = SystemClock.elapsedRealtime() - calculationStartTime;
                mainHandler.post(() -> onProgress.onProgress(committed, total, elapsed));
            }
            @SuppressWarnings("unused")
            public void onComplete(int total) {
                long elapsed = SystemClock.elapsedRealtime() - calculationStartTime;
                mainHandler.post(() -> onComplete.onComplete(total, elapsed));
            }
            @SuppressWarnings("unused")
            public void onStopped(int committed, int total) {
                long elapsed = SystemClock.elapsedRealtime() - calculationStartTime;
                mainHandler.post(() -> onStopped.onStopped(committed, total, elapsed));
            }
        };

        workerThread = new Thread(() -> {
            calculationStartTime = SystemClock.elapsedRealtime();
            String pi = NativePi.nativeComputePi(numDigits, cb);
            long elapsed = SystemClock.elapsedRealtime() - calculationStartTime;
            if (!stopRequested) {
                mainHandler.post(() -> onComplete.onComplete(numDigits, elapsed));
            }
        });
        workerThread.setName("PiNativeWorker");
        workerThread.setPriority(Thread.MAX_PRIORITY);
        workerThread.start();
    }

    // --- Java fallback path ---
    private void startJava(int numDigits,
                           ProgressListener onProgress,
                           CompleteListener onComplete,
                           StopListener onStopped) {
        javaCalculator = new SpigotPiCalculator(new PiDigitCallback() {
            @Override
            public void onProgress(int digitsComputed, int totalDigits) {
                long elapsed = SystemClock.elapsedRealtime() - calculationStartTime;
                mainHandler.post(() -> onProgress.onProgress(digitsComputed, totalDigits, elapsed));
            }
            @Override
            public void onComplete(int totalDigits, long unused) {
                long elapsed = SystemClock.elapsedRealtime() - calculationStartTime;
                mainHandler.post(() -> onComplete.onComplete(totalDigits, elapsed));
            }
            @Override
            public void onStopped(int digitsComputed, int totalDigits, long unused) {
                long elapsed = SystemClock.elapsedRealtime() - calculationStartTime;
                mainHandler.post(() -> onStopped.onStopped(digitsComputed, totalDigits, elapsed));
            }
        });

        workerThread = new Thread(() -> {
            calculationStartTime = SystemClock.elapsedRealtime();
            javaCalculator.compute(numDigits);
        });
        workerThread.setName("PiJavaWorker");
        workerThread.setPriority(Thread.MAX_PRIORITY);
        workerThread.start();
    }

    public void stop() {
        if (javaCalculator != null) javaCalculator.requestStop();
        NativePi.nativeRequestStop(); // signal C layer to stop
        stopRequested = true;
        if (workerThread != null) {
            try { workerThread.join(500); } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            workerThread = null;
        }
    }

    public interface ProgressListener {
        void onProgress(int digitsComputed, int totalDigits, long elapsedMillis);
    }
    public interface CompleteListener {
        void onComplete(int totalDigits, long elapsedMillis);
    }
    public interface StopListener {
        void onStopped(int digitsComputed, int totalDigits, long elapsedMillis);
    }
}
