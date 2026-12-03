package TourSystem.Business.Contracts;

import TourSystem.Domain.TourOperations.TourDeparture;

public interface IDepartureQueryService {
    TourDeparture getDeparture(String departureId);
    int getAvailableSeats(String departureId);
    boolean isOpenForBooking(String departureId);
}
