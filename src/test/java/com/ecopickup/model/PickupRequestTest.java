package com.ecopickup.model;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ecopickup.Samples;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Builder checks and the pickup status rules.
 */
class PickupRequestTest {

    // UT-01
    @Test
    void build_requiredAndOptionalDetails_storesAllFields() {
        Resident resident = Samples.resident("R-1");
        Address address = Samples.address();
        LocalDate date = LocalDate.now().plusDays(2);
        PickupRequest request = new PickupRequest.Builder(resident, address, MaterialType.PLASTIC, date)
                .estimatedWeight(12.5)
                .notes("Gate code 1234")
                .accessInstructions("Back gate")
                .build();

        assertAll(
                () -> assertTrue(request.getId() != null && !request.getId().isBlank()),
                () -> assertEquals(resident, request.getResident()),
                () -> assertEquals(address, request.getAddress()),
                () -> assertEquals(MaterialType.PLASTIC, request.getMaterialType()),
                () -> assertEquals(date, request.getPreferredDate()),
                () -> assertEquals(12.5, request.getEstimatedWeightKg(), 0.0001),
                () -> assertEquals("Gate code 1234", request.getNotes()),
                () -> assertEquals("Back gate", request.getAccessInstructions()),
                () -> assertEquals(PickupStatus.REQUESTED, request.getStatus()),
                () -> assertNull(request.getAssignedCollector())
        );
    }

    // UT-02
    @Test
    void build_dateToday_throwsIllegalState() {
        PickupRequest.Builder builder = new PickupRequest.Builder(
                Samples.resident("R-1"), Samples.address(), MaterialType.PAPER, LocalDate.now());
        IllegalStateException error = assertThrows(IllegalStateException.class, builder::build);
        assertEquals("Pickup must be booked at least 1 day(s) in advance", error.getMessage());
    }

    // UT-03 (0 kg), UT-04 (-1 kg), UT-05 (500.01 kg)
    @ParameterizedTest
    @ValueSource(doubles = {0, -1, 500.01})
    void build_weightOutOfRange_throwsIllegalState(double weightKg) {
        PickupRequest.Builder builder = new PickupRequest.Builder(
                Samples.resident("R-1"), Samples.address(), MaterialType.PAPER, LocalDate.now().plusDays(2))
                .estimatedWeight(weightKg);
        IllegalStateException error = assertThrows(IllegalStateException.class, builder::build);
        assertEquals("Estimated weight must be between 0 and 500.0 kg", error.getMessage());
    }

    // UT-06 (0.01 kg), UT-07 (500 kg)
    @ParameterizedTest
    @ValueSource(doubles = {0.01, 500})
    void build_weightOnBoundary_acceptsWeight(double weightKg) {
        PickupRequest request = new PickupRequest.Builder(
                Samples.resident("R-1"), Samples.address(), MaterialType.PAPER, LocalDate.now().plusDays(2))
                .estimatedWeight(weightKg)
                .build();
        assertEquals(weightKg, request.getEstimatedWeightKg(), 0.0001);
    }

    // UT-08 to UT-15, one row each
    @ParameterizedTest
    @CsvSource({
            "REQUESTED, ASSIGNED, true",    // UT-08
            "REQUESTED, CANCELLED, true",   // UT-09
            "REQUESTED, COMPLETED, false",  // UT-10
            "ASSIGNED, COMPLETED, true",    // UT-11
            "ASSIGNED, CANCELLED, true",    // UT-12
            "ASSIGNED, REQUESTED, false",   // UT-13
            "COMPLETED, CANCELLED, false",  // UT-14
            "CANCELLED, ASSIGNED, false"    // UT-15
    })
    void canTransitionTo_fromStatus_allowsOnlyLegalMoves(PickupStatus from, PickupStatus to, boolean allowed) {
        assertEquals(allowed, from.canTransitionTo(to));
    }
}
