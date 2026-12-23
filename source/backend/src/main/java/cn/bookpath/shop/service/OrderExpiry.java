package cn.bookpath.shop.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OrderExpiry {
    private static final Logger LOG = LoggerFactory.getLogger(OrderExpiry.class);
    private final OrderService orders;
    public OrderExpiry(OrderService orders) { this.orders = orders; }
    @Scheduled(fixedDelayString="${shop.sweep-ms}", initialDelayString="${shop.sweep-ms}")
    public void expire() {
        for (long id : orders.due()) {
            try { orders.expire(id); }
            catch (RuntimeException e) { LOG.warn("Failed to expire order {}", id, e); }
        }
    }
}
