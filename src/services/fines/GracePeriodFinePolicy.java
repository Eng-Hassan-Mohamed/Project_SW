package services.fines;

/**
 * Fine policy with a configurable grace period (first graceDays overdue days are free).
 */
public class GracePeriodFinePolicy implements FinePolicy {

    private final int graceDays;

    public GracePeriodFinePolicy(int graceDays) {
        if (graceDays < 0) {
            throw new IllegalArgumentException("graceDays cannot be negative.");
        }
        this.graceDays = graceDays;
    }

    @Override
    public double calculateFine(int daysLate, double finePerDay) {
        if (daysLate < 0) {
            throw new IllegalArgumentException("daysLate cannot be negative.");
        }
        if (finePerDay < 0) {
            throw new IllegalArgumentException("finePerDay cannot be negative.");
        }
        int chargeableDays = Math.max(0, daysLate - graceDays);
        return chargeableDays * finePerDay;
    }
}
