package com.herman.fraud.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.api.core.ApiFuture;
import com.google.cloud.pubsub.v1.Publisher;
import com.google.protobuf.ByteString;
import com.google.pubsub.v1.PubsubMessage;
import com.google.pubsub.v1.TopicName;
import com.herman.fraud.config.FraudDetectorProps;
import com.herman.fraud.model.Transaction;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

@Slf4j
public class AlertService implements AutoCloseable {

    private final ObjectMapper mapper = new ObjectMapper();
    private final Publisher publisher;

    public AlertService(FraudDetectorProps props) throws IOException {
        TopicName topicName = TopicName.of(props.getGcp().getProject(), props.getGcp().getAlertTopic());
        this.publisher = Publisher.newBuilder(topicName).build();
    }

    /**
     * Send tx to Pub/Sub - alert topic
     * @param tx transaction
     * @throws InterruptedException
     * @throws ExecutionException
     * @throws JsonProcessingException
     */
    public void publishFraud(Transaction tx) throws InterruptedException, ExecutionException, JsonProcessingException {
        String payload = mapper.writeValueAsString(tx);
        PubsubMessage message = PubsubMessage.newBuilder()
                .setData(ByteString.copyFromUtf8(payload))
                .build();

        ApiFuture<String> future = publisher.publish(message);
        future.get();
    }

    @PreDestroy
    public void close() throws InterruptedException {
        publisher.shutdown();
        publisher.awaitTermination(1, TimeUnit.MINUTES);
    }
}
