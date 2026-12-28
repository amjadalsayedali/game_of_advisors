ALTER TABLE advisor_profiles
    ADD COLUMN version BIGINT NOT NULL DEFAULT 1;

ALTER TABLE advisor_profiles
    ADD CONSTRAINT chk_advisor_profiles_version_positive
        CHECK (version > 0);