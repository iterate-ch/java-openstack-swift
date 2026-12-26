package ch.iterate.openstack.swift;

import com.sun.net.httpserver.HttpServer;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.util.Arrays;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicReference;

import ch.iterate.openstack.swift.method.Authentication10UsernameKeyRequest;
import ch.iterate.openstack.swift.model.Region;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

public class ClientRangeTest {

    private final byte[] content = "0123456789".getBytes();
    private final AtomicReference<String> range = new AtomicReference<>();

    private HttpServer server;
    private Client client;
    private Region region;

    @Before
    public void setup() throws Exception {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            final String header = exchange.getRequestHeaders().getFirst("Range");
            if(null == header) {
                // Authentication request
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }
            range.set(header);
            // Both positions are inclusive
            final String[] positions = header.substring("bytes=".length()).split("-");
            final int start = Integer.parseInt(positions[0]);
            final int end = positions.length > 1 ? Math.min(Integer.parseInt(positions[1]), content.length - 1) : content.length - 1;
            final byte[] body = Arrays.copyOfRange(content, start, end + 1);
            exchange.sendResponseHeaders(206, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        final URI uri = URI.create(String.format("http://%s:%d/", server.getAddress().getAddress().getHostAddress(), server.getAddress().getPort()));
        region = new Region("region", uri, null);
        client = new Client(10000);
        client.authenticate(new Authentication10UsernameKeyRequest(uri, "user", "key"),
                response -> new AuthenticationResponse(response, "token", Collections.singleton(region)));
    }

    @After
    public void teardown() throws Exception {
        client.disconnect();
        server.stop(0);
    }

    @Test
    public void testRangeWithinObject() throws Exception {
        assertArrayEquals("234".getBytes(), client.getObject(region, "c", "o", 2L, 3L).getResponseBody());
        assertEquals("bytes=2-4", range.get());
    }

    @Test
    public void testRangeSingleByte() throws Exception {
        assertArrayEquals("0".getBytes(), client.getObject(region, "c", "o", 0L, 1L).getResponseBody());
        assertEquals("bytes=0-0", range.get());
    }

    @Test
    public void testRangeToEnd() throws Exception {
        assertArrayEquals("789".getBytes(), client.getObject(region, "c", "o", 7L, 3L).getResponseBody());
        assertEquals("bytes=7-9", range.get());
    }

    @Test
    public void testOffsetOnly() throws Exception {
        assertArrayEquals("6789".getBytes(), client.getObject(region, "c", "o", 6L).getResponseBody());
        assertEquals("bytes=6-", range.get());
    }
}
