package ke.co.chamaledger.core.extractor;

import org.springframework.stereotype.Component;

@Component
public class FixedCostExtractor implements CostExtractor {

    @Override
    public long extract(String responseBody) {
        return 1L;
    }
}
