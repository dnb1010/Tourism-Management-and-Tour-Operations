import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import TourSystem.Domain.Enums.BookingStatus;
import TourSystem.Domain.Enums.PassengerType;
import TourSystem.Domain.ModuleA.Booking;
import TourSystem.Domain.ModuleA.BookingPassenger;
import TourSystem.Exceptions.BusinessRuleException;
import TourSystem.Exceptions.ValidationException;

public final class BookingTest {
    BookingTest() {}

    private static Booking newBooking() {
        return new Booking("CUS01", "DP01", 30);
    }

    private static BookingPassenger adult(String name) {
        // Mã định danh được lưu dưới dạng chuỗi để giữ nguyên định dạng.
        return new BookingPassenger(
            name,
            LocalDate.of(2006, 10, 10).atStartOfDay(),
            "123456789",
            PassengerType.ADULT,
            null
        );
    }

    @Test
    void newBooking_startsPending() {
        Booking b = newBooking();
        assertEquals(BookingStatus.PENDING, b.getStatus());
        assertTrue(b.getBookingCode().startsWith("BK"));
        assertEquals(0, b.getPassengers().size());
    }

    @Test
    void addPassenger_increasesCount() {
        Booking b = newBooking();
        b.AddPassenger(adult("An"));
        b.AddPassenger(adult("Bình"));
        assertEquals(2, b.getPassengers().size());
    }

    @Test
    void addPassenger_null_throwsValidation() {
        assertThrows(
            ValidationException.class,
            () -> newBooking().AddPassenger(null)
        );
    }

    @Test
    void addPassenger_toCancelledBooking_throws() {
        Booking b = newBooking();
        b.Cancel("Đổi kế hoạch");
        assertThrows(
            BusinessRuleException.class,
            () -> b.AddPassenger(adult("An"))
        );
    }

    @Test
    void addPassenger_afterFinalized_throws() {
        Booking b = newBooking();
        b.AddPassenger(adult("An"));
        b.Confirm();
        b.FinalizePassengerList();

        assertThrows(
            BusinessRuleException.class,
            () -> b.AddPassenger(adult("Bình"))
        );
    }

    @Test
    void confirm_pendingWithPassenger_becomesConfirmed() {
        Booking b = newBooking();
        b.AddPassenger(adult("An"));
        b.Confirm();

        assertEquals(BookingStatus.CONFIRMED, b.getStatus());
        assertNotNull(b.getConfirmedAt());
    }

    @Test
    void confirm_withoutPassenger_throws() {
        assertThrows(BusinessRuleException.class, () -> newBooking().Confirm());
    }

    @Test
    void confirm_twice_throws() {
        Booking b = newBooking();
        b.AddPassenger(adult("An"));
        b.Confirm();

        assertThrows(BusinessRuleException.class, b::Confirm);
    }

    @Test
    void cancel_pending_setsCancelledAndReason() {
        Booking b = newBooking();
        b.Cancel("Khách đổi ý");

        assertEquals(BookingStatus.CANCELLED, b.getStatus());
        assertEquals("Khách đổi ý", b.getCancelReason());
    }

    @Test
    void cancel_confirmed_isAllowed() {
        Booking b = newBooking();
        b.AddPassenger(adult("An"));
        b.Confirm();
        b.Cancel("Bận việc");

        assertEquals(BookingStatus.CANCELLED, b.getStatus());
    }

    @Test
    void cancel_twice_throws() {
        Booking b = newBooking();
        b.Cancel("Lần một");

        assertThrows(
            BusinessRuleException.class,
            () -> b.Cancel("Lần hai")
        );
    }

    @Test
    void cancel_blankReason_throwsValidation() {
        assertThrows(
            ValidationException.class,
            () -> newBooking().Cancel("  ")
        );
    }

    @Test
    void applyPricing_computesDeposit() {
        Booking b = newBooking();
        b.ApplyPricing(new BigDecimal("10000000"), 0.3);

        assertEquals(
            0,
            new BigDecimal("10000000").compareTo(b.getTotalAmount())
        );
        assertEquals(
            0,
            new BigDecimal("3000000").compareTo(b.getDepositRequired())
        );
    }

    @Test
    void isHoldingSeats_pendingAfterExpiry_false() {
        Booking b = newBooking();

        assertTrue(b.IsHoldingSeats(LocalDateTime.now()));
        assertFalse(b.IsHoldingSeats(LocalDateTime.now().plusMinutes(31)));
    }
}