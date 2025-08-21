package com.herman.fraud.service;


import com.herman.fraud.model.Transaction;
import com.herman.fraud.rules.RuleEngine;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.util.Set;

import static org.mockito.Mockito.*;

public class FraudDetectorServiceTest {

    @Test
    void alertTriggeredWhenHighRisk() throws Exception {
        RuleEngine engine = new RuleEngine(new BigDecimal("100"), Set.of("a1"), Set.of("US","UK"));
        AlertService alertService = Mockito.mock(AlertService.class);
        LoggingService loggingService = Mockito.mock(LoggingService.class);
        FraudDetectorService svc = new FraudDetectorService(engine, alertService, loggingService);

        Transaction bad = new Transaction("t1","a1",new BigDecimal("5000"),"USD","m","1.1.1.1","US",System.currentTimeMillis());
        svc.handleTransaction(bad);

        verify(alertService, times(1)).publishFraud(any());
    }

    @Test
    void noLogWhenNoRisk() throws Exception {
        RuleEngine engine = new RuleEngine(new BigDecimal("100"), Set.of("a1"), Set.of("US","UK"));
        AlertService alertService = Mockito.mock(AlertService.class);
        LoggingService loggingService = Mockito.mock(LoggingService.class);
        FraudDetectorService svc = new FraudDetectorService(engine, alertService, loggingService);

        Transaction ok = new Transaction("t2","a2",new BigDecimal("50"),"USD","m","1.1.1.1","MT",System.currentTimeMillis());
        svc.handleTransaction(ok);

        verify(alertService, times(0)).publishFraud(any());
    }

    @Test
    void onlyLogTriggeredWhenLowRisk() throws Exception {
        RuleEngine engine = new RuleEngine(new BigDecimal("100"), Set.of("a1"), Set.of("US","UK"));
        AlertService alertService = Mockito.mock(AlertService.class);
        LoggingService loggingService = Mockito.mock(LoggingService.class);
        FraudDetectorService svc = new FraudDetectorService(engine, alertService, loggingService);

        Transaction bad = new Transaction("t3","a3",new BigDecimal("5000"),"USD","m","1.1.1.1","MT",System.currentTimeMillis());
        svc.handleTransaction(bad);

        verify(alertService, times(0)).publishFraud(any());
        verify(loggingService, times(1)).writeLog(any(),any(),any());
    }
}

