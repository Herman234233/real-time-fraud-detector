package com.herman.fraud.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.pubsub.v1.*;
import com.herman.fraud.config.FraudDetectorProps;
import com.herman.fraud.model.Transaction;
import com.herman.fraud.util.PubSubUtils;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@ActiveProfiles("test")
@Slf4j
@DirtiesContext
public class FraudDetectorServiceIT {

    @Autowired
    private FraudDetectorProps props;

    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void purgeAllSubMessages() throws Exception {
        PubSubUtils.purgeSubMessages(props.getGcp().getProject(), props.getGcp().getSubscription());
        PubSubUtils.purgeSubMessages(props.getGcp().getProject(), props.getGcp().getAlertSubscription());
    }

    private void verifyAlertMsgReceived(Transaction tx) throws IOException {
        List<ReceivedMessage> list = PubSubUtils.getMessages(props.getGcp().getProject(),
            props.getGcp().getAlertSubscription(), 1);
        assertThat(list).hasSize(1);

        PubsubMessage msg = list.get(0).getMessage();
        Transaction received = mapper.readValue(
                msg.getData().toStringUtf8(), Transaction.class);

        log.info("Received Msg: {}", received.toString());

        assertThat(received.transactionId()).isEqualTo(tx.transactionId());
    }

    String publishTransaction(Transaction tx) throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        String msg = objectMapper.writeValueAsString(tx);

        log.info("publishTransaction - TX MSG: {}", msg);

        return PubSubUtils.publish(props.getGcp().getProject(),
                props.getGcp().getTopic(), msg);
    }

    @Test
    void shouldWriteLogsAndAlert() throws Exception {

        // trigger HIGH RISK
        Transaction txBad = new Transaction("t1","a1",new BigDecimal("10000"),
                "USD","m","1.1.1.1","US",System.currentTimeMillis());

        String messageId = publishTransaction(txBad);

        log.info("Published a test message {}, wait for processing...", messageId);

        verifyAlertMsgReceived(txBad);
    }

    @Test
    void shouldMsgBeNacked() throws Exception {

        // Trigger the Exception of decoding during PubSubSubscriber receiving message.
        String msg = " -- THIS is an ERROR";

        log.info("shouldMsgBeNacked - TX MSG: {}", msg);

        // Check stdout of a specific log
        PrintStream original = System.out;
        try (AutoCloseable ignored = () -> System.setOut(original)) {
            ByteArrayOutputStream capture = new ByteArrayOutputStream();
            System.setOut(new PrintStream(capture));

            PubSubUtils.publish(props.getGcp().getProject(), props.getGcp().getTopic(), msg);

            await().atMost(Duration.ofSeconds(20))
                    .pollInterval(Duration.ofMillis(1000))
                    .untilAsserted(() ->
                            assertThat(capture.toString()).contains("Message handling failed"));
        }
        // Clear the subscription as the message has not been acked.
        purgeAllSubMessages();
    }
}
