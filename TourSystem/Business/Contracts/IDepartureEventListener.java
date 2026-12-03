package TourSystem.Business.Contracts;

import java.time.LocalDate;

public interface IDepartureEventListener {
    void onDepartureCancelled(String departureId, String reason);
    void onDeparturePostponed(String departureId, LocalDate newStart, LocalDate newEnd);
    void onDepartureCompleted(String departureId);
}
