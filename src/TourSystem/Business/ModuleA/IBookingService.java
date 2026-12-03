package TourSystem.Business.ModuleA;

import java.util.List;

import TourSystem.Domain.ModuleA.Booking;
import TourSystem.Domain.ModuleA.BookingPassenger;

public interface IBookingService {
    Booking CreateBooking(String CustomerId, String DepartureId, List<BookingPassenger> passengers);
    Booking UpdateBooking();
    Booking ConfirmBooking(String BookingId);
    Booking FinalizePassengerList(String BookingId);
    int CompleteBookingsByDeparture(String DepartureId);
    int ReleaseExpiredHolds();
    Booking GetBooking(String BookingId);
    List<Booking> GetBookingsByCustomer(String CustomerId);
    Booking CancelBooking(String BookingId, String CustomerId, String Reason); /*Dung de lam ? */
    Booking CancelBookingsByDeparture(String DepartureId, String Reason); /*Dung de lam ? */
}
