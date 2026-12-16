package com.youthhousing.contract;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.youthhousing.common.auth.AuthUserResolver;
import com.youthhousing.config.ContractOpenApiConfig;
import com.youthhousing.config.OpenApiConfig;
import com.youthhousing.housing.adapter.in.web.ContractExceptionHandler;
import com.youthhousing.housing.adapter.in.web.expense.ExpenseContractController;
import com.youthhousing.housing.adapter.in.web.homecard.HomeCardContractController;
import com.youthhousing.housing.adapter.in.web.market.MarketContractController;
import com.youthhousing.housing.config.HousingContractConfig;
import com.youthhousing.housingsupport.api.HousingSupportController;
import com.youthhousing.housingsupport.application.HousingSupportService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springdoc.core.configuration.SpringDocConfiguration;
import org.springdoc.core.configuration.SpringDocSpecPropertiesConfiguration;
import org.springdoc.core.properties.SpringDocConfigProperties;
import org.springdoc.webmvc.core.configuration.SpringDocWebMvcConfiguration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

@WebMvcTest({
    MarketContractController.class,
    HomeCardContractController.class,
    ExpenseContractController.class,
    HousingSupportController.class
})
@ActiveProfiles("api-contract")
@Import({
    ContractOpenApiConfig.class,
    OpenApiConfig.class,
    HousingContractConfig.class,
    ContractExceptionHandler.class,
    HousingSupportService.class
})
@ImportAutoConfiguration({
    SpringDocConfiguration.class,
    SpringDocSpecPropertiesConfiguration.class,
    SpringDocWebMvcConfiguration.class,
    SpringDocConfigProperties.class,
    org.springdoc.webmvc.core.configuration.MultipleOpenApiSupportConfiguration.class
})
class HousingContractControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean AuthUserResolver auth;

    @BeforeEach
    void authenticated() {
        when(auth.resolve(any())).thenReturn(Optional.of(1L));
    }

    @Test
    void valid_contract_request_is_explicitly_unimplemented() throws Exception {
        mvc.perform(
                        post("/api/expenses/preview")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
{"monthlyRentManwon":45,"maintenanceFeeManwon":8,"loanPrincipalManwon":1500,
 "loanAnnualRatePct":3.0,"loanRepaymentType":"INTEREST_ONLY"}
"""))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error.code").value("SERVICE_UNAVAILABLE"));
    }

    @Test
    void incomplete_or_negative_costs_are_rejected_before_stub() throws Exception {
        mvc.perform(
                        post("/api/expenses/preview")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"monthlyRentManwon\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.error.fields").isNotEmpty());
    }

    @Test
    void invalid_paging_is_rejected() throws Exception {
        mvc.perform(get("/api/home-cards").param("page", "-1").param("size", "51"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void protected_routes_do_not_trust_request_user_id() throws Exception {
        when(auth.resolve(any())).thenReturn(Optional.empty());
        mvc.perform(get("/api/home-cards").param("userId", "1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void repeated_scenario_keys_are_rejected() throws Exception {
        String input =
                "{\"monthlyRentManwon\":45,\"maintenanceFeeManwon\":8,\"loanPrincipalManwon\":0,"
                        + "\"loanAnnualRatePct\":0,\"loanRepaymentType\":\"INTEREST_ONLY\"}";
        mvc.perform(
                        post("/api/expenses/simulations")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"baseline\":"
                                                + input
                                                + ",\"scenarios\":[{\"scenarioKey\":\"same\",\"input\":"
                                                + input
                                                + "},{\"scenarioKey\":\"same\",\"input\":"
                                                + input
                                                + "}]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void missing_query_is_an_input_error() throws Exception {
        mvc.perform(get("/api/addresses/search")).andExpect(status().isBadRequest());
    }

    @Test
    void repayment_requires_its_conditional_input() throws Exception {
        mvc.perform(
                        post("/api/expenses/preview")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
{"monthlyRentManwon":45,"maintenanceFeeManwon":8,"loanPrincipalManwon":1500,
 "loanAnnualRatePct":3,"loanRepaymentType":"EQUAL_P_I"}
"""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void omitted_and_explicit_null_changes_remain_distinct() throws Exception {
        var mapper = tools.jackson.databind.json.JsonMapper.builder().build();
        var changes =
                mapper.readValue(
                        "{\"regionSigungu\":null,\"isHomeless\":false}",
                        com.youthhousing.housingsupport.api.dto.request.HousingProfileChangesRequest
                                .class);
        org.junit.jupiter.api.Assertions.assertEquals(
                java.util.Set.of("regionSigungu", "isHomeless"), changes.providedFields());
        org.junit.jupiter.api.Assertions.assertNull(changes.getRegionSigungu());
        org.junit.jupiter.api.Assertions.assertEquals(false, changes.getIsHomeless());
    }

    @Test
    void default_profile_does_not_register_contract_routes() {
        new org.springframework.boot.test.context.runner.ApplicationContextRunner()
                .withUserConfiguration(
                        MarketContractController.class,
                        HomeCardContractController.class,
                        ExpenseContractController.class,
                        HousingSupportController.class)
                .run(
                        context ->
                                org.assertj.core.api.Assertions.assertThat(context)
                                        .doesNotHaveBean(MarketContractController.class)
                                        .doesNotHaveBean(HomeCardContractController.class)
                                        .doesNotHaveBean(ExpenseContractController.class)
                                        .doesNotHaveBean(HousingSupportController.class));
    }

    @Test
    void generate_and_verify_swagger_contract() throws Exception {
        String document =
                mvc.perform(get("/v3/api-docs/feat1-feat2-contract"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.info.title").value("Feature 1·2 API 설계 계약"))
                        .andExpect(
                                jsonPath("$.paths['/api/expenses/simulations'].post.operationId")
                                        .value("contract_simulateExpense"))
                        .andExpect(jsonPath("$.paths['/api/policies/comparisons'].post").exists())
                        .andExpect(
                                jsonPath(
                                                "$.paths['/api/home-cards/{homeCardId}'].delete.responses['204'].content")
                                        .doesNotExist())
                        .andExpect(
                                jsonPath("$.components.schemas.ExpenseRequest.required").isArray())
                        .andExpect(
                                jsonPath(
                                                "$.paths['/api/expenses/preview'].post.requestBody.required")
                                        .value(true))
                        .andExpect(
                                jsonPath(
                                                "$.paths['/api/expenses/preview'].post.responses['503'].content['application/json'].examples.error.value.error.code")
                                        .value("SERVICE_UNAVAILABLE"))
                        .andExpect(
                                jsonPath(
                                                "$.components.schemas.ExpenseSnapshot.properties.totalMonthlyBurdenWon")
                                        .exists())
                        .andExpect(
                                jsonPath("$.components.schemas.HomeItem.properties.cardLabel")
                                        .exists())
                        .andExpect(
                                jsonPath(
                                                "$.components.schemas.HousingProfileResponse.properties.preferredRegions")
                                        .exists())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        mvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.info.title").value("청년 주거 안심 AI 비서 API — 구현"))
                .andExpect(jsonPath("$.paths['/api/expenses/preview']").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/policies/comparisons']").doesNotExist());
        Path output = Path.of("build/contracts/feat1-feat2.openapi.json");
        Files.createDirectories(output.getParent());
        Files.writeString(output, document);
    }
}
