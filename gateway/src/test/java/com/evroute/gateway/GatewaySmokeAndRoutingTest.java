package com.evroute.gateway;

import com.evroute.gateway.config.TraceConstants;
import com.sun.net.httpserver.HttpServer;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class GatewaySmokeAndRoutingTest {

    private static final String TEST_JWT_SECRET = "evroute-gateway-test-jwt-secret-minimum-32-bytes";
    private static final SecretKey TEST_JWT_KEY = Keys.hmacShaKeyFor(TEST_JWT_SECRET.getBytes(StandardCharsets.UTF_8));

    private static HttpServer stubChargingServer;
    private static HttpServer stubIamServer;
    private static HttpServer stubAssistantServer;
    private static HttpServer stubMinioServer;
    private static int unreachablePort;
    private static final AtomicReference<String> LAST_UPSTREAM_PATH = new AtomicReference<>();
    private static final AtomicReference<String> LAST_UPSTREAM_TRACE_ID = new AtomicReference<>();
    private static final AtomicReference<String> LAST_UPSTREAM_ORIGIN = new AtomicReference<>();
    private static final AtomicReference<String> LAST_UPSTREAM_AUTH = new AtomicReference<>();
    private static final AtomicReference<String> LAST_FORWARDED_PREFIX = new AtomicReference<>();
    private static final AtomicReference<String> LAST_UPSTREAM_USER_ID = new AtomicReference<>();
    private static final AtomicReference<String> LAST_UPSTREAM_USER_ROLE = new AtomicReference<>();

    @Autowired
    private MockMvc mockMvc;

    @BeforeAll
    static void startStubUpstreams() throws IOException {
        stubChargingServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);

        stubChargingServer.createContext("/api/v1/operators", exchange -> {
            LAST_UPSTREAM_PATH.set(exchange.getRequestURI().getPath());
            LAST_UPSTREAM_TRACE_ID.set(exchange.getRequestHeaders().getFirst(TraceConstants.TRACE_ID_HEADER));
            LAST_UPSTREAM_ORIGIN.set(exchange.getRequestHeaders().getFirst(HttpHeaders.ORIGIN));
            LAST_UPSTREAM_USER_ID.set(exchange.getRequestHeaders().getFirst("X-User-Id"));
            LAST_UPSTREAM_USER_ROLE.set(exchange.getRequestHeaders().getFirst("X-User-Role"));

            byte[] payload = "[{\"name\":\"VinFast\"}]".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
            exchange.getResponseHeaders().add(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000");
            exchange.sendResponseHeaders(200, payload.length);

            try (OutputStream os = exchange.getResponseBody()) {
                os.write(payload);
            }
        });

        stubChargingServer.createContext("/api/v1/admin/stations", exchange -> {
            LAST_UPSTREAM_PATH.set(exchange.getRequestURI().getPath());
            LAST_UPSTREAM_USER_ID.set(exchange.getRequestHeaders().getFirst("X-User-Id"));
            LAST_UPSTREAM_USER_ROLE.set(exchange.getRequestHeaders().getFirst("X-User-Role"));

            byte[] payload = "{\"ok\":true}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
            exchange.sendResponseHeaders(200, payload.length);

            try (OutputStream os = exchange.getResponseBody()) {
                os.write(payload);
            }
        });

        stubChargingServer.createContext("/v3/api-docs", exchange -> {
            LAST_UPSTREAM_PATH.set(exchange.getRequestURI().getPath());
            LAST_FORWARDED_PREFIX.set(exchange.getRequestHeaders().getFirst("X-Forwarded-Prefix"));

            byte[] payload = "{\"openapi\":\"3.0.1\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
            exchange.sendResponseHeaders(200, payload.length);

            try (OutputStream os = exchange.getResponseBody()) {
                os.write(payload);
            }
        });

        stubChargingServer.start();

        stubIamServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        stubIamServer.createContext("/api/v1/users/me", exchange -> {
            LAST_UPSTREAM_PATH.set(exchange.getRequestURI().getPath());
            LAST_UPSTREAM_USER_ID.set(exchange.getRequestHeaders().getFirst("X-User-Id"));
            LAST_UPSTREAM_USER_ROLE.set(exchange.getRequestHeaders().getFirst("X-User-Role"));

            byte[] payload = "{\"email\":\"driver@evroute.vn\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
            exchange.sendResponseHeaders(200, payload.length);

            try (OutputStream os = exchange.getResponseBody()) {
                os.write(payload);
            }
        });
        stubIamServer.start();

        stubMinioServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        stubMinioServer.createContext("/evroute-stations", exchange -> {
            LAST_UPSTREAM_PATH.set(exchange.getRequestURI().getPath());
            LAST_UPSTREAM_ORIGIN.set(exchange.getRequestHeaders().getFirst(HttpHeaders.ORIGIN));
            LAST_UPSTREAM_AUTH.set(exchange.getRequestHeaders().getFirst(HttpHeaders.AUTHORIZATION));

            byte[] payload = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
            exchange.getResponseHeaders().add(HttpHeaders.CONTENT_TYPE, MediaType.IMAGE_JPEG_VALUE);
            exchange.sendResponseHeaders(200, payload.length);

            try (OutputStream os = exchange.getResponseBody()) {
                os.write(payload);
            }
        });
        stubMinioServer.start();

        stubAssistantServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        stubAssistantServer.createContext("/api/v1/chat", exchange -> {
            LAST_UPSTREAM_PATH.set(exchange.getRequestURI().getPath());
            LAST_UPSTREAM_USER_ID.set(exchange.getRequestHeaders().getFirst("X-User-Id"));
            LAST_UPSTREAM_USER_ROLE.set(exchange.getRequestHeaders().getFirst("X-User-Role"));

            byte[] payload = "{\"reply\":\"Xin chào từ EVRoute AI\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
            exchange.sendResponseHeaders(200, payload.length);

            try (OutputStream os = exchange.getResponseBody()) {
                os.write(payload);
            }
        });
        stubAssistantServer.createContext("/api/v1/conversations", exchange -> {
            LAST_UPSTREAM_PATH.set(exchange.getRequestURI().getPath());
            LAST_UPSTREAM_USER_ID.set(exchange.getRequestHeaders().getFirst("X-User-Id"));
            LAST_UPSTREAM_USER_ROLE.set(exchange.getRequestHeaders().getFirst("X-User-Role"));

            byte[] payload = "[]".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
            exchange.sendResponseHeaders(200, payload.length);

            try (OutputStream os = exchange.getResponseBody()) {
                os.write(payload);
            }
        });
        stubAssistantServer.start();

        try (ServerSocket socket = new ServerSocket(0)) {
            unreachablePort = socket.getLocalPort();
        }
    }

    @AfterAll
    static void stopStubUpstreams() {
        if (stubChargingServer != null) {
            stubChargingServer.stop(0);
        }
        if (stubIamServer != null) {
            stubIamServer.stop(0);
        }
        if (stubMinioServer != null) {
            stubMinioServer.stop(0);
        }
        if (stubAssistantServer != null) {
            stubAssistantServer.stop(0);
        }
    }

    @DynamicPropertySource
    static void registerDynamicRoutes(DynamicPropertyRegistry registry) {
        registry.add("CHARGING_SERVICE_URL",
                () -> "http://127.0.0.1:" + stubChargingServer.getAddress().getPort());
        registry.add("ROUTING_SERVICE_URL",
                () -> "http://127.0.0.1:" + unreachablePort);
        registry.add("IAM_SERVICE_URL",
                () -> "http://127.0.0.1:" + stubIamServer.getAddress().getPort());
        registry.add("ASSISTANT_SERVICE_URL",
                () -> "http://127.0.0.1:" + stubAssistantServer.getAddress().getPort());
        registry.add("MINIO_URL",
                () -> "http://127.0.0.1:" + stubMinioServer.getAddress().getPort());
        registry.add("MINIO_BUCKET", () -> "evroute-stations");
        registry.add("JWT_SECRET", () -> TEST_JWT_SECRET);
    }

    @Test
    void healthEndpoints_shouldReturn200OkAndTraceId() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(header().exists(TraceConstants.TRACE_ID_HEADER))
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.service").value("gateway"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());

        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
    }

    @Test
    void internalPaths_shouldBeBlockedWith403ProblemDetails() throws Exception {
        mockMvc.perform(get("/internal/v1/stations/candidates")
                        .header(TraceConstants.TRACE_ID_HEADER, "block-trace-01"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(header().string(TraceConstants.TRACE_ID_HEADER, "block-trace-01"))
                .andExpect(jsonPath("$.code").value("INTERNAL_ACCESS_DENIED"))
                .andExpect(jsonPath("$.traceId").value("block-trace-01"));

        mockMvc.perform(get("/charging-infrastructure/internal/v1/stations/candidates"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INTERNAL_ACCESS_DENIED"));
    }

    @Test
    void chargingRoute_shouldStripPrefixForwardTraceIdStripSpoofedIdentityAndDedupeCorsHeader() throws Exception {
        LAST_UPSTREAM_PATH.set(null);
        LAST_UPSTREAM_TRACE_ID.set(null);
        LAST_UPSTREAM_ORIGIN.set("not-cleared");
        LAST_UPSTREAM_USER_ID.set("spoofed");
        LAST_UPSTREAM_USER_ROLE.set("spoofed");

        MvcResult generatedResult = mockMvc.perform(get("/charging-infrastructure/api/v1/operators")
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .header("X-User-Id", UUID.randomUUID().toString())
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("VinFast"))
                .andReturn();

        String responseTraceId = generatedResult.getResponse().getHeader(TraceConstants.TRACE_ID_HEADER);
        assertThat(responseTraceId).isNotBlank();
        assertThat(LAST_UPSTREAM_PATH.get()).isEqualTo("/api/v1/operators");
        assertThat(LAST_UPSTREAM_TRACE_ID.get()).isEqualTo(responseTraceId);
        assertThat(LAST_UPSTREAM_ORIGIN.get()).isNull();
        assertThat(LAST_UPSTREAM_USER_ID.get()).isNull();
        assertThat(LAST_UPSTREAM_USER_ROLE.get()).isNull();

        List<String> corsHeaders = generatedResult.getResponse()
                .getHeaders(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN);
        assertThat(corsHeaders).containsExactly("http://localhost:5173");
    }

    @Test
    void adminAndUserPaths_shouldEnforceJwtRbacAndForwardVerifiedIdentityHeaders() throws Exception {
        UUID regularUserId = UUID.randomUUID();
        UUID adminUserId = UUID.randomUUID();
        String userJwt = issueTestToken(regularUserId, "driver@evroute.vn", "USER");
        String adminJwt = issueTestToken(adminUserId, "admin@evroute.vn", "ADMIN");

        // Guest attempting admin endpoint (even with spoofed headers) -> 401
        mockMvc.perform(get("/charging-infrastructure/api/v1/admin/stations")
                        .header("X-User-Id", adminUserId.toString())
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("AUTH_REQUIRED"));

        // USER attempting admin endpoint -> 403
        mockMvc.perform(get("/charging-infrastructure/api/v1/admin/stations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userJwt))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        // ADMIN accessing admin endpoint -> 200 with verified identity headers
        mockMvc.perform(get("/charging-infrastructure/api/v1/admin/stations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true));
        assertThat(LAST_UPSTREAM_USER_ID.get()).isEqualTo(adminUserId.toString());
        assertThat(LAST_UPSTREAM_USER_ROLE.get()).isEqualTo("ADMIN");

        // Guest accessing /iam/api/v1/users/me -> 401
        mockMvc.perform(get("/iam/api/v1/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_REQUIRED"));

        // Authenticated USER accessing /iam/api/v1/users/me -> 200
        mockMvc.perform(get("/iam/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("driver@evroute.vn"));
        assertThat(LAST_UPSTREAM_USER_ID.get()).isEqualTo(regularUserId.toString());
        assertThat(LAST_UPSTREAM_USER_ROLE.get()).isEqualTo("USER");
    }

    @Test
    void corsPreflight_shouldAllowConfiguredFrontendOrigin() throws Exception {
        mockMvc.perform(options("/charging-infrastructure/api/v1/stations")
                        .header(HttpHeaders.ORIGIN, "http://localhost:3000")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, TraceConstants.TRACE_ID_HEADER))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000"));
    }

    @Test
    void chargingSwaggerDocsRoute_shouldStripPrefixAndForwardPrefixHeader() throws Exception {
        LAST_UPSTREAM_PATH.set(null);
        LAST_FORWARDED_PREFIX.set(null);

        mockMvc.perform(get("/charging-infrastructure/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").value("3.0.1"));

        assertThat(LAST_UPSTREAM_PATH.get()).isEqualTo("/v3/api-docs");
        assertThat(LAST_FORWARDED_PREFIX.get()).isEqualTo("/charging-infrastructure");
    }

    @Test
    void mediaRoute_shouldProxyReadOnlyToMinioBucketAndStripAuthHeader() throws Exception {
        LAST_UPSTREAM_PATH.set(null);
        LAST_UPSTREAM_ORIGIN.set("dirty");
        LAST_UPSTREAM_AUTH.set("dirty");

        mockMvc.perform(get("/media/stations/123/photo.jpg")
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer some-client-jwt"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.IMAGE_JPEG));

        assertThat(LAST_UPSTREAM_PATH.get()).isEqualTo("/evroute-stations/stations/123/photo.jpg");
        assertThat(LAST_UPSTREAM_ORIGIN.get()).isNull();
        assertThat(LAST_UPSTREAM_AUTH.get()).isNull();
    }

    @Test
    void assistantRoutes_shouldAllowGuestChatWithStrippedSpoofingAndRequireAuthForConversations() throws Exception {
        UUID userId = UUID.randomUUID();
        String userJwt = issueTestToken(userId, "driver@evroute.vn", "USER");

        LAST_UPSTREAM_USER_ID.set("dirty");
        mockMvc.perform(post("/assistant/api/v1/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Id", userId.toString())
                        .content("{\"message\":\"Tìm trạm sạc gần Cầu Giấy\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reply").value("Xin chào từ EVRoute AI"));
        assertThat(LAST_UPSTREAM_PATH.get()).isEqualTo("/api/v1/chat");
        assertThat(LAST_UPSTREAM_USER_ID.get()).isNull();

        mockMvc.perform(post("/assistant/api/v1/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userJwt)
                        .content("{\"message\":\"Dùng xe của tôi\"}"))
                .andExpect(status().isOk());
        assertThat(LAST_UPSTREAM_USER_ID.get()).isEqualTo(userId.toString());
        assertThat(LAST_UPSTREAM_USER_ROLE.get()).isEqualTo("USER");

        mockMvc.perform(get("/assistant/api/v1/conversations"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_REQUIRED"));

        mockMvc.perform(get("/assistant/api/v1/conversations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userJwt))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
        assertThat(LAST_UPSTREAM_PATH.get()).isEqualTo("/api/v1/conversations");
        assertThat(LAST_UPSTREAM_USER_ID.get()).isEqualTo(userId.toString());
    }

    @Test
    void unknownRoute_shouldReturn404ProblemDetails() throws Exception {
        mockMvc.perform(get("/unknown/api/test"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("ROUTE_NOT_FOUND"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }

    @Test
    void unreachableDownstream_shouldReturn503ProblemDetails() throws Exception {
        mockMvc.perform(get("/routing/api/v1/health")
                        .header(TraceConstants.TRACE_ID_HEADER, "down-trace-01"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(header().string(TraceConstants.TRACE_ID_HEADER, "down-trace-01"))
                .andExpect(jsonPath("$.code").value("SERVICE_UNAVAILABLE"))
                .andExpect(jsonPath("$.traceId").value("down-trace-01"));
    }

    private static String issueTestToken(UUID userId, String email, String role) {
        Instant now = Instant.now();

        return Jwts.builder()
                .issuer("evroute-iam")
                .subject(userId.toString())
                .claim("email", email)
                .claim("role", role)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(1800)))
                .signWith(TEST_JWT_KEY)
                .compact();
    }
}
