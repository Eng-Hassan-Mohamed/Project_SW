package services.fines;

/**
 * Standard fine policy: charges finePerDay for every overdue day.
 */
public class StandardFinePolicy implements FinePolicy {

    @Override
    public double calculateFine(int daysLate, double finePerDay) {
        if (daysLate < 0) {
            throw new IllegalArgumentException("daysLate cannot be negative.");
        }
        if (finePerDay < 0) {
            throw new IllegalArgumentException("finePerDay cannot be negative.");
        }
        return daysLate * finePerDay;
    }
}
