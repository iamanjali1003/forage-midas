package com.jpmc.midascore.service;

import com.jpmc.midascore.foundation.Incentive;
import com.jpmc.midascore.foundation.Transaction;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class IncentiveServiceTest {

    private static final String URL = "http://incentives.test/incentive";

    private final RestTemplate restTemplate = mock(RestTemplate.class);
    private final IncentiveService service = new IncentiveService(restTemplate, URL);
    private final Transaction transaction = new Transaction(1, 2, 30f);

    @Test
    void postsToTheConfiguredUrl() {
        when(restTemplate.postForObject(eq(URL), eq(transaction), eq(Incentive.class)))
                .thenReturn(new Incentive(4.5f));

        assertThat(service.getIncentive(transaction)).isEqualTo(4.5f);
    }

    @Test
    void fallsBackToZeroWhenTheApiCannotBeReached() {
        when(restTemplate.postForObject(any(String.class), any(), eq(Incentive.class)))
                .thenThrow(new ResourceAccessException("connection refused"));

        assertThat(service.getIncentive(transaction)).isZero();
    }
}
