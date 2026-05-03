package ke.co.chamaledger.core.repository;

import ke.co.chamaledger.core.model.CostPolicy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CostPolicyRepository extends JpaRepository<CostPolicy, UUID> {
    Optional<CostPolicy> findByTenantId(UUID tenantId);
}
