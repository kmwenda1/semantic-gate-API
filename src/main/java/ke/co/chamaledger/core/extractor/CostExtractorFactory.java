package ke.co.chamaledger.core.extractor;

import ke.co.chamaledger.core.model.ExtractorType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CostExtractorFactory {

    private final OpenAiCostExtractor openAiCostExtractor;
    private final FixedCostExtractor fixedCostExtractor;

    public CostExtractor getExtractor(ExtractorType type) {
        return switch (type) {
            case OPENAI -> openAiCostExtractor;
            case FIXED -> fixedCostExtractor;
        };
    }
}
