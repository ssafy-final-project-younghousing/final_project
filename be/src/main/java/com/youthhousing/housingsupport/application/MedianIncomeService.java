package com.youthhousing.housingsupport.application;

import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import com.youthhousing.housingsupport.api.reference.dto.response.IncomeRow;
import com.youthhousing.housingsupport.api.reference.dto.response.MedianIncomeResponse;
import com.youthhousing.housingsupport.persistence.HousingSupportMapper;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Year;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

/** 보건복지부 공식 연도별 표를 수집합니다. 없는 연도의 값을 추정하지 않습니다. */
@Service
@Profile("!api-contract")
public class MedianIncomeService {
    public static final String SOURCE = "https://www.mohw.go.kr/menu.es?mid=a10708010900";
    private final HousingSupportMapper mapper;
    private final JsonMapper json;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3))
        .followRedirects(HttpClient.Redirect.NORMAL).build();

    public MedianIncomeService(HousingSupportMapper mapper, JsonMapper json) {
        this.mapper = mapper;
        this.json = json;
    }

    public synchronized MedianIncomeResponse get(Integer requestedYear) {
        int year = requestedYear == null ? Year.now().getValue() : requestedYear;
        if (year < 2000 || year > Year.now().getValue() + 1) throw new BusinessException(ErrorCode.INVALID_REQUEST);
        String cached = mapper.reference("median-income:" + year);
        if (cached != null) return json.readValue(cached, MedianIncomeResponse.class);
        try {
            var response = client.send(HttpRequest.newBuilder(URI.create(SOURCE))
                .timeout(Duration.ofSeconds(15)).GET().build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200 || response.body().length() > 2_000_000) {
                throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
            }
            var values = parse(response.body());
            values.forEach((baseYear, value) -> mapper.saveReference("median-income:" + baseYear,
                json.writeValueAsString(value), SOURCE));
            var result = values.get(year);
            if (result == null) throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
            return result;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
        } catch (IOException | IllegalStateException | NumberFormatException e) {
            throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
        }
    }

    public static Map<Integer, MedianIncomeResponse> parse(String html) {
        var tables = Pattern.compile("<table\\b[^>]*>.*?</table>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL).matcher(html);
        String selected = null;
        while (tables.find()) {
            String table = tables.group();
            if (table.contains("연도별 기준중위소득")) {
                if (selected != null) throw new IllegalStateException("중위소득 표가 중복됩니다.");
                selected = table;
            }
        }
        if (selected == null) throw new IllegalStateException("공식 중위소득 표 구조가 변경되었습니다.");
        var rows = Pattern.compile("<tr\\b[^>]*>(.*?)</tr>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL).matcher(selected);
        var result = new LinkedHashMap<Integer, MedianIncomeResponse>();
        while (rows.find()) {
            var matcher = Pattern.compile("<t[hd]\\b[^>]*>(.*?)</t[hd]>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL).matcher(rows.group(1));
            var cells = new ArrayList<String>();
            while (matcher.find()) cells.add(matcher.group(1).replaceAll("<[^>]+>", "").replace("&nbsp;", " ").strip());
            if (cells.isEmpty() || !cells.getFirst().matches("[0-9]{4}년")) continue;
            if (cells.size() != 8) throw new IllegalStateException("중위소득 가구 열이 변경되었습니다.");
            int year = Integer.parseInt(cells.getFirst().substring(0, 4));
            var values = new ArrayList<IncomeRow>();
            long previous = 0;
            for (int size = 1; size <= 7; size++) {
                if (!cells.get(size).matches("[0-9]{1,3}(,[0-9]{3})+")) throw new IllegalStateException("중위소득 금액 형식이 변경되었습니다.");
                long amount = Long.parseLong(cells.get(size).replace(",", ""));
                if (amount <= previous || amount > 100_000_000) throw new IllegalStateException("중위소득 금액을 확인할 수 없습니다.");
                previous = amount;
                values.add(new IncomeRow(size, amount, percent(amount, 50), amount, percent(amount, 150)));
            }
            if (result.put(year, new MedianIncomeResponse(year,
                "보건복지부 공식 기준 중위소득 · 원/월 · 비율 금액은 원 단위 반올림. 소득인정액·자격 판정을 대신하지 않습니다. " + SOURCE,
                values)) != null) throw new IllegalStateException("연도 중복");
        }
        if (result.isEmpty()) throw new IllegalStateException("공식 기준 연도가 없습니다.");
        return result;
    }

    private static long percent(long amount, int percent) {
        return BigDecimal.valueOf(amount).multiply(BigDecimal.valueOf(percent))
            .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP).longValueExact();
    }
}
