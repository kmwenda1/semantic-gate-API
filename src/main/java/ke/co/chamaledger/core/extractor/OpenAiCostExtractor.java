package ke.co.chamaledger.core.extractor;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class OpenAiCostExtractor implements CostExtractor {

    private final ObjectMapper objectMapper;

    @Override
    public long extract(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            long tokens = root.path("usage").path("total_tokens").asLong(0L);
            return tokens > 0 ? tokens : 1L;
        } catch (Exception e) {
            log.warn("Failed to parse token usage from response, defaulting to 1: {}", e.getMessage());
            return 1L;
        }
    }
}
