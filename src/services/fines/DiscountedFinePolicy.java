package services.fines;

/**
 * Fine policy applying a multiplier/discount factor (e.g., 0.5 for 50% student/VIP discount).
 */
public class DiscountedFinePolicy implements FinePolicy {

    private final double multiplier;

    public DiscountedFinePolicy(double multiplier) {
        if (multiplier < 0.0 || multiplier > 1.0) {
            throw new IllegalArgumentException("multiplier must be between 0.0 and 1.0.");
        }
        this.multiplier = multiplier;
    }

    @Override
    public double calculateFine(int daysLate, double finePerDay) {
        if (daysLate < 0) {
            throw new IllegalArgumentException("daysLate cannot be negative.");
        }
        if (finePerDay < 0) {
            throw new IllegalArgumentException("finePerDay cannot be negative.");
        }
        return daysLate * finePerDay * multiplier;
    }
}
