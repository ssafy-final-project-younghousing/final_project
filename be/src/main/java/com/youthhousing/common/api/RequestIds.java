package com.youthhousing.common.api;

import java.util.UUID;
import org.slf4j.MDC;

/** 요청 추적 ID를 MDC에서 꺼낸다. {@link com.youthhousing.common.web.RequestIdFilter}가 요청마다 채운다. */
public final class RequestIds {

    public static final String HEADER = "X-Request-Id";
    public static final String MDC_KEY = "requestId";

    private RequestIds() {
    }

    public static String current() {
        String id = MDC.get(MDC_KEY);
        return id != null ? id : UUID.randomUUID().toString();
    }
}
