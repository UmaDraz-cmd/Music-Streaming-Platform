package com.melodia.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

class SubscriptionExpirySchedulerTests {

    @Test
    void delegatesToSubscriptionServiceAndReturnsExpiredCount() {
        SubscriptionService subscriptions = mock(SubscriptionService.class);
        when(subscriptions.expireCancelledDue()).thenReturn(3);

        SubscriptionExpiryScheduler scheduler = new SubscriptionExpiryScheduler(subscriptions);

        assertThat(scheduler.expireDueSubscriptions()).isEqualTo(3);
        verify(subscriptions).expireCancelledDue();
    }
}
