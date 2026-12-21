package vn.travelmate.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import vn.travelmate.domain.exception.DomainException;

class AttractionTest {
    @Test
    void acceptsFreeAndPaidMuseumVisits() {
        for (int fee : new int[]{0, 50000}) {
            var museum = new Attraction("A", "Bảo tàng", new Interest("culture", "Văn hóa"), 45, fee, "X");
            assertEquals(fee, museum.estimatedCostVnd());
            assertEquals(45, museum.visitMinutes());
        }
        assertEquals(1, new Attraction("B", "Chợ", new Interest("food", "Ẩm thực"), 1, 0, "X").visitMinutes());
    }

    @Test
    void rejectsMissingInterest() {
        assertThrows(DomainException.class, () -> new Attraction("A", "Bảo tàng", null, 45, 0, "X"));
        for (String interest : new String[]{null, "", "  "}) {
            assertInvalid("INVALID_ATTRACTION_INTEREST", interest, 45, 0);
        }
    }

    @Test
    void rejectsNonPositiveDurationAndNegativeFeeIndependently() {
        assertInvalid("INVALID_VISIT_MINUTES", "Văn hóa", 0, 0);
        assertInvalid("INVALID_VISIT_MINUTES", "Văn hóa", -1, 0);
        assertInvalid("INVALID_ESTIMATED_COST", "Văn hóa", 45, -1);
    }

    private void assertInvalid(String code, String interest, int minutes, int fee) {
        var error = assertThrows(DomainException.class,
                () -> new Attraction("A", "Bảo tàng", new Interest("culture", interest), minutes, fee, "X"));
        assertEquals(code, error.code());
    }
}
