package com.evroute.gateway;

import com.evroute.gateway.config.TraceConstants;
import com.sun.net.httpserver.HttpServer;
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

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class GatewaySmokeAndRoutingTest {

    private static HttpServer stubChargingServer;
    private static int unreachablePort;
    private static final AtomicReference<String> LAST_UPSTREAM_PATH = new AtomicReference<>();
    private static final AtomicReference<String> LAST_UPSTREAM_TRACE_ID = new AtomicReference<>();
    private static final AtomicReference<String> LAST_UPSTREAM_ORIGIN = new AtomicReference<>();
    private static final AtomicReference<String> LAST_FORWARDED_PREFIX = new AtomicReference<>();

    @Autowired
    private MockMvc mockMvc;

    @BeforeAll
    static void startStubUpstream() throws IOException {
        stubChargingServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);

        stubChargingServer.createContext("/api/v1/operators", exchange -> {
            LAST_UPSTREAM_PATH.set(exchange.getRequestURI().getPath());
            LAST_UPSTREAM_TRACE_ID.set(exchange.getRequestHeaders().getFirst(TraceConstants.TRACE_ID_HEADER));
            LAST_UPSTREAM_ORIGIN.set(exchange.getRequestHeaders().getFirst(HttpHeaders.ORIGIN));

            byte[] payload = "[{\"name\":\"VinFast\"}]".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
            exchange.getResponseHeaders().add(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000");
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

        try (ServerSocket socket = new ServerSocket(0)) {
            unreachablePort = socket.getLocalPort();
        }
    }

    @AfterAll
    static void stopStubUpstream() {
        if (stubChargingServer != null) {
            stubChargingServer.stop(0);
        }
    }

    @DynamicPropertySource
    static void registerDynamicRoutes(DynamicPropertyRegistry registry) {
        registry.add("CHARGING_SERVICE_URL",
                () -> "http://127.0.0.1:" + stubChargingServer.getAddress().getPort());
        registry.add("ROUTING_SERVICE_URL",
                () -> "http://127.0.0.1:" + unreachablePort);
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
    void chargingRoute_shouldStripPrefixForwardTraceIdAndDedupeCorsHeader() throws Exception {
        LAST_UPSTREAM_PATH.set(null);
        LAST_UPSTREAM_TRACE_ID.set(null);
        LAST_UPSTREAM_ORIGIN.set("not-cleared");

        MvcResult generatedResult = mockMvc.perform(get("/charging-infrastructure/api/v1/operators")
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("VinFast"))
                .andReturn();

        String responseTraceId = generatedResult.getResponse().getHeader(TraceConstants.TRACE_ID_HEADER);
        assertThat(responseTraceId).isNotBlank();
        assertThat(LAST_UPSTREAM_PATH.get()).isEqualTo("/api/v1/operators");
        assertThat(LAST_UPSTREAM_TRACE_ID.get()).isEqualTo(responseTraceId);
        assertThat(LAST_UPSTREAM_ORIGIN.get()).isNull();

        List<String> corsHeaders = generatedResult.getResponse()
                .getHeaders(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN);
        assertThat(corsHeaders).containsExactly("http://localhost:5173");

        mockMvc.perform(get("/charging-infrastructure/api/v1/operators")
                        .header(TraceConstants.TRACE_ID_HEADER, "custom-gw-trace"))
                .andExpect(status().isOk())
                .andExpect(header().string(TraceConstants.TRACE_ID_HEADER, "custom-gw-trace"));

        assertThat(LAST_UPSTREAM_TRACE_ID.get()).isEqualTo("custom-gw-trace");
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
}
