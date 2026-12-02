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
    private BookingTest() {}

    private static Booking newBooking() {
        return new Booking("CUS01", "DP01", 1440);
    }

    private static BookingPassenger adult(String name) {
        // Không bắt đầu bằng số 0. Nếu đây là trường String,
        // thay bằng "123456789".
        return new BookingPassenger(
            name,
            LocalDate.of(2006, 10, 10),
            123456789,
            PassengerType.ADULT,
            null
        );
    }

    @Test
    void newBooking_startsPending() {
        Booking b = newBooking();
        assertEquals(BookingStatus.PENDING, b.getStatus());
        assertTrue(b.getBookingCode().startsWith("BK"));
        assertEquals(0, b.getPassengerCount());
    }

    @Test
    void addPassenger_increasesCount() {
        Booking b = newBooking();
        b.addPassenger(adult("An"));
        b.addPassenger(adult("Bình"));
        assertEquals(2, b.getPassengerCount());
    }

    @Test
    void addPassenger_null_throwsValidation() {
        assertThrows(
            ValidationException.class,
            () -> newBooking().addPassenger(null)
        );
    }

    @Test
    void addPassenger_toCancelledBooking_throws() {
        Booking b = newBooking();
        b.cancel("Đổi kế hoạch");
        assertThrows(
            BusinessRuleException.class,
            () -> b.addPassenger(adult("An"))
        );
    }

    @Test
    void addPassenger_afterFinalized_throws() {
        Booking b = newBooking();
        b.addPassenger(adult("An"));
        b.confirm();
        b.finalizePassengerList();

        assertThrows(
            BusinessRuleException.class,
            () -> b.addPassenger(adult("Bình"))
        );
    }

    @Test
    void confirm_pendingWithPassenger_becomesConfirmed() {
        Booking b = newBooking();
        b.addPassenger(adult("An"));
        b.confirm();

        assertEquals(BookingStatus.CONFIRMED, b.getStatus());
        assertNotNull(b.getConfirmedAt());
    }

    @Test
    void confirm_withoutPassenger_throws() {
        assertThrows(BusinessRuleException.class, () -> newBooking().confirm());
    }

    @Test
    void confirm_twice_throws() {
        Booking b = newBooking();
        b.addPassenger(adult("An"));
        b.confirm();

        assertThrows(BusinessRuleException.class, b::confirm);
    }

    @Test
    void cancel_pending_setsCancelledAndReason() {
        Booking b = newBooking();
        b.cancel("Khách đổi ý");

        assertEquals(BookingStatus.CANCELLED, b.getStatus());
        assertEquals("Khách đổi ý", b.getCancelReason());
    }

    @Test
    void cancel_confirmed_isAllowed() {
        Booking b = newBooking();
        b.addPassenger(adult("An"));
        b.confirm();
        b.cancel("Bận việc");

        assertEquals(BookingStatus.CANCELLED, b.getStatus());
    }

    @Test
    void cancel_twice_throws() {
        Booking b = newBooking();
        b.cancel("Lần một");

        assertThrows(
            BusinessRuleException.class,
            () -> b.cancel("Lần hai")
        );
    }

    @Test
    void cancel_blankReason_throwsValidation() {
        assertThrows(
            ValidationException.class,
            () -> newBooking().cancel("  ")
        );
    }

    @Test
    void applyPricing_computesDeposit() {
        Booking b = newBooking();
        b.applyPricing(new BigDecimal("10000000"), 0.3);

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

        assertTrue(b.isHoldingSeats(LocalDateTime.now()));
        assertFalse(b.isHoldingSeats(LocalDateTime.now().plusMinutes(31)));
    }
}