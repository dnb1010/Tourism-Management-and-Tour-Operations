package TourSystem.Business.Contracts;

import java.time.LocalDate;

public class BookingQueryCriteria {
    private final LocalDate FromDate;
    private final LocalDate ToDate;
    private final String TourId;
    private final String DepartureId;
    public BookingQueryCriteria(LocalDate fromDate, LocalDate toDate, String tourId, String departureId) {
        if (fromDate != null && toDate != null && toDate.isBefore(fromDate)) throw new IllegalArgumentException("Khoảng ngày không hợp lệ");
        FromDate = fromDate; ToDate = toDate; TourId = blankToNull(tourId); DepartureId = blankToNull(departureId);
    }
    private static String blankToNull(String x) { return x == null || x.isBlank() ? null : x.trim(); }
    public LocalDate getFromDate() { return FromDate; }
    public LocalDate getToDate() { return ToDate; }
    public String getTourId() { return TourId; }
    public String getDepartureId() { return DepartureId; }
}
