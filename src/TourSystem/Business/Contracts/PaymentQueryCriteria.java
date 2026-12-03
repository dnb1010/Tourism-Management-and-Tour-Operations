package TourSystem.Business.Contracts;

import java.util.List;

public class PaymentQueryCriteria {
    private final List<String> BookingIds;
    public PaymentQueryCriteria(List<String> bookingIds) { BookingIds = bookingIds == null ? List.of() : List.copyOf(bookingIds); }
    public List<String> getBookingIds() { return BookingIds; }
}
