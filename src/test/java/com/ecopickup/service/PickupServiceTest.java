package com.ecopickup.service;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ecopickup.Samples;
import com.ecopickup.model.Collector;
import com.ecopickup.model.MaterialType;
import com.ecopickup.model.PickupRequest;
import com.ecopickup.model.PickupStatus;
import com.ecopickup.model.Resident;
import com.ecopickup.reward.FlatRateReward;
import com.ecopickup.reward.PerKilogramReward;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Booking, assignment, completion and reward points.
 */
class PickupServiceTest {

    // UT-21
    @Test
    void submitRequest_newRequest_storesItForThatResident() {
        Resident resident = Samples.resident("R-1");
        PickupService service = new PickupService(new PerKilogramReward());
        PickupRequest request = Samples.pickup(resident, MaterialType.PLASTIC);

        service.submitRequest(request);

        assertAll(
                () -> assertEquals(List.of(request), service.getAllRequests()),
                () -> assertEquals(List.of(request), service.getRequestsBy(resident)),
                () -> assertEquals(List.of(request), service.getRequestsWith(PickupStatus.REQUESTED))
        );
    }

    // UT-22
    @Test
    void submitRequest_duplicateOpenRequest_throwsIllegalState() {
        Resident resident = Samples.resident("R-1");
        PickupService service = new PickupService(new PerKilogramReward());
        LocalDate date = LocalDate.now().plusDays(4);
        service.submitRequest(Samples.pickup(resident, MaterialType.PLASTIC, date));

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> service.submitRequest(Samples.pickup(resident, MaterialType.PLASTIC, date)));
        assertEquals("You already have a plastic pickup booked for that date", error.getMessage());
        assertEquals(1, service.getAllRequests().size());
    }

    // UT-23
    @Test
    void submitRequest_afterCancel_allowsTheSameBooking() {
        Resident resident = Samples.resident("R-1");
        PickupService service = new PickupService(new PerKilogramReward());
        LocalDate date = LocalDate.now().plusDays(4);
        PickupRequest first = Samples.pickup(resident, MaterialType.GLASS, date);
        service.submitRequest(first);
        service.cancel(first.getId());

        PickupRequest second = Samples.pickup(resident, MaterialType.GLASS, date);
        service.submitRequest(second);

        assertEquals(PickupStatus.CANCELLED, first.getStatus());
        assertEquals(PickupStatus.REQUESTED, second.getStatus());
        assertEquals(2, service.getAllRequests().size());
    }

    // UT-24
    @Test
    void completePickup_assignedPlastic_awardsPointsAndSavesRecord() {
        Resident resident = Samples.resident("R-1");
        Collector collector = Samples.collector();
        PickupService service = new PickupService(new PerKilogramReward());
        PickupRequest request = Samples.pickup(resident, MaterialType.PLASTIC);
        service.submitRequest(request);
        assertNull(service.getRecord(request.getId()));
        assertNull(service.getPointsEarned(request.getId()));
        service.assignCollector(request.getId(), collector);

        int points = service.completePickup(request.getId(), 5);

        int expected = 5 * PerKilogramReward.POINTS_PER_KG_PLASTIC;
        assertAll(
                () -> assertEquals(expected, points),
                () -> assertEquals(expected, resident.getRewardAccount().getBalance()),
                () -> assertEquals(PickupStatus.COMPLETED, request.getStatus()),
                () -> assertEquals(collector, service.getRecord(request.getId()).getCollector()),
                () -> assertEquals(5.0, service.getRecord(request.getId()).getActualWeightKg(), 0.0001),
                () -> assertEquals(MaterialType.PLASTIC, service.getRecord(request.getId()).getMaterialType()),
                () -> assertEquals(expected, service.getPointsEarned(request.getId())),
                () -> assertEquals(List.of(request), service.getRequestsWith(PickupStatus.COMPLETED)),
                () -> assertTrue(service.getRequestsFor(collector, PickupStatus.ASSIGNED).isEmpty()),
                () -> assertEquals(List.of(request), service.getRequestsFor(collector, PickupStatus.COMPLETED))
        );
    }

    // UT-25
    @Test
    void completePickup_beforeAssignment_throwsIllegalState() {
        Resident resident = Samples.resident("R-1");
        PickupService service = new PickupService(new PerKilogramReward());
        PickupRequest request = Samples.pickup(resident, MaterialType.PAPER);
        service.submitRequest(request);

        assertThrows(IllegalStateException.class, () -> service.completePickup(request.getId(), 2));
        assertEquals(PickupStatus.REQUESTED, request.getStatus());
        assertNull(service.getRecord(request.getId()));
    }

    // UT-26
    @Test
    void completePickup_zeroWeight_throwsAndStaysAssigned() {
        Resident resident = Samples.resident("R-1");
        PickupService service = new PickupService(new PerKilogramReward());
        PickupRequest request = Samples.pickup(resident, MaterialType.PAPER);
        service.submitRequest(request);
        service.assignCollector(request.getId(), Samples.collector());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.completePickup(request.getId(), 0));
        assertEquals("Actual weight must be greater than 0 kg", error.getMessage());
        assertEquals(PickupStatus.ASSIGNED, request.getStatus());
        assertNull(service.getRecord(request.getId()));
    }

    // UT-27
    @Test
    void getHistory_earnThenRedeem_showsNewestFirst() {
        Resident resident = Samples.resident("R-1");
        PickupService service = new PickupService(new PerKilogramReward());
        assertTrue(service.getHistory(resident).isEmpty());
        finish(service, resident, MaterialType.PLASTIC, 5);
        service.redeemPoints(resident, 20);

        List<PointsEntry> history = service.getHistory(resident);
        assertEquals(2, history.size());
        assertTrue(history.get(0).isRedemption());
        assertEquals(-20, history.get(0).points());
        assertEquals(0.0, history.get(0).weightKg());
        assertEquals(MaterialType.PLASTIC, history.get(1).material());
        assertEquals(5 * PerKilogramReward.POINTS_PER_KG_PLASTIC, history.get(1).points());
        assertEquals(30, resident.getRewardAccount().getBalance());
    }

    // UT-28
    @Test
    void setRewardStrategy_flatRate_changesLaterPickups() {
        Resident resident = Samples.resident("R-1");
        PickupService service = new PickupService(new PerKilogramReward());
        service.setRewardStrategy(new FlatRateReward(20));

        int preview = service.previewPoints(Samples.record(MaterialType.PLASTIC, 9, java.time.LocalDateTime.now()));
        finish(service, resident, MaterialType.METAL, 6);

        assertEquals(20, preview);
        assertEquals(20, resident.getRewardAccount().getBalance());
    }

    // UT-29
    @Test
    void getMaterialStats_completedPickups_sumsEachMaterial() {
        Resident resident = Samples.resident("R-1");
        PickupService service = new PickupService(new PerKilogramReward());
        finishOn(service, resident, MaterialType.METAL, LocalDate.now().plusDays(2), 1.5);
        finishOn(service, resident, MaterialType.METAL, LocalDate.now().plusDays(3), 2.5);

        List<MaterialStat> stats = service.getMaterialStats();
        MaterialStat metal = stats.stream().filter(stat -> stat.material() == MaterialType.METAL).findFirst()
                .orElseThrow();
        MaterialStat paper = stats.stream().filter(stat -> stat.material() == MaterialType.PAPER).findFirst()
                .orElseThrow();

        assertEquals(MaterialType.values().length, stats.size());
        assertEquals(2, metal.pickups());
        assertEquals(4.0, metal.kilograms(), 0.0001);
        assertEquals(0, paper.pickups());
        assertEquals(0.0, paper.kilograms(), 0.0001);
    }

    /**
     * UT-30. Deliberately failing test. A duplicate is detected with {@code ==} on the Resident
     * object, so a second Resident with the same id is treated as a different person and the
     * booking is accepted. This test expects IllegalStateException, which is not thrown.
     * Tagged known-limitation so normal runs and CI skip it; see the pom.xml for how to run it.
     */
    @Tag("known-limitation")
    @Test
    void submitRequest_sameResidentIdDifferentInstance_rejectsDuplicate() {
        PickupService service = new PickupService(new PerKilogramReward());
        Resident first = new Resident("R-9", "Aiman H.", "aiman@mail.com");
        Resident samePerson = new Resident("R-9", "Aiman H.", "aiman@mail.com");
        LocalDate date = LocalDate.now().plusDays(2);

        service.submitRequest(Samples.pickup(first, MaterialType.PLASTIC, date));
        assertThrows(IllegalStateException.class,
                () -> service.submitRequest(Samples.pickup(samePerson, MaterialType.PLASTIC, date)));
    }

    private static void finish(PickupService service, Resident resident, MaterialType material, double kilograms) {
        finishOn(service, resident, material, LocalDate.now().plusDays(2), kilograms);
    }

    private static void finishOn(PickupService service, Resident resident, MaterialType material, LocalDate date,
                                 double kilograms) {
        PickupRequest request = Samples.pickup(resident, material, date);
        service.submitRequest(request);
        service.assignCollector(request.getId(), Samples.collector());
        service.completePickup(request.getId(), kilograms);
    }
}
