package com.youthhousing.common.external;

import java.io.IOException;

import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 공공데이터 HTTP/XML 전송만 담당합니다. 업무 필드의 해석은 각 도메인이 소유합니다. */
@Component
public class PublicDataClient {
    private final String key;
    private final HttpClient client = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(3)).build();

    public PublicDataClient(@Value("${DATA_GO_KR_SERVICE_KEY:}") String key) {
        this.key = key;
    }

    public static final class QuotaExceeded extends BusinessException {
        public QuotaExceeded() {
            super(ErrorCode.SERVICE_UNAVAILABLE);
        }
    }

    /** 공공데이터 포털이 서비스키·API 권한을 거부한 경우입니다. 응답 본문은 외부에 노출하지 않습니다. */
    public static final class ProviderDenied extends BusinessException {
        private final int status;
        private final String providerCode;

        public ProviderDenied(int status, String providerCode) {
            super(ErrorCode.SERVICE_UNAVAILABLE);
            this.status = status;
            this.providerCode = providerCode;
        }

        public int status() {
            return status;
        }

        public String providerCode() {
            return providerCode;
        }
    }

    public String get(String endpoint, Map<String, String> params) {
        if (key.isBlank()) throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
        String query = params.entrySet().stream()
            .map(e -> encode(e.getKey()) + "=" + encode(e.getValue()))
            .collect(Collectors.joining("&"));
        // Accept both portal encoded and decoded service keys, encode exactly once.
        String url = endpoint + "?serviceKey=" + encode(URLDecoder.decode(key, StandardCharsets.UTF_8))
            + "&" + query;
        try {
            var request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(20)).GET().build();
            var response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() == 429) throw new QuotaExceeded();
            if (response.statusCode() == 401 || response.statusCode() == 403) {
                throw new ProviderDenied(response.statusCode(), providerErrorCode(response.body()));
            }
            if (response.statusCode() != 200 || response.body().length() > 16_000_000) {
                throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
            }
            return response.body();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
        }
    }

    public static Document xml(String body) {
        try {
            var factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            var document = factory.newDocumentBuilder().parse(
                new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));
            String code = text(document.getDocumentElement(), "resultCode");
            if (!List.of("0", "00", "000", "0000").contains(code)
                && !(code.isBlank() && document.getDocumentElement().getTagName().equals("wantedDtl")
                && !text(document.getDocumentElement(), "servId").isBlank())) {
                throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
            }
            return document;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
        }
    }

    public static List<Element> elements(Document document, String tag) {
        var nodes = document.getElementsByTagName(tag);
        var items = new ArrayList<Element>();
        for (int i = 0; i < nodes.getLength(); i++) items.add((Element) nodes.item(i));
        return items;
    }

    public static String text(Element parent, String tag) {
        var nodes = parent.getElementsByTagName(tag);
        return nodes.getLength() == 0 ? "" : nodes.item(0).getTextContent().strip();
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static String providerErrorCode(String body) {
        if (body.contains("SERVICE_KEY_IS_NOT_REGISTERED_ERROR")) {
            return "SERVICE_KEY_IS_NOT_REGISTERED_ERROR";
        }
        if (body.contains("SERVICE_ACCESS_DENIED_ERROR")) {
            return "SERVICE_ACCESS_DENIED_ERROR";
        }
        return "PROVIDER_AUTH_ERROR";
    }
}
