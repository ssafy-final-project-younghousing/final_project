package com.youthhousing.housing.adapter.out.expense;

import static com.youthhousing.common.external.PublicDataClient.text;

import com.youthhousing.common.external.PublicDataClient;
import com.youthhousing.housing.adapter.out.persistence.HousingMapper;
import com.youthhousing.housing.application.port.out.expense.LoanRateReferencePort;
import com.youthhousing.housing.application.query.PropertyType;
import com.youthhousing.housing.application.result.expense.RateItem;
import com.youthhousing.housing.application.result.expense.RateResult;
import com.youthhousing.housing.application.result.expense.RateStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.DateTimeException;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.w3c.dom.Element;
import tools.jackson.databind.json.JsonMapper;

/** HF 실행 통계를 참고 금리로 제공하며 개인의 적용 금리로 확정하지 않습니다. */
@Component
@Profile("!api-contract")
public class HfLoanRateAdapter implements LoanRateReferencePort {
    private static final String SOURCE = "https://apis.data.go.kr/B551408/rent-loan-rate-multi-dimensional-info/dimensional-list";
    private static final String DISCLAIMER = "HF 전세자금보증 대출 실행 통계이며 개인 적용 금리·승인 조건이 아닙니다.";
    private final PublicDataClient client;
    private final HousingMapper mapper;
    private final JsonMapper json;

    public HfLoanRateAdapter(PublicDataClient client, HousingMapper mapper, JsonMapper json) {
        this.client = client;
        this.mapper = mapper;
        this.json = json;
    }

    @Override
    public RateResult jeonseLoanRates(String period, PropertyType property, String subtype, String age, String job) {
        validatePeriod(period);
        var codes = codes(property, subtype);
        var applied = new ArrayList<String>();
        var omitted = new ArrayList<String>();
        applied.add("loanYm=" + period);
        String mappedAge = age != null && age.matches("[1-9]") ? age : null;
        String mappedJob = job != null && job.matches("0[123]") ? job : null;
        if (age != null && mappedAge == null) omitted.add("ageBand: HF 연령대와 정확히 대응하지 않아 제외");
        if (job != null && mappedJob == null) omitted.add("jobCode: HF 직업 코드와 대응하지 않아 제외");
        if (mappedAge != null) applied.add("age=" + mappedAge);
        if (mappedJob != null) applied.add("jobCd=" + mappedJob);
        String key = "hf-rates:" + period + ":" + String.join(",", codes) + ":" + mappedAge + ":" + mappedJob;
        String cached = mapper.cached(key);
        if (cached != null) return json.readValue(cached, RateResult.class);
        var items = new ArrayList<RateItem>();
        try {
            for (String code : codes) {
                if (!code.isBlank()) applied.add("houseTycd=" + code);
                int seen = 0;
                for (int page = 1; page <= 100; page++) {
                    var query = new LinkedHashMap<String, String>();
                    query.put("loanYm", period); query.put("pageNo", String.valueOf(page));
                    query.put("numOfRows", "100"); query.put("dataType", "XML");
                    if (!code.isBlank()) query.put("houseTycd", code);
                    if (mappedAge != null) query.put("age", mappedAge);
                    if (mappedJob != null) query.put("jobCd", mappedJob);
                    var doc = PublicDataClient.xml(client.get(SOURCE, query));
                    var rows = PublicDataClient.elements(doc, "item");
                    for (var row : rows) items.add(parse(row, code.isBlank() ? null : code));
                    seen += rows.size();
                    int total = Integer.parseInt(text(doc.getDocumentElement(), "totalCount"));
                    if (seen >= total) break;
                    if (rows.isEmpty() || page == 100) throw new IllegalStateException("HF 페이지 누락");
                }
            }
            var result = new RateResult("HF", period, Instant.now(), items.isEmpty() ? RateStatus.NO_DATA : RateStatus.AVAILABLE,
                applied, omitted, items, DISCLAIMER);
            mapper.cacheFor(key, json.writeValueAsString(result), SOURCE, 86400);
            return result;
        } catch (RuntimeException unavailable) {
            String message = unavailable instanceof PublicDataClient.ProviderDenied denied
                && "SERVICE_KEY_IS_NOT_REGISTERED_ERROR".equals(denied.providerCode())
                ? "공공데이터 포털의 서비스키가 HF 전세자금보증 API에 등록되지 않았어요. 관리자에게 HF API 활용신청 승인을 확인해 주세요. "
                : "HF 자료를 조회하지 못했어요. API 권한·공급자 상태를 확인하거나 금리를 직접 입력하세요. ";
            return new RateResult("HF", period, null, RateStatus.UNAVAILABLE, applied, omitted, List.of(),
                message + DISCLAIMER);
        }
    }

    public static RateItem parse(Element row, String code) {
        BigDecimal avg = number(row, "avgLoanRat"), weighted = number(row, "avgLoanRat2");
        BigDecimal min = number(row, "minLoanRat"), max = number(row, "maxLoanRat");
        int count = Integer.parseInt(text(row, "cnt").replace(",", ""));
        if (count < 1 || min.signum() < 0 || max.compareTo(new BigDecimal("100")) > 0
            || min.compareTo(avg) > 0 || avg.compareTo(max) > 0
            || min.compareTo(weighted) > 0 || weighted.compareTo(max) > 0 || text(row, "bankNm").isBlank()) {
            throw new IllegalStateException("HF 통계 수치가 유효하지 않습니다.");
        }
        return new RateItem(text(row, "bankNm"), code, avg, weighted, min, max, count);
    }

    public static List<String> codes(PropertyType property, String subtype) {
        var values = switch (property == null ? PropertyType.ALL : property) {
            case ALL -> List.of("");
            case APARTMENT -> List.of("06");
            case OFFICETEL -> List.of("10");
            case MULTI_FAMILY -> List.of("01", "05");
            case SINGLE_FAMILY -> List.of("02", "03", "04");
        };
        if (subtype == null) return values;
        if (!values.contains(subtype)) throw new IllegalArgumentException("HF 주택 세부 코드를 확인하세요.");
        return List.of(subtype);
    }

    private static BigDecimal number(Element row, String name) {
        return new BigDecimal(text(row, name));
    }

    private static void validatePeriod(String period) {
        if (period != null && List.of("L1M", "L3M", "L1Y").contains(period)) return;
        if (period == null || !period.matches("[0-9]{6}")) throw new IllegalArgumentException("금리 조회 기간을 확인하세요.");
        try {
            var ym = YearMonth.parse(period, DateTimeFormatter.ofPattern("yyyyMM"));
            if (ym.isAfter(YearMonth.now())) throw new IllegalArgumentException("미래 대출 월은 조회할 수 없습니다.");
        } catch (DateTimeException invalidPeriod) {
            throw new IllegalArgumentException("유효한 대출 연월을 입력하세요.");
        }
    }
}
