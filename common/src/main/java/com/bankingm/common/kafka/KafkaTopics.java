package com.bankingm.common.kafka;

public final class KafkaTopics {

    public static final String TRANSACTION_CREATED = "transaction-created";
    public static final String PAYMENT_COMPLETED = "payment-completed";
    public static final String NOTIFICATION_SEND = "notification-send";
    public static final String AUDIT_LOG = "audit-log";
    public static final String FRAUD_CHECK = "fraud-check";
    public static final String ACCOUNT_CREATED = "account-created";

    private KafkaTopics() {
    }
}
