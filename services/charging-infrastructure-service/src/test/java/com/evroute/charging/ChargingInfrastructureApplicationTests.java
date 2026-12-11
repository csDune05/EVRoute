package com.evroute.charging;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@Tag("integration")
@SpringBootTest
@TestPropertySource(properties = {
        "evroute.charging.outbox.relay-enabled=false",
        "spring.kafka.admin.auto-create=false"
})
class ChargingInfrastructureApplicationTests {

    @Test
    void contextLoads() {
    }
}
