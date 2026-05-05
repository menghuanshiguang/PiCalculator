package com.yuanzhoulv.picalculator;

/**
 * Immutable snapshot of the current calculation state.
 */
public class CalculationState {

    public enum Status { IDLE, RUNNING, PAUSED, COMPLETED, STOPPED }

    public final Status status;
    public final int targetDigits;
    public final int computedDigits;
    public final String piText;
    public final long elapsedMillis;

    public CalculationState(Status status, int targetDigits, int computedDigits,
                            String piText, long elapsedMillis) {
        this.status = status;
        this.targetDigits = targetDigits;
        this.computedDigits = computedDigits;
        this.piText = piText;
        this.elapsedMillis = elapsedMillis;
    }

    public static CalculationState idle() {
        return new CalculationState(Status.IDLE, 0, 0, "", 0);
    }
}
