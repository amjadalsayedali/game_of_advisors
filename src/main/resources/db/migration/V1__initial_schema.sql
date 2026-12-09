CREATE TABLE users (
    github_user_id BIGINT PRIMARY KEY
        CHECK (github_user_id > 0)
);

CREATE TABLE user_roles (
    user_id BIGINT NOT NULL,
    role TEXT NOT NULL,

    PRIMARY KEY (user_id, role),

    FOREIGN KEY (user_id)
        REFERENCES users (github_user_id)
        ON DELETE CASCADE,

    CHECK (role IN ('STUDENT', 'ADVISOR'))
);

CREATE TABLE advisor_profiles (
    owner_id BIGINT PRIMARY KEY,
    name TEXT NOT NULL,
    contact_information TEXT NOT NULL,

    FOREIGN KEY (owner_id)
        REFERENCES users (github_user_id),

    CHECK (BTRIM(name) <> ''),
    CHECK (BTRIM(contact_information) <> '')
);

CREATE TABLE advisor_fields (
    advisor_id BIGINT NOT NULL,
    field_name TEXT NOT NULL,

    PRIMARY KEY (advisor_id, field_name),

    FOREIGN KEY (advisor_id)
        REFERENCES advisor_profiles (owner_id)
        ON DELETE CASCADE,

    CHECK (BTRIM(field_name) <> '')
);

CREATE SEQUENCE topic_id_seq
    AS BIGINT
    START WITH 1
    INCREMENT BY 1
    NO CYCLE;

CREATE TABLE topics (
    id BIGINT PRIMARY KEY,
    advisor_id BIGINT NOT NULL,
    title TEXT NOT NULL,
    description TEXT NOT NULL DEFAULT '',

    FOREIGN KEY (advisor_id)
        REFERENCES advisor_profiles (owner_id),

    CHECK (id > 0),
    CHECK (BTRIM(title) <> '')
);

ALTER SEQUENCE topic_id_seq
    OWNED BY topics.id;

CREATE TABLE topic_fields (
    topic_id BIGINT NOT NULL,
    field_name TEXT NOT NULL,

    PRIMARY KEY (topic_id, field_name),

    FOREIGN KEY (topic_id)
        REFERENCES topics (id)
        ON DELETE CASCADE,

    CHECK (BTRIM(field_name) <> '')
);

CREATE TABLE topic_courses (
    topic_id BIGINT NOT NULL,
    course_name TEXT NOT NULL,

    PRIMARY KEY (topic_id, course_name),

    FOREIGN KEY (topic_id)
        REFERENCES topics (id)
        ON DELETE CASCADE,

    CHECK (BTRIM(course_name) <> '')
);

CREATE INDEX idx_topics_advisor_id
    ON topics (advisor_id);