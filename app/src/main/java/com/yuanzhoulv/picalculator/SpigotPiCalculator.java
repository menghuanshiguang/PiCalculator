package com.yuanzhoulv.picalculator;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * Gauss-Legendre algorithm with PROGRESSIVE precision.
 * Starts with low precision and doubles each iteration — early iterations
 * are instant, later iterations refine toward the target.
 */
public class SpigotPiCalculator {

    private final PiDigitCallback callback;
    private volatile boolean stopRequested;

    public SpigotPiCalculator(PiDigitCallback callback) {
        this.callback = callback;
    }

    public void requestStop() {
        stopRequested = true;
    }

    public void compute(int targetDigits) {
        stopRequested = false;
        BigDecimal TWO = new BigDecimal(2);
        BigDecimal FOUR = new BigDecimal(4);

        // Progressive precision: start with 20 digits, double each round
        int precision = Math.min(20, targetDigits + 5);
        int estimatedDigits = 0;

        // Initial values at low precision
        MathContext mc = new MathContext(precision, RoundingMode.HALF_EVEN);
        BigDecimal a = BigDecimal.ONE;
        BigDecimal b = BigDecimal.ONE.divide(sqrt(TWO, mc), mc);
        BigDecimal t = new BigDecimal("0.25");
        BigDecimal p = BigDecimal.ONE;

        int maxIterations = (int) (Math.log(targetDigits) / Math.log(2)) + 3;

        for (int i = 0; i < maxIterations; i++) {
            if (stopRequested) {
                callback.onStopped(estimatedDigits, targetDigits, 0);
                return;
            }

            // Increase precision for this iteration (cap at target + margin)
            precision = Math.min((int)(Math.pow(2, i + 1) * 2) + 10, targetDigits + 10);
            mc = new MathContext(precision, RoundingMode.HALF_EVEN);

            // Rescale existing values to new precision
            a = a.setScale(precision - a.precision() + a.scale(), RoundingMode.HALF_EVEN);
            b = b.round(mc);
            t = t.round(mc);
            p = p.round(mc);

            BigDecimal aNext = a.add(b).divide(TWO, mc);
            BigDecimal bNext = sqrt(a.multiply(b), mc);
            BigDecimal diff = a.subtract(aNext);
            BigDecimal tNext = t.subtract(p.multiply(diff).multiply(diff, mc), mc);
            BigDecimal pNext = p.multiply(TWO, mc);

            a = aNext;
            b = bNext;
            t = tNext;
            p = pNext;

            estimatedDigits = Math.min(1 << (i + 1), targetDigits);
            callback.onProgress(estimatedDigits, targetDigits);
        }
        callback.onComplete(targetDigits, 0);
    }

    /** Newton's method for sqrt */
    private static BigDecimal sqrt(BigDecimal x, MathContext mc) {
        if (x.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO;
        // Starting approximation
        double d = x.doubleValue();
        BigDecimal x0;
        if (Double.isFinite(d) && d > 0) {
            x0 = new BigDecimal(Math.sqrt(d));
        } else {
            x0 = BigDecimal.ONE;
        }
        x0 = x0.setScale(mc.getPrecision() / 2, RoundingMode.HALF_EVEN);
        BigDecimal TWO = new BigDecimal(2);
        BigDecimal eps = BigDecimal.ONE.scaleByPowerOfTen(-mc.getPrecision() + 2);
        for (int i = 0; i < 100; i++) {
            BigDecimal x1 = x0.add(x.divide(x0, mc)).divide(TWO, mc);
            if (x1.subtract(x0).abs().compareTo(eps) < 0) return x1;
            x0 = x1;
        }
        return x0;
    }
}
