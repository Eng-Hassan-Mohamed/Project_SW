package services.fines;

/**
 * Strategy interface for overdue fine calculation (OCP & Strategy Pattern).
 */
public interface FinePolicy {
    double calculateFine(int daysLate, double finePerDay);
}
