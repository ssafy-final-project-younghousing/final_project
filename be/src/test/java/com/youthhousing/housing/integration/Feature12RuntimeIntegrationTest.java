package com.youthhousing.housing.integration;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import com.youthhousing.housingsupport.persistence.HousingSupportMapper;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.youthhousing.MySqlTestcontainersConfiguration;
import com.youthhousing.common.auth.AuthUserResolver;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;
import java.util.UUID;

@SpringBootTest
@AutoConfigureMockMvc
@Import(MySqlTestcontainersConfiguration.class)
@Transactional
class Feature12RuntimeIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JsonMapper json;
    @Autowired HousingSupportMapper supportMapper;
    @MockitoBean AuthUserResolver auth;

    static final String HOME =
            """
{"cardLabel":"통합 검증","addressText":"테스트 주소","bjdCode":"1162010100","sggCode":"11620","bjdongCode":"10100","umdName":"봉천동","propertyType":"OFFICETEL","leaseType":"MONTHLY_RENT","areaM2":24,"depositManwon":2000,"monthlyRentManwon":45,"maintenanceFeeManwon":8}
""";
    static final String EXPENSE =
            """
{"monthlyRentManwon":45,"maintenanceFeeManwon":8,"loanPrincipalManwon":1500,"loanAnnualRatePct":4,"loanRepaymentType":"INTEREST_ONLY"}
""";

    @BeforeEach
    void authenticate() {
        when(auth.resolve(any()))
                .thenAnswer(
                        call -> {
                            var request = (HttpServletRequest) call.getArgument(0);
                            var id = request.getHeader("X-Test-User");
                            return id == null ? Optional.empty() : Optional.of(Long.valueOf(id));
                        });
    }

    @Test
    void exactCalculationWorksWithoutLogin() throws Exception {
        mvc.perform(
                        post("/api/expenses/preview")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(EXPENSE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalMonthlyBurdenWon").value(580000));
        String scenario =
                "{\"baseline\":"
                        + EXPENSE
                        + ",\"scenarios\":[{\"scenarioKey\":\"lower\",\"input\":"
                        + EXPENSE.replace("\"loanAnnualRatePct\":4", "\"loanAnnualRatePct\":3")
                        + "}]}";
        mvc.perform(
                        post("/api/expenses/simulations")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(scenario))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.scenarios[0].totalMonthlyBurdenWon").value(567500))
                .andExpect(jsonPath("$.data.scenarios[0].deltaMonthlyBurdenWon").value(-12500));
    }

    @Test
    void persistenceOwnerIsolationIdempotencyAndSoftDeletion() throws Exception {
        String key = UUID.randomUUID().toString();
        var first =
                mvc.perform(
                                post("/api/home-cards")
                                        .header("X-Test-User", "1")
                                        .header("Idempotency-Key", key)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(HOME))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        long id = json.readTree(first).path("data").path("card").path("homeCardId").asLong();
        mvc.perform(
                        post("/api/home-cards")
                                .header("X-Test-User", "1")
                                .header("Idempotency-Key", key)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(HOME))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.card.homeCardId").value(id));
        mvc.perform(
                        post("/api/home-cards")
                                .header("X-Test-User", "1")
                                .header("Idempotency-Key", key)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(HOME.replace("2000", "3000")))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/home-cards/" + id).header("X-Test-User", "2"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/home-cards/" + id)).andExpect(status().isUnauthorized());
        mvc.perform(
                        post("/api/home-cards/" + id + "/expenses")
                                .header("X-Test-User", "1")
                                .header("Idempotency-Key", UUID.randomUUID())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(EXPENSE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.expenseAnalysisId").isNumber());
        mvc.perform(get("/api/home-cards/" + id + "/expenses").header("X-Test-User", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].totalMonthlyBurdenWon").value(580000));
        mvc.perform(delete("/api/home-cards/" + id).header("X-Test-User", "1"))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/home-cards/" + id).header("X-Test-User", "1"))
                .andExpect(status().isNotFound());
    }

    @Test
    void profileFalseNullAndComparisonNeverMutateSavedProfile() throws Exception {
        String profile = "{\"regionSigungu\":\"관악구\",\"isHomeless\":false}";
        mvc.perform(
                        put("/api/housing-profile")
                                .header("X-Test-User", "1")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(profile))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isHomeless").value(false));
        mvc.perform(
                        post("/api/policies/comparisons")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"baseline\":"
                                                + profile
                                                + ",\"changes\":{\"regionSigungu\":null,\"isHomeless\":true}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.effectiveScenario.regionSigungu").isEmpty())
                .andExpect(jsonPath("$.data.effectiveBaseline.isHomeless").value(false))
                .andExpect(jsonPath("$.data.status").value("INCOMPLETE"));
        mvc.perform(get("/api/housing-profile").header("X-Test-User", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.regionSigungu").value("관악구"));
    }
    @Test
    void policyBookmarksAreIdempotentAndIsolatedPerAccount() throws Exception {
        var row = new java.util.HashMap<String, Object>();
        row.put("id", 9001L); row.put("kind", "POLICY"); row.put("version", 2L);
        row.put("title", "통합 검증 정책"); row.put("source", "TEST");
        row.put("list", "{}"); row.put("hash", "a".repeat(64));
        row.put("url", "https://www.bokjiro.go.kr/");
        row.put("detail", "{\"policyId\":9001,\"policyVersionId\":2,\"versionNo\":1,\"title\":\"통합 검증 정책\"}");
        supportMapper.saveCatalog(row);
        mvc.perform(get("/api/policies/bookmarks")).andExpect(status().isUnauthorized());
        for (int retry = 0; retry < 2; retry++) {
            mvc.perform(put("/api/policies/9001/bookmark").header("X-Test-User", "1")
                .contentType(MediaType.APPLICATION_JSON).content("{\"policyVersionId\":2}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.saved").value(true));
        }
        mvc.perform(get("/api/policies/bookmarks").header("X-Test-User", "1"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(1))
            .andExpect(jsonPath("$.data.items[0].policyVersionId").value(2));
        mvc.perform(delete("/api/policies/9001/bookmark").header("X-Test-User", "2"))
            .andExpect(status().isNoContent());
        mvc.perform(get("/api/policies/9001/bookmark").header("X-Test-User", "1"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.saved").value(true));
        mvc.perform(get("/api/policies/bookmarks").header("X-Test-User", "2"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(0));
        mvc.perform(put("/api/policies/9001/bookmark").header("X-Test-User", "1")
            .contentType(MediaType.APPLICATION_JSON).content("{\"policyVersionId\":999}"))
            .andExpect(status().isNotFound());
        mvc.perform(delete("/api/policies/9001/bookmark").header("X-Test-User", "1"))
            .andExpect(status().isNoContent());
        mvc.perform(get("/api/policies/9001")).andExpect(status().isOk());
    }

}
