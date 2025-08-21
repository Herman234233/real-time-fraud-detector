package com.herman.fraud.rules;

import com.herman.fraud.enums.FraudDetectResult;
import com.herman.fraud.model.Transaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class RuleEngineTest {
    @Test
    void thresholdRuleWorks() {
        RuleEngine engine = new RuleEngine(new BigDecimal("1000"), Set.of(""), Set.of(""));
        Transaction okLessThanThreshold = new Transaction("t1","a1",new BigDecimal("100"),"USD","m","1.1.1.1","US",System.currentTimeMillis());
        Transaction okOnThreshold = new Transaction("t1","a1",new BigDecimal("1000"),"USD","m","1.1.1.1","US",System.currentTimeMillis());
        Transaction bad = new Transaction("t2","a1",new BigDecimal("5000"),"USD","m","1.1.1.1","US",System.currentTimeMillis());

        assertEquals(FraudDetectResult.NO_RISK, engine.detectFraud(okLessThanThreshold));
        assertEquals(FraudDetectResult.NO_RISK, engine.detectFraud(okOnThreshold));
        assertEquals(FraudDetectResult.LOW_RISK, engine.detectFraud(bad));
    }

    @Test
    void thresholdRuleNotConfigWorks() {
        RuleEngine engine = new RuleEngine(new BigDecimal("-1"), Set.of("a2"), Set.of(""));
        Transaction ok = new Transaction("t1","a1",new BigDecimal("100"),"USD","m","1.1.1.1","US",System.currentTimeMillis());
        Transaction bad = new Transaction("t2","a2",new BigDecimal("5000"),"USD","m","1.1.1.1","US",System.currentTimeMillis());

        assertEquals(FraudDetectResult.NO_RISK, engine.detectFraud(ok));
        assertEquals(FraudDetectResult.LOW_RISK, engine.detectFraud(bad));
    }

    @Test
    void suspiciousAccountRuleWorks() {
        RuleEngine engine = new RuleEngine(new BigDecimal("1000"), Set.of("a2"), Set.of(""));
        Transaction ok = new Transaction("t1","a1",new BigDecimal("100"),"USD","m","1.1.1.1","US",System.currentTimeMillis());
        Transaction bad = new Transaction("t2","a2",new BigDecimal("5000"),"USD","m","1.1.1.1","US",System.currentTimeMillis());

        assertEquals(FraudDetectResult.NO_RISK, engine.detectFraud(ok));
        assertEquals(FraudDetectResult.HIGH_RISK, engine.detectFraud(bad));
    }

    @Test
    void riskyCountryRuleWorks() {
        RuleEngine engine = new RuleEngine(new BigDecimal("1000"), Set.of(""), Set.of("US"));
        Transaction ok = new Transaction("t1","a1",new BigDecimal("100"),"USD","m","1.1.1.1","UK",System.currentTimeMillis());
        Transaction bad = new Transaction("t2","a1",new BigDecimal("100"),"USD","m","1.1.1.1","US",System.currentTimeMillis());

        assertEquals(FraudDetectResult.NO_RISK, engine.detectFraud(ok));
        assertEquals(FraudDetectResult.LOW_RISK, engine.detectFraud(bad));
    }
}

