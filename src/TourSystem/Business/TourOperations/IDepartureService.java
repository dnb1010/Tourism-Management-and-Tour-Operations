package TourSystem.Business.TourOperations;

import TourSystem.Domain.TourOperations.TourDeparture;
import java.time.LocalDate;

public interface IDepartureService {
    TourDeparture createDeparture(TourDeparture departure);
    void updateDeparture(String departureId, LocalDate startDate, LocalDate endDate, int capacity);
    int getAvailableSeats(String departureId);
    boolean checkDepartureConditions(String departureId);
}
