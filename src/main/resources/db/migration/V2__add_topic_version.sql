ALTER TABLE topics
    ADD COLUMN version BIGINT NOT NULL DEFAULT 1;

ALTER TABLE topics
    ADD CONSTRAINT chk_topics_version_positive
        CHECK (version > 0);