package com.herman.fraud.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Set;

@Data
@ConfigurationProperties(prefix = "fraud-detector")
@Component
public class FraudDetectorProps {

    private final Rules rules = new Rules();
    private Gcp gcp = new Gcp();

    private int threadCount;

    @Data
    public static class Rules {
        private BigDecimal amountThreshold = BigDecimal.valueOf(-1);
        private Set<String> suspiciousAccounts = Set.of();
        private Set<String> riskyCountries = Set.of();
    }

    @Data
    public static class Gcp {
        private String project;
        private String topic;
        private String subscription;
        private String alertTopic;
        private String alertSubscription;
        private String dlqTopic;
        private String dlqSubscription;
    }
}