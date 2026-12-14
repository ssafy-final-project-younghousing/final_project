package com.youthhousing.auth.token;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSSigner;
import com.nimbusds.jose.JWSVerifier;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.youthhousing.auth.config.AuthProperties;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.text.ParseException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 자체 Access JWT (HS256). 클레임 sub = users.user_id, exp ≤ 1시간.
 * 검증은 서명·발급자·만료만 보고 DB를 조회하지 않는다.
 */
@Component
public class AccessTokenProvider {

    private static final Logger log = LoggerFactory.getLogger(AccessTokenProvider.class);
    static final int MIN_SECRET_BYTES = 32;
    static final Duration MAX_TTL = Duration.ofHours(1);

    private final JWSSigner signer;
    private final JWSVerifier verifier;
    private final String issuer;
    private final Duration ttl;
    private final Clock clock;

    // ───────────── (A) 생성자: 앱이 켜질 때 한 번 ─────────────
    public AccessTokenProvider(AuthProperties properties, Clock clock) {
        AuthProperties.Jwt jwt = properties.jwt();
        byte[] secret = secretBytes(jwt.secret());
        try {
            this.signer = new MACSigner(secret);
            this.verifier = new MACVerifier(secret);
        } catch (JOSEException e) {
            throw new IllegalStateException("auth.jwt.secret으로 서명 키를 만들 수 없습니다.", e);
        }
        if (jwt.accessTokenTtl() == null || jwt.accessTokenTtl().isNegative() || jwt.accessTokenTtl().isZero()
                || jwt.accessTokenTtl().compareTo(MAX_TTL) > 0) {
            throw new IllegalStateException("auth.jwt.access-token-ttl은 0초 초과 1시간 이하여야 합니다.");
        }
        this.issuer = jwt.issuer();
        this.ttl = jwt.accessTokenTtl();
        this.clock = clock;
    }

    // ───────────── (B) 발급: 로그인할 때 ─────────────
    public IssuedAccessToken issue(long userId) {
        Instant now = clock.instant();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(Long.toString(userId))
                .issuer(issuer)
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plus(ttl)))
                .build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        try {
            jwt.sign(signer);
        } catch (JOSEException e) {
            throw new IllegalStateException("Access 토큰 서명 실패", e);
        }
        return new IssuedAccessToken(jwt.serialize(), ttl.toSeconds());
    }

    // ───────────── (C) 검증: API 요청마다 ─────────────
    /** 유효한 토큰이면 사용자 ID. 서명·알고리즘·발급자·만료·sub 중 하나라도 틀리면 empty. */
    public Optional<Long> verify(String token) {
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            if (!JWSAlgorithm.HS256.equals(jwt.getHeader().getAlgorithm()) || !jwt.verify(verifier)) {
                return Optional.empty();
            }
            JWTClaimsSet claims = jwt.getJWTClaimsSet();
            Date exp = claims.getExpirationTime();
            if (exp == null || !clock.instant().isBefore(exp.toInstant()) || !issuer.equals(claims.getIssuer())) {
                return Optional.empty();
            }
            long userId = Long.parseLong(claims.getSubject());
            return userId > 0 ? Optional.of(userId) : Optional.empty();
        } catch (ParseException | JOSEException | NumberFormatException | NullPointerException e) {
            return Optional.empty();
        }
    }

    // ───────────── (D) 비밀키 준비 ─────────────
    private static byte[] secretBytes(String secret) {
        if (secret == null || secret.isBlank()) {
            log.warn("AUTH_JWT_SECRET이 없어 임시 서명 키를 만들었습니다. 재시작하면 발급한 Access 토큰이 모두 무효가 됩니다 (개발용).");
            byte[] random = new byte[MIN_SECRET_BYTES];
            new SecureRandom().nextBytes(random);
            return random;
        }
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("AUTH_JWT_SECRET은 32바이트 이상이어야 합니다 (HS256).");
        }
        return bytes;
    }

    // ───────────── (E) 발급 결과 ─────────────
    public record IssuedAccessToken(String token, long expiresInSeconds) {
    }
}