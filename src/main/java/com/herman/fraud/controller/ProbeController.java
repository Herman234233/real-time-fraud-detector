package com.herman.fraud.controller;

import com.google.pubsub.v1.ReceivedMessage;
import com.herman.fraud.config.FraudDetectorProps;
import com.herman.fraud.util.PubSubUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/probe")
@RequiredArgsConstructor
public class ProbeController {

    @Autowired
    private final FraudDetectorProps props;

    /**
     * GET /probe/{subscription}
     * 200 —— dead letter queue empty
     * 500 —— dead letter queue not empty
     */
    @GetMapping("/dead-letter")
    public ResponseEntity<String> probe() throws IOException {
        List<ReceivedMessage> list = PubSubUtils.getMessages(props.getGcp().getProject(),
                props.getGcp().getDlqSubscription(), 100);
        if (list.isEmpty()) {
            return ResponseEntity.ok("No messages – probe OK");
        }
        return ResponseEntity.status(500)
                .body("Found messages – probe FAIL");
    }
}