package com.herman.fraud.service;


import com.google.cloud.logging.Severity;
import com.herman.fraud.enums.FraudDetectResult;
import com.herman.fraud.model.Transaction;
import com.herman.fraud.rules.RuleEngine;
import lombok.extern.slf4j.Slf4j;


@Slf4j
public class FraudDetectorService {

    private final RuleEngine ruleEngine;
    private final AlertService alertService;
    private final LoggingService loggingService;

    public FraudDetectorService(RuleEngine ruleEngine, AlertService alertService, LoggingService loggingService) {
        this.ruleEngine = ruleEngine;
        this.alertService = alertService;
        this.loggingService = loggingService;
    }

    /**
     * Detect Fraud and write log / raise alert
     * @param tx transaction
     * @throws Exception
     */
    public void handleTransaction(Transaction tx) throws Exception {
        FraudDetectResult result = ruleEngine.detectFraud(tx);

        if (result.equals(FraudDetectResult.NO_RISK)) {
            log.debug("TX_OK id={} account={} amount={}", tx.transactionId(), tx.accountId(), tx.amount());
            return;
        }
        else if (result.equals(FraudDetectResult.HIGH_RISK)) {
            // For high risk case, alert directly as well
            alertService.publishFraud(tx);
        }

        // Add log for all levels of frauds
        String logContent = String.format("fraud tx detected:  id=%s account=%s amount=%s level=%s",
                tx.transactionId(), tx.accountId(), tx.amount().toString(), result.name());

        // Log immediately
        loggingService.writeLog("FRAUD-DETECTOR", logContent, Severity.WARNING);
    }
}
