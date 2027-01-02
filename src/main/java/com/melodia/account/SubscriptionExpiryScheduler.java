package com.melodia.account;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Periodically moves {@code CANCELLED} subscriptions whose renewal date has passed to {@code EXPIRED}. Enabled by
 * default and runs every hour in Pakistan time; override via {@code melodia.account.expiry-scheduler.*}.
 */
@Component
@EnableScheduling
@ConditionalOnProperty(name = "melodia.account.expiry-scheduler.enabled", havingValue = "true", matchIfMissing = true)
public class SubscriptionExpiryScheduler {

    private static final Logger log = LoggerFactory.getLogger(SubscriptionExpiryScheduler.class);

    private final SubscriptionService subscriptions;

    public SubscriptionExpiryScheduler(SubscriptionService subscriptions) {
        this.subscriptions = subscriptions;
    }

    @Scheduled(cron = "${melodia.account.expiry-scheduler.cron:0 0 * * * *}", zone = "Asia/Karachi")
    public int expireDueSubscriptions() {
        int expired = subscriptions.expireCancelledDue();
        if (expired > 0) {
            log.info("Expired {} cancelled subscription(s) past their renewal date", expired);
        }
        return expired;
    }
}
