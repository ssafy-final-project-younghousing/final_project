package com.youthhousing.housing.adapter.out.market;

import static com.youthhousing.common.external.PublicDataClient.text;

import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import com.youthhousing.common.external.PublicDataClient;
import com.youthhousing.housing.adapter.out.persistence.HousingMapper;
import com.youthhousing.housing.application.result.market.BuildingView;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.w3c.dom.Element;
import tools.jackson.databind.json.JsonMapper;

/** 필지의 표제부를 조회합니다. 건물이 여러 개면 임의의 한 동을 선택하지 않습니다. */
@Component
@Profile("!api-contract")
public class BuildingLedgerAdapter {
    private static final String SOURCE = "https://apis.data.go.kr/1613000/BldRgstHubService/getBrTitleInfo";
    private final PublicDataClient client;
    private final HousingMapper mapper;
    private final JsonMapper json;

    public BuildingLedgerAdapter(PublicDataClient client, HousingMapper mapper, JsonMapper json) {
        this.client = client;
        this.mapper = mapper;
        this.json = json;
    }

    public BuildingView lookup(String sgg, String dong, String land, String bun, String ji) {
        if (sgg == null || !sgg.matches("[0-9]{5}") || dong == null || !dong.matches("[0-9]{5}")
            || land == null || !land.matches("[01]")) throw new IllegalArgumentException("법정동·대지 구분을 확인하세요.");
        String main = parcel(bun), sub = parcel(ji == null || ji.isBlank() ? "0" : ji);
        try {
            return lookupNormalized(sgg, dong, land, main, sub);
        } catch (IllegalStateException | NumberFormatException invalidSource) {
            throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
        }
    }

    private BuildingView lookupNormalized(String sgg, String dong, String land, String main, String sub) {
        String key = "building:" + sgg + ":" + dong + ":" + land + ":" + main + ":" + sub;
        String cached = mapper.cached(key);
        if (cached != null) {
            var view = json.readValue(cached, BuildingView.class);
            return new BuildingView(view.buildingLedgerId(), view.mgmBldrgstPk(), view.titleKind(),
                view.buildingName(), view.mainPurposeName(), view.etcPurpose(), view.structureName(),
                view.useApprovalYmd(), view.groundFloors(), view.undergroundFloors(), view.householdCnt(),
                view.totalAreaM2(), view.platAreaM2(), view.isViolationChecked(), view.noticeMessage(),
                view.fetchedAt(), "HIT");
        }
        var doc = PublicDataClient.xml(client.get(SOURCE, Map.of("sigunguCd", sgg, "bjdongCd", dong,
            "platGbCd", land, "bun", main, "ji", sub, "numOfRows", "1000", "pageNo", "1")));
        var items = PublicDataClient.elements(doc, "item");
        int total = Integer.parseInt(text(doc.getDocumentElement(), "totalCount"));
        if (items.size() != total) throw new IllegalStateException("건축물대장 페이지가 누락되었습니다.");
        for (var item : items) {
            if (!sgg.equals(text(item, "sigunguCd")) || !dong.equals(text(item, "bjdongCd"))
                || !land.equals(text(item, "platGbCd")) || !main.equals(text(item, "bun"))
                || !sub.equals(text(item, "ji"))) throw new IllegalStateException("건축물대장 필지가 다릅니다.");
        }
        var mains = items.stream().filter(i -> "0".equals(text(i, "mainAtchGbCd"))).toList();
        var candidates = mains.isEmpty() ? items : mains;
        BuildingView result = candidates.size() == 1 ? parse(candidates.getFirst())
            : new BuildingView(null, null, candidates.isEmpty() ? "NOT_FOUND" : "AMBIGUOUS",
                null, null, null, null, null, null, null, null, null, null, false,
                candidates.isEmpty() ? "조회된 표제부가 없어요. 필지와 기관 원문을 확인하세요."
                    : "같은 필지에 여러 건물이 있어요. 동을 특정한 대장을 원문에서 확인하세요.",
                Instant.now(), "FETCHED");
        mapper.cacheFor(key, json.writeValueAsString(result), SOURCE, 30 * 86400);
        return result;
    }

    public static BuildingView parse(Element item) {
        return new BuildingView(null, text(item, "mgmBldrgstPk"), "TITLE", text(item, "bldNm"),
            text(item, "mainPurpsCdNm"), text(item, "etcPurps"), text(item, "strctCdNm"),
            text(item, "useAprDay"), integer(item, "grndFlrCnt"), integer(item, "ugrndFlrCnt"),
            integer(item, "hhldCnt"), decimal(item, "totArea"), decimal(item, "platArea"), false,
            "위반 여부·등기 권리는 이 표제부로 판단하지 않아요. 기관 원문을 확인하세요.", Instant.now(), "FETCHED");
    }

    public static String parcel(String value) {
        if (value == null || !value.matches("[0-9]{1,4}")) throw new IllegalArgumentException("지번은 1~4자리 숫자입니다.");
        return String.format("%04d", Integer.parseInt(value));
    }

    private static Integer integer(Element item, String name) {
        String value = text(item, name);
        return value.isBlank() ? null : Integer.valueOf(value);
    }

    private static BigDecimal decimal(Element item, String name) {
        String value = text(item, name);
        return value.isBlank() ? null : new BigDecimal(value);
    }
}
