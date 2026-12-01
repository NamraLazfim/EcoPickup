package com.ecopickup.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Address lookup against a local stand-in for Nominatim. No call is made to the public API.
 */
class NominatimAddressServiceTest {

    private static final String FOUND = "[{\"display_name\":\"12 Jalan SS2/24, Petaling Jaya\","
            + "\"lat\":\"3.1171\",\"lon\":\"101.5934\"}]";

    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    // UT-55
    @Test
    void lookup_http200_returnsVerifiedAddress() throws Exception {
        NominatimAddressService service = start(200, FOUND);
        var address = service.lookup("  12 Jalan SS2/24, Petaling Jaya  ");
        assertEquals("12 Jalan SS2/24, Petaling Jaya", address.getDisplayName());
        assertEquals(3.1171, address.getLatitude(), 0.0000001);
        assertEquals(101.5934, address.getLongitude(), 0.0000001);
        assertTrue(address.isVerified());
    }

    // UT-56
    @Test
    void lookup_http404_throwsNotFound() throws Exception {
        NominatimAddressService service = start(404, "");
        AddressLookupException error = assertThrows(AddressLookupException.class,
                () -> service.lookup("not a real place"));
        assertEquals(AddressLookupException.Reason.NOT_FOUND, error.getReason());
        assertEquals(NominatimAddressService.NOT_FOUND_MESSAGE, error.getMessage());
    }

    // UT-57
    @Test
    void lookup_http500_throwsUnavailable() throws Exception {
        NominatimAddressService service = start(500, "error");
        AddressLookupException error = assertThrows(AddressLookupException.class,
                () -> service.lookup("12 Jalan SS2"));
        assertEquals(AddressLookupException.Reason.UNAVAILABLE, error.getReason());
        assertEquals(NominatimAddressService.UNAVAILABLE_MESSAGE, error.getMessage());
    }

    // UT-58
    @Test
    void lookup_unavailableAfterSuccess_returnsCachedAddress() throws Exception {
        AtomicInteger status = new AtomicInteger(200);
        AtomicReference<String> body = new AtomicReference<>(FOUND);
        NominatimAddressService service = startMutable(status, body);
        var first = service.lookup("12 Jalan SS2/24, Petaling Jaya");

        status.set(500);
        body.set("down");
        var second = service.lookup("12 Jalan SS2/24, Petaling Jaya");

        assertEquals(first.getDisplayName(), second.getDisplayName());
        assertEquals(first.getLatitude(), second.getLatitude());
    }

    private NominatimAddressService start(int status, String body) throws IOException {
        return startMutable(new AtomicInteger(status), new AtomicReference<>(body));
    }

    private NominatimAddressService startMutable(AtomicInteger status, AtomicReference<String> body)
            throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/search", exchange -> {
            byte[] bytes = body.get().getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status.get(), bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        return new NominatimAddressService("http://127.0.0.1:" + server.getAddress().getPort());
    }
}
