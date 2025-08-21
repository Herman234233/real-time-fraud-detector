package com.herman.fraud.util;

import com.google.api.core.ApiFuture;
import com.google.cloud.pubsub.v1.Publisher;
import com.google.cloud.pubsub.v1.SubscriptionAdminClient;
import com.google.protobuf.ByteString;
import com.google.pubsub.v1.*;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
public class PubSubUtils {

    /**
     * get messages
     * @param projectId Google Project Id
     * @param subscription Pub/Sub subscription
     * @param maxMessageCount max pull count
     * @return List<ReceivedMessage>
     */
    public static List<ReceivedMessage> getMessages(String projectId, String subscription, int maxMessageCount) throws IOException {
        ProjectSubscriptionName name = ProjectSubscriptionName.of(projectId, subscription);

        try (SubscriptionAdminClient client = SubscriptionAdminClient.create()) {
            PullRequest request = PullRequest.newBuilder()
                    .setSubscription(name.toString())
                    .setMaxMessages(maxMessageCount)
                    .setReturnImmediately(true)
                    .build();

            PullResponse response = client.pullCallable().call(request);
            List<ReceivedMessage> messages = response.getReceivedMessagesList();
            if (!messages.isEmpty()) {
                List<String> ackIds = messages.stream()
                        .map(ReceivedMessage::getAckId)
                        .toList();
                client.acknowledge(name.toString(), ackIds);
            }
            return messages;
        }
    }

    /**
     * publish one message
     * @param projectId Google Project Id
     * @param topicId Pub/Sub topic ID
     * @param payload publish message
     * @return message Id
     */
    public static String publish(String projectId, String topicId, String payload) throws Exception {
        TopicName topicName = TopicName.of(projectId, topicId);

        Publisher publisher = null;
        try {
            publisher = Publisher.newBuilder(topicName).build();

            PubsubMessage message = PubsubMessage.newBuilder()
                    .setData(ByteString.copyFromUtf8(payload))
                    .build();

            ApiFuture<String> future = publisher.publish(message);
            return future.get();
        } finally {
            if (publisher != null) {
                publisher.shutdown();
                publisher.awaitTermination(1, TimeUnit.MINUTES);
            }
        }
    }

    /**
     * purge the message in queue
     * @param projectId Google Project Id
     * @param subscription Pub/Sub subscription
     */
    public static void purgeSubMessages(String projectId, String subscription) throws Exception {

        boolean hasMore;
        do {
            log.info("purgeSubMessages {} - Pull Message", subscription);
            List<ReceivedMessage> list = getMessages(projectId, subscription, 1000);
            log.info("purgeSubMessages {} - Get Message Count: {}", subscription, list.size());

            hasMore = !list.isEmpty();
        } while (hasMore);
    }

}
