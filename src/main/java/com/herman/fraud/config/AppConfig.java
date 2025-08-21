package com.herman.fraud.config;


import com.herman.fraud.rules.RuleEngine;
import com.herman.fraud.service.AlertService;
import com.herman.fraud.service.FraudDetectorService;
import com.herman.fraud.service.LoggingService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.util.Set;

@Configuration
public class AppConfig {

    private final FraudDetectorProps props;

    public AppConfig(FraudDetectorProps props) {
        this.props = props;
    }

    @Bean
    public RuleEngine ruleEngine() {
        BigDecimal threshold = props.getRules().getAmountThreshold();
        Set<String> suspiciousAccounts= props.getRules().getSuspiciousAccounts();
        Set<String> riskyCountries = props.getRules().getRiskyCountries();
        return new RuleEngine(threshold, suspiciousAccounts, riskyCountries);
    }

    @Bean
    public LoggingService loggingService() throws Exception {
        return new LoggingService();
    }

    @Bean
    public AlertService alertService() throws Exception {
        return new AlertService(props);
    }

    @Bean
    public FraudDetectorService fraudDetectorService(RuleEngine ruleEngine, AlertService alertPublisher, LoggingService loggingService) {
        return new FraudDetectorService(ruleEngine, alertPublisher, loggingService);
    }
}

