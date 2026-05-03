package ke.co.chamaledger.core.service;

import ke.co.chamaledger.core.model.UsageRecord;
import ke.co.chamaledger.core.repository.UsageRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class UsageRecordService {

    private final UsageRecordRepository usageRecordRepository;

    @Async("asyncExecutor")
    public void saveRecord(UUID tenantId, String userId, long cost, String costUnit, String endpoint) {
        try {
            UsageRecord record = UsageRecord.builder()
                    .tenantId(tenantId)
                    .userId(userId)
                    .cost(cost)
                    .costUnit(costUnit)
                    .endpoint(endpoint)
                    .build();
            usageRecordRepository.save(record);
        } catch (Exception e) {
            log.error("Failed to save usage record for tenant={}: {}", tenantId, e.getMessage());
        }
    }
}
