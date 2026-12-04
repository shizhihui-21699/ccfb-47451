-- 产地检疫出证系统 DDL，H2(MySQL 模式) 与 MySQL 8 均可执行
-- 注意：不使用 ENGINE/CHARSET/COMMENT 等方言语法，保证两库兼容

CREATE TABLE IF NOT EXISTS sys_user (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    username    VARCHAR(64)  NOT NULL UNIQUE,
    password    VARCHAR(128) NOT NULL,
    real_name   VARCHAR(64),
    role        VARCHAR(32)  NOT NULL,
    phone       VARCHAR(32),
    enabled     TINYINT      NOT NULL DEFAULT 1,
    create_time TIMESTAMP,
    update_time TIMESTAMP
);

CREATE TABLE IF NOT EXISTS official_vet (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT,
    name        VARCHAR(64) NOT NULL,
    cert_no     VARCHAR(64),
    org_name    VARCHAR(128),
    phone       VARCHAR(32),
    create_time TIMESTAMP,
    update_time TIMESTAMP
);

CREATE TABLE IF NOT EXISTS farmer (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(64) NOT NULL,
    id_card       VARCHAR(32),
    phone         VARCHAR(32),
    address       VARCHAR(256),
    county_code   VARCHAR(12),
    county_name   VARCHAR(64),
    create_time   TIMESTAMP,
    update_time   TIMESTAMP
);

CREATE TABLE IF NOT EXISTS epidemic_area (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    county_code        VARCHAR(12) NOT NULL,
    county_name        VARCHAR(64),
    level              VARCHAR(32) NOT NULL,
    disease_name       VARCHAR(128),
    block_scope        VARCHAR(512),
    block_start_time   TIMESTAMP,
    expected_lift_time TIMESTAMP,
    actual_lift_time   TIMESTAMP,
    status             VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    remark             VARCHAR(512),
    create_time        TIMESTAMP,
    update_time        TIMESTAMP
);

CREATE TABLE IF NOT EXISTS acceptance_policy (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    dest_province   VARCHAR(12) NOT NULL,
    dest_city       VARCHAR(12),
    animal_category VARCHAR(64),
    allowed         TINYINT      NOT NULL DEFAULT 1,
    notice_no       VARCHAR(128),
    requirement     VARCHAR(1024),
    effective       TINYINT      NOT NULL DEFAULT 1,
    remark          VARCHAR(512),
    create_time     TIMESTAMP,
    update_time     TIMESTAMP
);

CREATE TABLE IF NOT EXISTS biz_application (
    id                   BIGINT AUTO_INCREMENT PRIMARY KEY,
    app_no               VARCHAR(64) NOT NULL UNIQUE,
    farmer_id            BIGINT      NOT NULL,
    farm_address         VARCHAR(256),
    origin_county_code   VARCHAR(12) NOT NULL,
    origin_county_name   VARCHAR(64),
    animal_category      VARCHAR(64) NOT NULL,
    quantity             INT         NOT NULL,
    unit                 VARCHAR(16),
    purpose              VARCHAR(32) NOT NULL DEFAULT 'COMMON',
    destination_province VARCHAR(12),
    destination_city     VARCHAR(12),
    destination_address  VARCHAR(256),
    transport_mode       VARCHAR(32),
    expected_ship_date   DATE,
    status               VARCHAR(32) NOT NULL DEFAULT 'SUBMITTED',
    reject_reason        VARCHAR(512),
    applicant_user_id    BIGINT,
    create_time          TIMESTAMP,
    update_time          TIMESTAMP
);

CREATE TABLE IF NOT EXISTS quarantine_record (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id   BIGINT      NOT NULL,
    vet_id           BIGINT      NOT NULL,
    quarantine_time  TIMESTAMP,
    quarantine_place VARCHAR(256),
    clinical_result  VARCHAR(32),
    lab_required     TINYINT      DEFAULT 0,
    conclusion       VARCHAR(32) NOT NULL,
    check_items      VARCHAR(1024),
    remark           VARCHAR(512),
    create_time      TIMESTAMP
);

CREATE TABLE IF NOT EXISTS test_report (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id BIGINT      NOT NULL,
    report_no      VARCHAR(64) NOT NULL,
    animal_purpose VARCHAR(32) NOT NULL,
    test_items     VARCHAR(512),
    lab_name       VARCHAR(128),
    report_date    DATE,
    result         VARCHAR(32) NOT NULL,
    file_no        VARCHAR(128),
    create_time    TIMESTAMP
);

CREATE TABLE IF NOT EXISTS animal_cert (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    cert_no            VARCHAR(64)  NOT NULL UNIQUE,
    cert_type          VARCHAR(16)  NOT NULL,
    application_id     BIGINT,
    source_cert_id     BIGINT,
    farmer_id          BIGINT,
    origin_county_code VARCHAR(12),
    destination_province VARCHAR(12),
    destination_city   VARCHAR(12),
    destination_address VARCHAR(256),
    animal_category    VARCHAR(64),
    quantity           INT,
    unit               VARCHAR(16),
    purpose            VARCHAR(32),
    transport_mode     VARCHAR(32),
    carrier            VARCHAR(128),
    vehicle_no         VARCHAR(64),
    issue_vet_id       BIGINT,
    issue_time         TIMESTAMP,
    valid_from         TIMESTAMP,
    valid_until        TIMESTAMP,
    distance_km        INT,
    status             VARCHAR(32)  NOT NULL DEFAULT 'NORMAL',
    revoke_reason      VARCHAR(512),
    create_time        TIMESTAMP,
    update_time        TIMESTAMP
);

CREATE TABLE IF NOT EXISTS arrival_report (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    cert_id         BIGINT      NOT NULL,
    report_time     TIMESTAMP,
    arrival_address VARCHAR(256),
    reporter        VARCHAR(64),
    contact         VARCHAR(32),
    deadline        TIMESTAMP,
    overdue         TINYINT      DEFAULT 0,
    status          VARCHAR(32) NOT NULL DEFAULT 'REPORTED',
    remark          VARCHAR(512),
    create_time     TIMESTAMP
);

CREATE TABLE IF NOT EXISTS isolation_record (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    arrival_id      BIGINT NOT NULL,
    cert_id         BIGINT NOT NULL,
    begin_date      DATE,
    planned_end_date DATE,
    actual_end_date DATE,
    result          VARCHAR(32),
    status          VARCHAR(32) NOT NULL DEFAULT 'ISOLATING',
    remark          VARCHAR(512),
    create_time     TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sys_config (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    config_key   VARCHAR(128) NOT NULL UNIQUE,
    config_value VARCHAR(256),
    config_desc  VARCHAR(256),
    create_time  TIMESTAMP,
    update_time  TIMESTAMP
);
