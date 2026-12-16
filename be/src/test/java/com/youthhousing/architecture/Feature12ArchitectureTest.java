package com.youthhousing.architecture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.youthhousing.housing.adapter.in.web.expense.ExpenseContractController;
import com.youthhousing.housing.adapter.in.web.expense.dto.request.SimulateExpensesRequest;
import com.youthhousing.housing.adapter.in.web.homecard.HomeCardContractController;
import com.youthhousing.housing.adapter.in.web.market.MarketContractController;
import com.youthhousing.housing.application.port.out.market.MarketDataPort;
import com.youthhousing.housing.application.result.market.AddressResult;
import com.youthhousing.housing.application.service.market.MarketApplicationService;
import com.youthhousing.housingsupport.api.HousingSupportController;
import com.youthhousing.housingsupport.api.dto.request.HousingProfileChangesRequest;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

class Feature12ArchitectureTest {
    private static final Path SOURCE = Path.of("src/main/java/com/youthhousing");
    private static final List<String> FEATURES = List.of("housing");

    @Test
    void core_does_not_depend_on_web_framework_or_persistence() throws Exception {
        int checked = 0;
        for (String feature : FEATURES) {
            try (var paths = Files.walk(SOURCE.resolve(feature))) {
                for (Path path : paths.filter(p -> p.toString().endsWith(".java")).toList()) {
                    String relative = SOURCE.relativize(path).toString();
                    if (!relative.contains("/application/") && !relative.contains("/domain/"))
                        continue;
                    for (String line : Files.readAllLines(path)) {
                        if (!line.startsWith("import ")) continue;
                        for (String forbidden :
                                List.of(
                                        "org.springframework.",
                                        "org.apache.ibatis.",
                                        "jakarta.",
                                        "javax.servlet.",
                                        "com.fasterxml.",
                                        "tools.jackson.",
                                        "io.swagger.",
                                        ".adapter.",
                                        ".api.",
                                        ".persistence.")) {
                            assertFalse(
                                    line.contains(forbidden),
                                    relative + " imports outer layer: " + line);
                        }
                    }
                    checked++;
                }
            }
        }
        assertTrue(checked > 0, "Core source files must actually be checked");
    }

    @Test
    void feature1_controllers_depend_on_input_port_interfaces() {
        for (Class<?> controller :
                List.of(
                        MarketContractController.class,
                        HomeCardContractController.class,
                        ExpenseContractController.class)) {
            var constructors = controller.getConstructors();
            assertEquals(1, constructors.length);
            for (Class<?> dependency : constructors[0].getParameterTypes()) {
                assertTrue(dependency.isInterface());
                assertTrue(dependency.getPackageName().contains(".application.port.in."));
            }
        }
    }

    @Test
    void application_service_invokes_the_output_port() {
        MarketDataPort port = mock(MarketDataPort.class);
        AddressResult expected = new AddressResult(List.of(), false);
        when(port.addressSearch("봉천동", 10)).thenReturn(expected);
        var service = new MarketApplicationService(port);
        assertSame(expected, service.addressSearch("봉천동", 10));
        verify(port).addressSearch("봉천동", 10);
    }

    @Test
    void mvc_changes_preserve_null_false_and_immutable_presence() {
        var mapper = tools.jackson.databind.json.JsonMapper.builder().build();
        var request =
                mapper.readValue(
                        "{\"regionSigungu\":null,\"isHomeless\":false}",
                        HousingProfileChangesRequest.class);
        assertEquals(java.util.Set.of("regionSigungu", "isHomeless"), request.providedFields());
        assertNull(request.getRegionSigungu());
        assertEquals(false, request.getIsHomeless());
        assertThrows(
                UnsupportedOperationException.class, () -> request.providedFields().add("ageBand"));
    }

    @Test
    void nested_web_requests_map_to_framework_free_commands() {
        var mapper = tools.jackson.databind.json.JsonMapper.builder().build();
        String input =
                "{\"monthlyRentManwon\":45,\"maintenanceFeeManwon\":8,\"loanPrincipalManwon\":1500,"
                        + "\"loanAnnualRatePct\":3,\"loanRepaymentType\":\"INTEREST_ONLY\"}";
        var request =
                mapper.readValue(
                        "{\"baseline\":"
                                + input
                                + ",\"scenarios\":[{\"scenarioKey\":\"base\",\"input\":"
                                + input
                                + "}]}",
                        SimulateExpensesRequest.class);
        var command = request.toCommand();
        assertEquals(45L, command.baseline().monthlyRentManwon());
        assertEquals("base", command.scenarios().getFirst().scenarioKey());
        assertEquals(1500L, command.scenarios().getFirst().input().loanPrincipalManwon());
        assertFalse(command.getClass().getPackageName().contains("adapter"));
    }

    @Test
    void rent_type_uses_readable_names_and_accepts_legacy_input() {
        var mapper = tools.jackson.databind.json.JsonMapper.builder().build();
        var legacy =
                mapper.readValue(
                        "\"WOLSE\"",
                        com.youthhousing.housing.adapter.in.web.RentalTypeRequest.class);
        var current =
                mapper.readValue(
                        "\"MONTHLY_RENT\"",
                        com.youthhousing.housing.adapter.in.web.RentalTypeRequest.class);
        assertEquals(current, legacy);
        assertEquals(com.youthhousing.housing.domain.HomeLeaseType.MONTHLY_RENT, legacy.toDomain());
        assertEquals(
                com.youthhousing.housing.domain.HomeLeaseType.JEONSE,
                com.youthhousing.housing.adapter.in.web.RentalTypeRequest.JEONSE.toDomain());
    }

    @Test
    void only_feature1_housing_owns_hexagonal_layers() throws Exception {
        for (String formerRoot : List.of("market", "homecard", "expense")) {
            assertFalse(
                    Files.exists(SOURCE.resolve(formerRoot)),
                    "Feature package escaped housing: " + formerRoot);
        }
        try (var paths = Files.walk(SOURCE.resolve("housing"))) {
            for (Path path : paths.filter(p -> p.toString().endsWith(".java")).toList()) {
                String relative = SOURCE.relativize(path).toString();
                String expectedPackage =
                        "package com.youthhousing."
                                + SOURCE.relativize(path.getParent()).toString().replace('/', '.')
                                + ";";
                assertTrue(
                        Files.readString(path).contains(expectedPackage),
                        "Package does not match housing path: " + relative);
                for (String line : Files.readAllLines(path)) {
                    if (!line.startsWith("import com.youthhousing.")) continue;
                    assertFalse(
                            line.matches(
                                    ".*com\\.youthhousing\\.(lease|refund|auth|housingsupport)\\..*"),
                            relative + " imports legacy MVC implementation: " + line);
                    if (relative.contains("/application/") || relative.contains("/domain/")) {
                        assertTrue(
                                line.startsWith("import com.youthhousing.housing.application.")
                                        || line.startsWith(
                                                "import com.youthhousing.housing.domain."),
                                relative + " core imports another layer: " + line);
                    }
                    if (relative.contains("/domain/")) {
                        assertTrue(
                                line.startsWith("import com.youthhousing.housing.domain."),
                                relative + " domain imports application: " + line);
                    }
                }
            }
        }
    }

    @Test
    void feature2_uses_mvc_service_without_ports_or_adapters() {
        var constructor = HousingSupportController.class.getConstructors()[0];
        assertArrayEquals(
                new Class<?>[] {
                    com.youthhousing.housingsupport.application.HousingSupportService.class
                },
                constructor.getParameterTypes());
        assertTrue(
                com.youthhousing.housingsupport.application.HousingSupportService.class
                        .isAnnotationPresent(org.springframework.stereotype.Service.class));
        assertEquals(
                0,
                com.youthhousing.housingsupport.application.HousingSupportService.class
                        .getInterfaces()
                        .length);
        assertFalse(Files.exists(SOURCE.resolve("housingsupport/adapter")));
        assertFalse(Files.exists(SOURCE.resolve("housingsupport/application/port")));
        assertFalse(Files.exists(SOURCE.resolve("housing/application/port/in/support")));
    }
}
