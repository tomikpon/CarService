package carservice.integration;

import carservice.domain.ServiceTask;
import carservice.domain.enumerate.OrderPriority;
import carservice.domain.enumerate.Specialization;
import carservice.service.RegistrationService;
import carservice.service.RepairOrderService;
import carservice.support.PostgresTestConfiguration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;

import java.math.BigDecimal;
import java.util.List;

@SpringBootTest
@AutoConfigureMockMvc
@Import({PostgresTestConfiguration.class, IntegrationTestConfiguration.class})
@Sql(scripts = "classpath:sql/cleanup.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
abstract class IntegrationTest {

    static final String VIN = "IT-VIN-001";
    static final String CORPORATE_VIN = "IT-CORP-001";

    @Autowired
    RegistrationService registrationService;

    @Autowired
    RepairOrderService orderService;

    void registerReferenceData() {
        registrationService.registerClient("C-1", "Anna Koval", "+380501112233");
        registrationService.registerCar(VIN, "Volkswagen", "Golf", 2018, "C-1");
        registrationService.registerCorporateClient("C-2", "Oleh Bondar", "+380502223344", "FleetCo",
                new BigDecimal("20"), new BigDecimal("10"));
        registrationService.registerCar(CORPORATE_VIN, "Toyota", "Corolla", 2022, "C-2");
        registrationService.registerMechanic("M-1", "Ivan", Specialization.GENERAL);
    }

    static List<ServiceTask> standardTasks(String orderId) {
        return List.of(
                new ServiceTask(orderId + "-T1", "Brake pads", new BigDecimal("150.00"), new BigDecimal("40.00"), Specialization.GENERAL),
                new ServiceTask(orderId + "-T2", "Oil change", new BigDecimal("100.00"), new BigDecimal("100.00"), Specialization.GENERAL));
    }

    void createApprovedOrder(String orderId, String vin, OrderPriority priority) {
        orderService.createOrder(orderId, vin, priority);
        orderService.addTasks(orderId, standardTasks(orderId));
        orderService.diagnose(orderId, "Routine service");
        orderService.approve(orderId);
    }

    void createInProgressOrder(String orderId, String vin, OrderPriority priority) {
        createApprovedOrder(orderId, vin, priority);
        orderService.assignMechanic(orderId, "M-1");
        orderService.startProgress(orderId);
    }
}
