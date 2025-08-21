package com.herman.fraud.model;

import java.math.BigDecimal;

public record Transaction(
        String transactionId,
        String accountId,
        BigDecimal amount,
        String currency,
        String merchant,
        String ip,
        String country,
        long timestampMillis
) {}