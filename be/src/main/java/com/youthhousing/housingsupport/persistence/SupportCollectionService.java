package com.youthhousing.housingsupport.persistence;

import java.security.NoSuchAlgorithmException;
import java.util.List;

import com.youthhousing.common.external.PublicDataClient;
import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import org.w3c.dom.Element;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import static com.youthhousing.common.external.PublicDataClient.text;

/** 복지로와 마이홈의 실제 원문만 보관합니다. 자유 서술에서 자격 규칙을 추정하지 않습니다. */
@Service
@Profile("!api-contract")
public class SupportCollectionService {
    private final PublicDataClient client;
    private final HousingSupportMapper mapper;
    private final JsonMapper json;

    public SupportCollectionService(PublicDataClient client, HousingSupportMapper mapper, JsonMapper json) {
        this.client = client;
        this.mapper = mapper;
        this.json = json;
    }

    public int collectPolicies(boolean local) {
        String base = local ? "https://apis.data.go.kr/B554287/LocalGovernmentWelfareInformations"
            : "https://apis.data.go.kr/B554287/NationalWelfareInformationsV001";
        String operation = local ? "LcgvWelfarelist" : "NationalWelfarelistV001";
        int seen = 0, saved = 0;
        boolean summaryOnly = false;
        for (int page = 1; page <= 200; page++) {
            var document = PublicDataClient.xml(client.get(base + "/" + operation, Map.of(
                "callTp", "L", "pageNo", String.valueOf(page), "numOfRows", "100",
                "srchKeyCode", "003", "searchWrd", "주거")));
            var items = PublicDataClient.elements(document, "servList");
            int total = Integer.parseInt(text(document.getDocumentElement(), "totalCount"));
            for (var item : items) {
                String themes = text(item, local ? "intrsThemaNmArray" : "intrsThemaArray");
                String title = text(item, "servNm");
                // Provider search may match unrelated text; only retain the explicit housing theme/title.
                if (!themes.contains("주거") && !title.matches(".*(주택|주거|월세|전세|임대).*")) continue;
                try {
                    collectPolicy(base, item, local, summaryOnly);
                } catch (PublicDataClient.QuotaExceeded exhausted) {
                    summaryOnly = true;
                    collectPolicy(base, item, local, true);
                }
                saved++;
            }
            seen += items.size();
            if (seen >= total) return saved;
            if (items.isEmpty()) throw new IllegalStateException("정책 목록 페이지 누락");
        }
        throw new IllegalStateException("정책 목록 수집 한도 초과");
    }

    private void collectPolicy(String base, Element item, boolean local, boolean summaryOnly) {
        String sourceId = text(item, "servId");
        var doc = summaryOnly ? null : PublicDataClient.xml(client.get(base + "/" + (local ? "LcgvWelfaredetailed" : "NationalWelfaredetailedV001"),
            Map.of("callTp", "D", "servId", sourceId)));
        var detail = summaryOnly ? item : doc.getDocumentElement();
        if (!sourceId.equals(text(detail, "servId"))) throw new IllegalStateException("정책 상세 식별자 불일치");
        String source = local ? "BOKJIRO_LOCAL" : "BOKJIRO_NATIONAL";
        long id = id(source + ":" + sourceId);
        // 상세 조회 한도를 소진해도 기존 상세 원문은 요약으로 덮어쓰지 않는다.
        if (summaryOnly && (mapper.currentVersion("POLICY", id) != null || text(item, "servDgst").isBlank())) return;
        String url = text(item, "servDtlLink");
        var blocks = map("summaryText", summaryOnly ? text(item, "servDgst") : text(detail, local ? "servDgst" : "wlfareInfoOutlCn"),
            "targetText", text(detail, local ? "sprtTrgtCn" : "tgtrDtlCn"),
            "selectionText", text(detail, "slctCritCn"), "benefitText", text(detail, "alwServCn"),
            "applicationText", local ? text(detail, "aplyMtdCn") : text(detail, "applmetList"),
            "contactText", local ? text(detail, "inqplCtadrList") : text(detail, "rprsCtadr"));
        var value = map("policyId", id, "title", text(item, "servNm"), "source", source,
            "regionSido", local ? blank(text(item, "ctpvNm")) : null,
            "regionSigungu", local ? blank(text(item, "sggNm")) : null,
            "deptName", text(item, local ? "bizChrDeptNm" : "jurMnofNm"),
            "supportCycle", text(item, "sprtCycNm"), "provisionType", text(item, "srvPvsnNm"),
            "onlineApplyYn", local ? null : blank(text(item, "onapPsbltYn")),
            "detailUrl", url, "blocks", blocks, "resources", List.of(),
            "sourceModifiedYmd", blank(text(item, "lastModYmd")),
            "effectiveStartYmd", blank(text(detail, "enfcBgngYmd")),
            "effectiveEndYmd", blank(text(detail, "enfcEndYmd")));
        String hash = hash(json.writeValueAsString(value));
        Long previous = mapper.currentVersion("POLICY", id);
        long version = hash.equals(mapper.sourceHash("POLICY", id)) && previous != null ? previous : System.currentTimeMillis();
        value.put("policyVersionId", version);
        value.put("versionNo", mapper.versionCount("POLICY", id) + (previous != null && version == previous ? 0 : 1));
        value.put("lastCheckedAt", Instant.now().toString());
        var list = new LinkedHashMap<>(value);
        list.put("summarySnippet", text(item, "servDgst"));
        list.put("matchState", "REVIEW_REQUIRED");
        list.put("ruleChecks", List.of());
        save("POLICY", id, version, value, list, hash, url);
    }

    public int collectNotices() {
        String endpoint = "https://apis.data.go.kr/1613000/HWSPR02/rsdtRcritNtcList";
        int seen = 0;
        for (int page = 1; page <= 100; page++) {
            var root = json.readTree(client.get(endpoint, Map.of("pageNo", String.valueOf(page), "numOfRows", "100", "_type", "json")));
            var response = root.path("response");
            if (!"00".equals(response.path("header").path("resultCode").asText())) throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
            var body = response.path("body");
            var items = body.path("item");
            if (!items.isArray()) throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
            for (var n : items) collectNotice(n);
            seen += items.size();
            if (seen >= body.path("totalCount").asInt()) return seen;
            if (items.isEmpty()) throw new IllegalStateException("모집공고 페이지 누락");
        }
        throw new IllegalStateException("모집공고 수집 한도 초과");
    }

    private void collectNotice(JsonNode n) {
        long id = id("MYHOME:" + n.path("pblancId").asText() + ":" + n.path("houseSn").asText());
        var value = map("noticeId", id, "noticeKind", "RENT", "pblancId", n.path("pblancId").asText(),
            "houseSn", n.path("houseSn").asText(), "title", n.path("pblancNm").asText(),
            "statusName", n.path("sttusNm").asText(), "supplyInsttName", n.path("suplyInsttNm").asText(),
            "houseTypeName", n.path("houseTyNm").asText(), "supplyTypeName", n.path("suplyTyNm").asText(),
            "brtcName", n.path("brtcNm").asText(), "signguName", n.path("signguNm").asText(),
            "fullAddress", n.path("fullAdres").asText(), "complexName", n.path("hsmpNm").asText(),
            "beginYmd", n.path("beginDe").asText(), "endYmd", n.path("endDe").asText(),
            "rcritPblancYmd", n.path("rcritPblancDe").asText(), "winnerAnnounceYmd", n.path("przwnerPresnatnDe").asText(),
            "totalSupplyCount", n.path("sumSuplyCo").isMissingNode() ? null : n.path("sumSuplyCo").asInt(),
            "minDepositRaw", n.path("rentGtn").asText(), "minMonthlyRentRaw", n.path("mtRntchrg").asText(),
            "amountUnitVerified", false, "unitNoticeMessage", "공급 단위별 금액은 기관 원문에서 확인하세요.",
            "noticeUrl", n.path("pcUrl").asText(), "pcUrl", n.path("pcUrl").asText(),
            "mobileUrl", n.path("mobileUrl").asText(), "contactText", n.path("refrnc").asText());
        String hash = hash(json.writeValueAsString(value));
        Long previous = mapper.currentVersion("NOTICE", id);
        long version = hash.equals(mapper.sourceHash("NOTICE", id)) && previous != null ? previous : System.currentTimeMillis();
        value.put("activeVersionNo", mapper.versionCount("NOTICE", id) + (previous != null && version == previous ? 0 : 1));
        value.put("lastCheckedAt", Instant.now().toString());
        save("NOTICE", id, version, value, value, hash, n.path("pcUrl").asText());
    }

    private void save(String kind, long id, long version, Map<String, Object> detail,
        Map<String, Object> list, String hash, String url) {
        mapper.saveCatalog(map("id", id, "kind", kind, "version", version, "title", detail.get("title"),
            "source", detail.getOrDefault("source", "MYHOME"), "sido", detail.get("regionSido"),
            "sigungu", detail.get("regionSigungu"), "list", json.writeValueAsString(list),
            "detail", json.writeValueAsString(detail), "hash", hash, "url", url));
    }

    private static Map<String, Object> map(Object... pairs) {
        var values = new LinkedHashMap<String, Object>();
        for (int i = 0; i < pairs.length; i += 2) values.put((String) pairs[i], pairs[i + 1]);
        return values;
    }

    private static String blank(String value) {
        return value.isBlank() ? null : value;
    }

    private static long id(String value) {
        return Long.parseUnsignedLong(hash(value).substring(0, 13), 16);
    }

    private static String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
