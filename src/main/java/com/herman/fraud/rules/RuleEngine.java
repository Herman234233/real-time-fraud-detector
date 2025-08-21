package com.herman.fraud.rules;

import com.herman.fraud.enums.FraudDetectResult;
import com.herman.fraud.model.Transaction;

import java.math.BigDecimal;
import java.util.Set;

public class RuleEngine {
    private final BigDecimal amountThreshold;
    private final Set<String> suspiciousAccounts;
    private final Set<String> riskyCountries;

    public RuleEngine(BigDecimal amountThreshold, Set<String> suspiciousAccounts, Set<String> riskyCountries) {
        this.amountThreshold = amountThreshold;
        this.suspiciousAccounts = suspiciousAccounts;
        this.riskyCountries = riskyCountries;
    }

    private boolean isAmountExceeded(Transaction tx) {
        // Amount threshold is NOT configured, skipped
        if (amountThreshold.compareTo(BigDecimal.valueOf(0)) <= 0) {
            return false;
        }
        return (tx.amount().compareTo(amountThreshold) > 0);
    }

    private boolean isSuspiciousAccount(Transaction tx) {
        return suspiciousAccounts.contains(tx.accountId());
    }

    private boolean isFromRiskyCountry(Transaction tx) {
        return riskyCountries.contains(tx.country());
    }

    /**
     * Detect Fraud Transaction and return risk level
     * @param tx transaction
     * @return risk level {@code FraudDetectResult}
     */
    public FraudDetectResult detectFraud(Transaction tx) {
        int score = (isAmountExceeded(tx) ? 1 : 0)
                + (isSuspiciousAccount(tx) ? 1 : 0)
                + (isFromRiskyCountry(tx) ? 1 : 0);

        // LOW RISK - only one factor is detected
        // HIGH RISK - more than one factors are detected
        return switch (score) {
            case 0 -> FraudDetectResult.NO_RISK;
            case 1 -> FraudDetectResult.LOW_RISK;
            default -> FraudDetectResult.HIGH_RISK;
        };
    }
}
