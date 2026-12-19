package com.youthhousing.common.external;

import java.security.NoSuchAlgorithmException;

import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.function.Supplier;

/** 같은 멱등키의 다른 질문은 거부하고 이미 저장된 답변을 재사용합니다. */
@Component
public class IdempotentAiResponse {
    private final AiResponseMapper mapper;
    private final JsonMapper json;

    public IdempotentAiResponse(AiResponseMapper mapper, JsonMapper json) {
        this.mapper = mapper;
        this.json = json;
    }

    public synchronized <T> T get(long userId, String feature, long resourceId, String key,
        String input, Class<T> type, Supplier<T> generation) {
        String hash;
        try {
            hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest((resourceId + ":" + input).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
        var cached = mapper.find(userId, feature, key);
        if (cached != null) {
            if (!hash.equals(cached.requestHash())) throw new BusinessException(ErrorCode.IDEMPOTENCY_CONFLICT);
            return json.readValue(cached.payload(), type);
        }
        T result = generation.get();
        try {
            mapper.save(userId, feature, resourceId, key, hash, json.writeValueAsString(result));
        } catch (DuplicateKeyException race) {
            var winner = mapper.find(userId, feature, key);
            if (winner == null || !hash.equals(winner.requestHash())) throw new BusinessException(ErrorCode.IDEMPOTENCY_CONFLICT);
            return json.readValue(winner.payload(), type);
        }
        return result;
    }
}
