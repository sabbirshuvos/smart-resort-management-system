package com.srms;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.srms.config.AppProperties;

@SpringBootTest(properties = "spring.profiles.active=test")
@ActiveProfiles("test")
class SmartResortApplicationTests {

    @Autowired
    private AppProperties appProperties;

    @Test
    void contextLoads() {
        assertThat(appProperties).isNotNull();
    }

    @Test
    void businessSettingsAreBound() {
        assertThat(appProperties.resortName()).isEqualTo("Smart Resort");
        assertThat(appProperties.billing().taxPercent()).isEqualByComparingTo("10.00");
        assertThat(appProperties.billing().serviceChargePercent()).isEqualByComparingTo("5.00");
        assertThat(appProperties.booking().freeCancellationHours()).isEqualTo(24);
    }
}
