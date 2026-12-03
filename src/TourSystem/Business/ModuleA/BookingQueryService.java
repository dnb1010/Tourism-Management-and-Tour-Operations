package TourSystem.Business.ModuleA;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import TourSystem.Business.Contracts.IBookingQueryService;
import TourSystem.Data.IRepository;
import TourSystem.Domain.Enums.BookingStatus;
import TourSystem.Domain.ModuleA.Booking;
import TourSystem.Domain.ModuleA.BookingPassenger;
import TourSystem.Domain.ModuleD.ReportCriteria;   // [TUẤN]

public class BookingQueryService implements IBookingQueryService {
    private final IRepository<Booking> bookingRepo;

    public BookingQueryService(IRepository<Booking> bookingRepo) {
        this.bookingRepo = bookingRepo;
    }

    @Override
    public List<Booking> GetConfirmedBookings(String departureId) {
        return bookingRepo.Find(b -> b.getDepartureId().equals(departureId)
                && b.getStatus() == BookingStatus.CONFIRMED);
    }

    @Override
    public List<BookingPassenger> GetPassengerList(String departureId) {
        List<BookingPassenger> list = new ArrayList<>();
        for (Booking b : GetConfirmedBookings(departureId)) list.addAll(b.getPassengers());
        return list;
    }

    /** Tổng khách đang giữ chỗ: PENDING còn hạn, CONFIRMED, COMPLETED. */
    @Override
    public int CountBookedSeats(String departureId) {
        LocalDateTime now = LocalDateTime.now();
        return bookingRepo.Find(b -> b.getDepartureId().equals(departureId) && b.IsHoldingSeats(now))
                .stream().mapToInt(Booking::GetPassengerCount).sum();
    }

    /** Lọc theo chuyến và ngày tạo. Lọc theo tour để báo cáo (phân hệ D) tự ghép với dữ liệu chuyến. */
    @Override
    public List<Booking> GetBookings(ReportCriteria c) {
        return bookingRepo.Find(b -> {
            if (c == null) return true;
            if (c.getDepartureId() != null && !c.getDepartureId().equals(b.getDepartureId())) return false;
            LocalDate created = b.getCreatedAt().toLocalDate();
            if (c.getFromDate() != null && created.isBefore(c.getFromDate())) return false;   // [TUẤN]
            if (c.getToDate() != null && created.isAfter(c.getToDate())) return false;        // [TUẤN]
            return true;
        });
    }
}