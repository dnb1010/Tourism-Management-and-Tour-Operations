import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import TourSystem.Domain.Enums.GuideStatus;
import TourSystem.Domain.TourOperations.GuideAssignment;
import TourSystem.Domain.TourOperations.TourGuide;

final class TourOperationsEntityTest {
    @Test
    void tourGuide_validatesRequiredFieldsAndCleansQualifications() {
        TourGuide guide = new TourGuide(
                "Nguyen Van A", "0900000000", "a@example.com",
                LocalDateTime.of(1990, 1, 1, 0, 0), " HDV-001 ",
                Arrays.asList(" Vietnamese ", "", null, "English"),
                List.of("Cultural", " Cultural ", " "), GuideStatus.ACTIVE);

        assertEquals("HDV-001", guide.getLicenseNo());
        assertEquals(List.of("Vietnamese", "English"), guide.getLanguages());
        assertEquals(List.of("Cultural", "Cultural"), guide.getSpecialties());
        assertTrue(guide.hasSpecialty(" cultural "));
        assertTrue(guide.isAvailableForAssignment());
        assertEquals("Hướng dẫn viên", guide.GetRoleLabel());
    }

    @Test
    void tourGuide_rejectsBlankLicenseAndNullStatus() {
        assertThrows(IllegalArgumentException.class, () -> new TourGuide(
                "A", "090", "a@example.com", LocalDateTime.of(1990, 1, 1, 0, 0),
                "  ", List.of(), List.of(), GuideStatus.ACTIVE));
        assertThrows(IllegalArgumentException.class, () -> new TourGuide(
                "A", "090", "a@example.com", LocalDateTime.of(1990, 1, 1, 0, 0),
                "HDV-001", List.of(), List.of(), null));
    }

    @Test
    void guideAssignment_overlapsWithUsesInclusiveDateRanges() {
        GuideAssignment assignment = new GuideAssignment("DEP-1", "GUIDE-1",
                LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 15));

        assertTrue(assignment.overlapsWith(LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 18)));
        assertTrue(assignment.overlapsWith(LocalDate.of(2026, 12, 8), LocalDate.of(2026, 12, 10)));
        assertFalse(assignment.overlapsWith(LocalDate.of(2026, 12, 16), LocalDate.of(2026, 12, 18)));
        assertFalse(assignment.overlapsWith(LocalDate.of(2026, 12, 18), LocalDate.of(2026, 12, 16)));
        assertFalse(assignment.overlapsWith(null, LocalDate.of(2026, 12, 18)));
    }
}
