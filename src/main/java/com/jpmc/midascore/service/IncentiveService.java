package com.jpmc.midascore.service;

import com.jpmc.midascore.foundation.Incentive;
import com.jpmc.midascore.foundation.Transaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class IncentiveService {
    private static final Logger logger = LoggerFactory.getLogger(IncentiveService.class);

    private final RestTemplate restTemplate;
    private final String incentiveUrl;

    public IncentiveService(RestTemplate restTemplate,
                            @Value("${midas.incentive.url:http://localhost:8080/incentive}") String incentiveUrl) {
        this.restTemplate = restTemplate;
        this.incentiveUrl = incentiveUrl;
    }

    public float getIncentive(Transaction transaction) {
        try {
            Incentive incentive = restTemplate.postForObject(incentiveUrl, transaction, Incentive.class);
            if (incentive != null) {
                logger.info("Received incentive: {} for transaction: {}", incentive, transaction);
                return incentive.getAmount();
            }
        } catch (Exception e) {
            logger.error("Failed to get incentive for transaction: {}", transaction, e);
        }
        return 0f;
    }
}
