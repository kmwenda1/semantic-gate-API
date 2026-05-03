package ke.co.chamaledger.core.ratelimit;

public record RateLimitResult(boolean allowed, long remainingTokens) {
    public static RateLimitResult denied() {
        return new RateLimitResult(false, 0L);
    }
}
