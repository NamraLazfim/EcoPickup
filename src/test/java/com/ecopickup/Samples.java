package com.ecopickup;

import com.ecopickup.model.Address;
import com.ecopickup.model.CollectionRecord;
import com.ecopickup.model.Collector;
import com.ecopickup.model.MaterialType;
import com.ecopickup.model.PickupRequest;
import com.ecopickup.model.Resident;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Small fixtures shared by the unit tests. Keeps each test focused on one rule.
 */
public final class Samples {

    private Samples() {
    }

    /**
     * A resident whose email is derived from the id, so two ids never clash.
     *
     * @param id resident id, for example "R-1"
     * @return a new resident
     */
    public static Resident resident(String id) {
        return new Resident(id, "Aiman H.", id.toLowerCase() + "@mail.com");
    }

    /**
     * A collector in zone PJU 3.
     *
     * @return a new collector
     */
    public static Collector collector() {
        return new Collector("C-1", "Ravi K.", "ravi@mail.com", "PJU 3");
    }

    /**
     * A verified Petaling Jaya address.
     *
     * @return the address
     */
    public static Address address() {
        return new Address("12 Jalan SS2/24, Petaling Jaya", 3.1171, 101.5934);
    }

    /**
     * A valid pickup two days from today.
     *
     * @param resident the resident
     * @param material the material
     * @return the request, status REQUESTED
     */
    public static PickupRequest pickup(Resident resident, MaterialType material) {
        return pickup(resident, material, LocalDate.now().plusDays(2));
    }

    /**
     * A valid pickup on a chosen date.
     *
     * @param resident the resident
     * @param material the material
     * @param date     the preferred date
     * @return the request, status REQUESTED
     */
    public static PickupRequest pickup(Resident resident, MaterialType material, LocalDate date) {
        return new PickupRequest.Builder(resident, address(), material, date).build();
    }

    /**
     * A collection record for reward calculations. The collector is left null, which the
     * record allows when the record is only a preview.
     *
     * @param material    the material
     * @param kilograms   the measured weight
     * @param completedAt when it was completed
     * @return the record
     */
    public static CollectionRecord record(MaterialType material, double kilograms, LocalDateTime completedAt) {
        return new CollectionRecord(pickup(resident("R-1"), material), null, kilograms, completedAt);
    }
}
