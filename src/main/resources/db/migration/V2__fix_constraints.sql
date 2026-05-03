-- Drop Hibernate-generated check constraints (created when ddl-auto=update/create was used).
-- Replace with explicit constraints that match the Java enums exactly.

ALTER TABLE cost_policies
    DROP CONSTRAINT IF EXISTS cost_policies_cost_unit_check;

ALTER TABLE cost_policies
    ADD CONSTRAINT cost_policies_cost_unit_check
        CHECK (cost_unit IN ('TOKENS', 'CREDITS', 'USD'));

ALTER TABLE cost_policies
    DROP CONSTRAINT IF EXISTS cost_policies_extractor_type_check;

ALTER TABLE cost_policies
    ADD CONSTRAINT cost_policies_extractor_type_check
        CHECK (extractor_type IN ('OPENAI', 'FIXED'));
