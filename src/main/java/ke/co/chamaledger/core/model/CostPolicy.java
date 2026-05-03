package ke.co.chamaledger.core.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "cost_policies")
@Getter
@Setter
@NoArgsConstructor
public class CostPolicy {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id", nullable = false, unique = true)
    private Tenant tenant;

    @Enumerated(EnumType.STRING)
    @Column(name = "cost_unit", nullable = false)
    private CostUnit costUnit = CostUnit.TOKENS;

    @Enumerated(EnumType.STRING)
    @Column(name = "extractor_type", nullable = false)
    private ExtractorType extractorType = ExtractorType.OPENAI;

    @Column(name = "limit_per_minute", nullable = false)
    private long limitPerMinute = 10_000L;

    @Column(name = "limit_per_hour", nullable = false)
    private long limitPerHour = 100_000L;

    @Column(name = "limit_per_day", nullable = false)
    private long limitPerDay = 1_000_000L;

    @Column(name = "upstream_url", nullable = false)
    private String upstreamUrl;
}
