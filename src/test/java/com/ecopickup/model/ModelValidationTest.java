package com.ecopickup.model;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Checks on addresses and reward balances.
 */
class ModelValidationTest {

    // UT-16
    @Test
    void unverified_typedText_hasNoCoordinates() {
        Address address = Address.unverified("15 Jalan SS2");
        assertAll(
                () -> assertEquals("15 Jalan SS2", address.getDisplayName()),
                () -> assertFalse(address.isVerified()),
                () -> assertEquals(0.0, address.getLatitude()),
                () -> assertEquals(0.0, address.getLongitude())
        );
    }

    // UT-17
    @Test
    void constructor_blankDisplayName_throwsIllegalArgument() {
        IllegalArgumentException blank = assertThrows(IllegalArgumentException.class, () -> new Address("  ", 1, 2));
        IllegalArgumentException empty = assertThrows(IllegalArgumentException.class, () -> Address.unverified(" "));
        assertEquals("Address is required", blank.getMessage());
        assertEquals("Address is required", empty.getMessage());
    }

    // UT-18 (0 points), UT-19 (-4 points)
    @ParameterizedTest
    @ValueSource(ints = {0, -4})
    void addPoints_notPositive_throwsIllegalArgument(int points) {
        RewardAccount account = new RewardAccount();
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> account.addPoints(points));
        assertEquals("Points to add must be greater than 0", error.getMessage());
        assertEquals(0, account.getBalance());
    }

    // UT-20
    @Test
    void redeem_aboveBalance_throwsIllegalState() {
        RewardAccount account = new RewardAccount();
        account.addPoints(10);
        IllegalArgumentException zero = assertThrows(IllegalArgumentException.class, () -> account.redeem(0));
        IllegalStateException tooMuch = assertThrows(IllegalStateException.class, () -> account.redeem(11));
        assertEquals("Points to redeem must be greater than 0", zero.getMessage());
        assertEquals("Insufficient points: balance is 10", tooMuch.getMessage());
        assertEquals(10, account.getBalance());
        account.redeem(10);
        assertEquals(0, account.getBalance());
    }
}
