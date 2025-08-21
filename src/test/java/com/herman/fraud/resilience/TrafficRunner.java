package com.herman.fraud.resilience;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.api.core.ApiFuture;
import com.google.api.core.ApiFutures;
import com.google.api.gax.core.InstantiatingExecutorProvider;
import com.google.cloud.pubsub.v1.Publisher;
import com.google.protobuf.ByteString;
import com.google.pubsub.v1.PubsubMessage;
import com.google.pubsub.v1.TopicName;
import com.herman.fraud.model.Transaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class TrafficRunner {

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 批量发布
     *
     * @param projectId GCP Project
     * @param topicId   Pub/Sub topic
     * @param payloads  messages list
     */
    private void publishBatch(String projectId,
                                    String topicId,
                                    List<String> payloads) throws Exception {
        TopicName topicName = TopicName.of(projectId, topicId);

        Publisher publisher = null;
        try {
            publisher = Publisher.newBuilder(topicName)
                    .setExecutorProvider(InstantiatingExecutorProvider.newBuilder()
                            .setExecutorThreadCount(100)
                            .build())
                    .build();

            List<ApiFuture<String>> futures = new ArrayList<>(payloads.size());
            for (String payload : payloads) {
                PubsubMessage message = PubsubMessage.newBuilder()
                        .setData(ByteString.copyFromUtf8(payload))
                        .build();
                futures.add(publisher.publish(message));
            }

            System.out.println("SEND: " + futures.size());

            ApiFutures.allAsList(futures).get();
        } finally {
            if (publisher != null) {
                publisher.shutdown();
                publisher.awaitTermination(1, TimeUnit.MINUTES);
            }
        }
    }

    @Test
    public void batchSendTransactions() throws Exception {
        Transaction bad = new Transaction("t2","a10",new BigDecimal("50"),"USD","m","1.1.1.1","US",System.currentTimeMillis());
        String payload = objectMapper.writeValueAsString(bad);
        for (int batch = 0; batch < 100; batch++) {
            List<String> list = new ArrayList<>();
            for (int i = 0; i < 1000; i++) {
                list.add(payload);
            }
            publishBatch("gen-lang-client-0750197914", "transactions", list);
            Thread.sleep(1000);
        }
    }
}
