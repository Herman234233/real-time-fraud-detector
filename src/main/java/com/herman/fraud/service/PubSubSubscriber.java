package com.herman.fraud.service;

import com.herman.fraud.config.FraudDetectorProps;
import com.herman.fraud.model.Transaction;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.api.gax.core.ExecutorProvider;
import com.google.api.gax.core.InstantiatingExecutorProvider;
import com.google.cloud.pubsub.v1.AckReplyConsumer;
import com.google.cloud.pubsub.v1.Subscriber;
import com.google.pubsub.v1.ProjectSubscriptionName;
import com.google.pubsub.v1.PubsubMessage;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "")
@Slf4j
public class PubSubSubscriber {

    private final FraudDetectorService detector;

    private final ObjectMapper mapper = new ObjectMapper();

    private final Subscriber subscriber;

    public PubSubSubscriber(FraudDetectorService detector, FraudDetectorProps props) {
        this.detector = detector;
        ProjectSubscriptionName subscriptionName = ProjectSubscriptionName.of(props.getGcp().getProject(),
                props.getGcp().getSubscription());

        ExecutorProvider provider = InstantiatingExecutorProvider.newBuilder()
                .setExecutorThreadCount(props.getThreadCount())
                .build();

        this.subscriber = Subscriber.newBuilder(subscriptionName, this::receiveMessage)
                .setExecutorProvider(provider)
                .build();
    }

    @PostConstruct
    public void start() {
        subscriber.startAsync().awaitRunning();

        log.info("Pub/Sub subscriber started");
    }

    private void receiveMessage(PubsubMessage message, AckReplyConsumer consumer) {
        try {
            Transaction tx = mapper.readValue(message.getData().toStringUtf8(), Transaction.class);
            detector.handleTransaction(tx);
            consumer.ack();
        } catch (Exception e) {
            log.error("Message handling failed", e);
            consumer.nack();
        }
    }

    @PreDestroy
    public void stop() {
        subscriber.stopAsync().awaitTerminated();
    }
}

