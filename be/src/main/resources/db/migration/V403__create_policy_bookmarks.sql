CREATE TABLE housing_policy_bookmark (
 user_id BIGINT UNSIGNED NOT NULL,
 policy_id BIGINT UNSIGNED NOT NULL,
 policy_version_id BIGINT UNSIGNED NOT NULL,
 saved_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 PRIMARY KEY(user_id,policy_id),
 KEY ix_policy_bookmark_owner_date(user_id,saved_at,policy_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
