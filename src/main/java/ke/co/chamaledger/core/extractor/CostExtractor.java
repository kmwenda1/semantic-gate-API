package ke.co.chamaledger.core.extractor;

@FunctionalInterface
public interface CostExtractor {
    long extract(String responseBody);
}
