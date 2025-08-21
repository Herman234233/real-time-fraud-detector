package com.herman.fraud.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.herman.fraud.config.FraudDetectorProps;
import com.herman.fraud.model.Transaction;
import com.herman.fraud.util.PubSubUtils;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ProbeControllerIT {

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    @Autowired
    FraudDetectorProps props;

    ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void shouldReturn500WhenMessageExists() throws Exception {
        String url = "http://localhost:" + port + "/probe/dead-letter";

        Transaction bad = new Transaction("t2","a2",new BigDecimal("5000"),"USD","m","1.1.1.1","US",System.currentTimeMillis());
        String payload = objectMapper.writeValueAsString(bad);

        PubSubUtils.purgeSubMessages(props.getGcp().getProject(), props.getGcp().getDlqSubscription());
        PubSubUtils.publish(props.getGcp().getProject(), props.getGcp().getDlqTopic(), payload);

        ResponseEntity<String> resp =
                rest.getForEntity(url, String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @Test
    void shouldReturn200WhenMessageExists() throws Exception {

        String url = "http://localhost:" + port + "/probe/dead-letter";
        ResponseEntity<String> resp =
                rest.getForEntity(url, String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
    }
}
