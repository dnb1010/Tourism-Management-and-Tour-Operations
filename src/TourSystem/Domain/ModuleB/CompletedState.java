package TourSystem.Domain.TourOperations;
import TourSystem.Domain.Enums.DepartureStatus;
public final class CompletedState implements IDepartureState {
    public DepartureStatus getStatus() { return DepartureStatus.COMPLETED; }
    public boolean canTransitionTo(DepartureStatus target) { return false; }
}
