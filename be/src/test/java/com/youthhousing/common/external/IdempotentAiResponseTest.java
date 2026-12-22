package com.youthhousing.common.external;

import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class IdempotentAiResponseTest {
    @Test
    void replayDoesNotGenerateAgainAndDifferentInputConflicts() {
        var mapper = mock(AiResponseMapper.class);
        var json = JsonMapper.builder().build();
        var service = new IdempotentAiResponse(mapper, json);
        var stored = new AiResponseMapper.CachedResponse[1];
        when(mapper.find(1L, "POLICY", "key")).thenAnswer(call -> stored[0]);
        doAnswer(call -> {
            stored[0] = new AiResponseMapper.CachedResponse(call.getArgument(4), call.getArgument(5));
            return null;
        }).when(mapper).save(eq(1L), eq("POLICY"), eq(2L), eq("key"), anyString(), anyString());
        var calls = new AtomicInteger();
        assertEquals("answer", service.get(1L, "POLICY", 2L, "key", "question", String.class,
            () -> { calls.incrementAndGet(); return "answer"; }));
        assertEquals("answer", service.get(1L, "POLICY", 2L, "key", "question", String.class,
            () -> { fail("must reuse stored answer"); return ""; }));
        var error = assertThrows(BusinessException.class, () -> service.get(
            1L, "POLICY", 2L, "key", "changed question", String.class, () -> "wrong"));
        assertEquals(ErrorCode.IDEMPOTENCY_CONFLICT, error.errorCode());
        assertEquals(1, calls.get());
    }
}
