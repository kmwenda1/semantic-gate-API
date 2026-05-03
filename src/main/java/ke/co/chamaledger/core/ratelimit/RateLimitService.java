package ke.co.chamaledger.core.ratelimit;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.ConsumptionProbe;
import io.github.bucket4j.distributed.proxy.ProxyManager;
import ke.co.chamaledger.core.model.CostPolicy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;
import java.util.function.Supplier;

@Service
@RequiredArgsConstructor
@Slf4j
public class RateLimitService {

    private final ProxyManager<String> lettuceProxyManager;

    public RateLimitResult tryConsume(UUID tenantId, String userId, long cost, CostPolicy policy) {
        String bucketKey = buildKey(tenantId, userId);
        Supplier<BucketConfiguration> configSupplier = () -> buildConfig(policy);

        try {
            var bucket = lettuceProxyManager.builder().build(bucketKey, configSupplier);
            ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(cost);
            return new RateLimitResult(probe.isConsumed(), probe.getRemainingTokens());
        } catch (Exception e) {
            log.error("Rate limit check failed for tenant={} user={}, allowing by default: {}",
                    tenantId, userId, e.getMessage());
            return new RateLimitResult(true, -1L);
        }
    }

    private String buildKey(UUID tenantId, String userId) {
        String userSegment = (userId != null && !userId.isBlank()) ? userId : "global";
        return "rl:" + tenantId + ":" + userSegment;
    }

    private BucketConfiguration buildConfig(CostPolicy policy) {
        return BucketConfiguration.builder()
                .addLimit(Bandwidth.builder()
                        .capacity(policy.getLimitPerMinute())
                        .refillIntervally(policy.getLimitPerMinute(), Duration.ofMinutes(1))
                        .build())
                .addLimit(Bandwidth.builder()
                        .capacity(policy.getLimitPerHour())
                        .refillIntervally(policy.getLimitPerHour(), Duration.ofHours(1))
                        .build())
                .addLimit(Bandwidth.builder()
                        .capacity(policy.getLimitPerDay())
                        .refillIntervally(policy.getLimitPerDay(), Duration.ofDays(1))
                        .build())
                .build();
    }
}
