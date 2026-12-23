CREATE TABLE apartment_complex_coordinate (
    complex_key VARCHAR(220) NOT NULL,
    sgg_code VARCHAR(5) NOT NULL,
    umd_name VARCHAR(64) NOT NULL,
    apt_name VARCHAR(120) NOT NULL,
    jibun VARCHAR(40) NOT NULL DEFAULT '',
    address_query VARCHAR(255) NOT NULL,
    lat DECIMAL(10, 7) NULL,
    lng DECIMAL(10, 7) NULL,
    h3_res7 VARCHAR(20) NULL,
    h3_res8 VARCHAR(20) NULL,
    source VARCHAR(40) NOT NULL,
    status VARCHAR(24) NOT NULL,
    retry_count INT NOT NULL DEFAULT 0,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (complex_key),
    INDEX idx_apt_coord_sgg_status (sgg_code, status),
    INDEX idx_apt_coord_h3_res7 (h3_res7, status),
    INDEX idx_apt_coord_h3_res8 (h3_res8, status),
    INDEX idx_apt_coord_updated_at (updated_at)
);

ALTER TABLE rent_hex_summary
    ADD COLUMN aggregation_version VARCHAR(24) NOT NULL DEFAULT 'DONG_V1' AFTER months,
    DROP PRIMARY KEY,
    ADD PRIMARY KEY (resolution, property_type, lease_type, months, aggregation_version, hex_id),
    ADD INDEX idx_rent_hex_agg_ver (resolution, property_type, lease_type, months, aggregation_version, data_version);
