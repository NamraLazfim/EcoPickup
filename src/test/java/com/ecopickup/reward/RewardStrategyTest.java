package com.ecopickup.reward;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.ecopickup.Samples;
import com.ecopickup.model.CollectionRecord;
import com.ecopickup.model.MaterialType;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The three reward rules: per kilogram, flat rate, and a campaign multiplier.
 */
class RewardStrategyTest {

    // UT-31 to UT-36, one row each
    @ParameterizedTest
    @CsvSource({
            "PLASTIC, 2.5, 25",  // UT-31
            "PAPER, 2.0, 10",    // UT-32
            "GLASS, 2.5, 10",    // UT-33
            "METAL, 1.5, 12",    // UT-34
            "E_WASTE, 1.0, 15",  // UT-35
            "BULKY, 4.0, 0"      // UT-36
    })
    void calculatePoints_eachMaterial_usesItsRate(MaterialType material, double kilograms, int expected) {
        CollectionRecord record = Samples.record(material, kilograms, LocalDateTime.now());
        assertEquals(expected, new PerKilogramReward().calculatePoints(record));
    }

    // UT-37
    @Test
    void calculatePoints_fractionalWeight_roundsToNearestPoint() {
        PerKilogramReward reward = new PerKilogramReward();
        CollectionRecord roundsUp = Samples.record(MaterialType.PLASTIC, 1.25, LocalDateTime.now());
        CollectionRecord roundsDown = Samples.record(MaterialType.PLASTIC, 1.24, LocalDateTime.now());
        assertAll(
                () -> assertEquals(13, reward.calculatePoints(roundsUp)),
                () -> assertEquals(12, reward.calculatePoints(roundsDown))
        );
    }

    // UT-38 (flat rate 0), UT-39 (flat rate -3)
    @ParameterizedTest
    @ValueSource(ints = {0, -3})
    void constructor_nonPositiveFlatRate_throwsIllegalArgument(int points) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> new FlatRateReward(points));
        assertEquals("Points per pickup must be greater than 0", error.getMessage());
    }

    // UT-40
    @Test
    void calculatePoints_eligiblePickup_appliesTheMultiplier() {
        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDate.of(2026, 12, 31);
        CampaignBonusReward campaign = new CampaignBonusReward(
                new PerKilogramReward(), MaterialType.E_WASTE, start, end, 2.0);
        CollectionRecord onLastDay = Samples.record(MaterialType.E_WASTE, 2.0, LocalDateTime.of(2026, 12, 31, 18, 0));
        assertEquals(60, campaign.calculatePoints(onLastDay));
    }

    // UT-41 to UT-43, one row each
    @ParameterizedTest
    @CsvSource({
            "E_WASTE, 2026-11-30, 30",  // UT-41
            "E_WASTE, 2027-01-01, 30",  // UT-42
            "PLASTIC, 2026-12-15, 20"   // UT-43
    })
    void calculatePoints_ineligiblePickup_keepsBasePoints(MaterialType material, LocalDate day, int expected) {
        CampaignBonusReward campaign = new CampaignBonusReward(
                new PerKilogramReward(), MaterialType.E_WASTE,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), 2.0);
        CollectionRecord record = Samples.record(material, 2.0, day.atTime(9, 0));
        assertEquals(expected, campaign.calculatePoints(record));
    }
}
