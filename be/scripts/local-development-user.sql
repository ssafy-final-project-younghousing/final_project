-- Local MySQL only. This is not a Flyway migration and must not be applied to deployment.
SET NAMES utf8mb4;
INSERT INTO users (user_id, provider, provider_user_id, nickname, last_login_at, created_at, updated_at)
SELECT 1, 'KAKAO', 'local-dev-user-1', '개발 사용자', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)
WHERE NOT EXISTS (SELECT 1 FROM users WHERE user_id = 1);
