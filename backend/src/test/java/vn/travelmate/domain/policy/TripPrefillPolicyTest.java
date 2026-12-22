package vn.travelmate.domain.policy;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import vn.travelmate.domain.model.ExtractedTripRequirements;
import vn.travelmate.domain.model.ExtractedTripRequirements.ExtractedDay;
import vn.travelmate.domain.model.ExtractedTripRequirements.ExtractedInterest;
import vn.travelmate.domain.model.TripPlanningOptions;
import vn.travelmate.domain.model.TripPlanningOptions.City;
import vn.travelmate.domain.model.TripPlanningOptions.Selection;
import vn.travelmate.domain.model.TripPrefillProposal;

class TripPrefillPolicyTest {
    private final TripPrefillPolicy policy = new TripPrefillPolicy();
    private final TripPlanningOptions options = new TripPlanningOptions(List.of(
            new City("hue", "Huế", List.of(new Selection("hue-station", "Ga Huế"))),
            new City("danang", "Đà Nẵng", List.of(new Selection("da-nang-station", "Ga Đà Nẵng")))),
            List.of(new Selection("culture", "Văn hóa")));

    @Test
    void normalizesClearVietnameseDateBudgetAndInterestWithoutInventingMissingWeight() {
        var raw = new ExtractedTripRequirements("Huế", "02/06/2027", null, "800 nghìn", List.of(),
                List.of(new ExtractedInterest("Văn hóa", null)));
        var proposal = policy.normalize(raw, options);
        assertThat(proposal.cityId()).isEqualTo("hue");
        assertThat(proposal.startDate()).isEqualTo(LocalDate.of(2027, 6, 2));
        assertThat(proposal.endDate()).isNull();
        assertThat(proposal.budgetVnd()).isEqualTo(800_000L);
        assertThat(proposal.interests()).containsExactly(new TripPrefillProposal.Interest("culture", null));
        assertThat(proposal.issues()).containsKeys("endDate", "days", "interests.culture");
    }

    @Test
    void rejectsUnknownCatalogSelectionsAndInvalidDatesTimesBudgetAndWeights() {
        var raw = new ExtractedTripRequirements("hue", "2027-06-02", "2027-06-01", "-1",
                List.of(new ExtractedDay("2027-06-02", "da-nang-station", "17:00", "08:00")),
                List.of(new ExtractedInterest("culture", 6), new ExtractedInterest("unknown", 5)));
        var proposal = policy.normalize(raw, options);
        assertThat(proposal.endDate()).isNull();
        assertThat(proposal.budgetVnd()).isNull();
        assertThat(proposal.days()).containsExactly(new TripPrefillProposal.Day(LocalDate.of(2027, 6, 2), null, LocalTime.of(17, 0), null));
        assertThat(proposal.interests()).containsExactly(new TripPrefillProposal.Interest("culture", null));
        assertThat(proposal.issues()).containsKeys("endDate", "budgetVnd", "days.2027-06-02.departurePointId",
                "days.2027-06-02.endTime", "interests", "interests.culture");
    }

    @Test
    void acceptsZeroBudgetAndOnlyExplicitValidDailyValues() {
        var raw = new ExtractedTripRequirements("hue", "2027-06-02", "2027-06-02", "0 VND",
                List.of(new ExtractedDay("2027-06-02", "hue-station", "08:00", "12:00")),
                List.of(new ExtractedInterest("culture", 5)));
        var proposal = policy.normalize(raw, options);
        assertThat(proposal.budgetVnd()).isZero();
        assertThat(proposal.days()).containsExactly(new TripPrefillProposal.Day(LocalDate.of(2027, 6, 2), "hue-station",
                LocalTime.of(8, 0), LocalTime.NOON));
        assertThat(proposal.issues()).isEmpty();
    }

    @Test
    void handlesAmbiguousDateAndDecimalMillions() {
        var raw = new ExtractedTripRequirements("danang", "hôm nào rảnh", "31/02/2027", "1,5 triệu", null, null);
        var proposal = policy.normalize(raw, options);
        assertThat(proposal.startDate()).isNull();
        assertThat(proposal.endDate()).isNull();
        assertThat(proposal.budgetVnd()).isEqualTo(1_500_000L);
        assertThat(proposal.issues()).containsKeys("startDate", "endDate", "interests", "days");
    }
}
