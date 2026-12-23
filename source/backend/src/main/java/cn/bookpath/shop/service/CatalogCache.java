package cn.bookpath.shop.service;

import cn.bookpath.shop.entity.Models.BookDetail;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

@Component
public class CatalogCache {
    public record Stats(boolean enabled, long hits, long misses, long failures) {}
    private final StringRedisTemplate redis;
    private final ObjectMapper json;
    private final boolean enabled;
    private final String prefix;
    private final AtomicLong hits = new AtomicLong();
    private final AtomicLong misses = new AtomicLong();
    private final AtomicLong failures = new AtomicLong();
    public CatalogCache(StringRedisTemplate redis, ObjectMapper json,
                        @Value("${shop.redis-enabled}") boolean enabled, @Value("${shop.cache-prefix}") String prefix) {
        this.redis = redis;
        this.json = json;
        this.enabled = enabled;
        this.prefix = prefix;
    }
    public BookDetail read(long id, Supplier<BookDetail> fetch) {
        if (!enabled) return fetch.get();
        String key;
        try {
            String version = redis.opsForValue().get(versionKey());
            key = prefix + ":detail:" + (version == null ? "0" : version) + ":" + id;
            String stored = redis.opsForValue().get(key);
            if (stored != null) {
                BookDetail result = json.readValue(stored, BookDetail.class);
                hits.incrementAndGet();
                return result;
            }
        } catch (Exception e) {
            failure(e);
            return fetch.get();
        }
        misses.incrementAndGet();
        BookDetail result = fetch.get();
        try {
            redis.opsForValue().set(key, json.writeValueAsString(result), Duration.ofSeconds(90));
        } catch (Exception e) { failure(e); }
        return result;
    }
    public void invalidateAfterCommit() {
        if (!enabled) return;
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            invalidate();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCommit() { invalidate(); }
        });
    }
    private void invalidate() {
        try { redis.opsForValue().increment(versionKey()); }
        catch (Exception e) { failure(e); }
    }
    private String versionKey() { return prefix + ":detail:version"; }
    private void failure(Exception e) {
        long count = failures.incrementAndGet();
        if (count == 1 || count % 50 == 0) {
            LoggerFactory.getLogger(CatalogCache.class).warn("Catalog cache unavailable: {}", e.getClass().getSimpleName());
        }
    }
    public Stats stats() { return new Stats(enabled, hits.get(), misses.get(), failures.get()); }
}
