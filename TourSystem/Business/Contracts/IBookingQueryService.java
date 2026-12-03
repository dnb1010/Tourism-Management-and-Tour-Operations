package TourSystem.Business.Contracts;

import TourSystem.Domain.ModuleA.Booking;
import TourSystem.Domain.ModuleA.BookingPassenger;
import java.util.List;

public interface IBookingQueryService {
    List<Booking> getConfirmedBookings(String departureId);
    List<BookingPassenger> getPassengerList(String departureId);
    int countBookedSeats(String departureId);
    List<Booking> getBookings(BookingQueryCriteria criteria);
}
