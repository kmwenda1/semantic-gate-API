package ke.co.chamaledger.core.model;

import java.util.UUID;

public record UsageRecordDto(
        UUID tenantId,
        String userId,
        long cost,
        String costUnit,
        String endpoint) {
}
