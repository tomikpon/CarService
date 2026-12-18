package carservice.repository;

import carservice.domain.enums.OrderStatus;
import carservice.domain.model.RepairOrder;

import java.util.List;
import java.util.Optional;

public interface RepairOrderRepository {

    void save(RepairOrder order);

    Optional<RepairOrder> findById(String id);

    boolean existsById(String id);

    List<RepairOrder> findAll();

    List<RepairOrder> findByStatus(OrderStatus status);

    List<RepairOrder> findByVin(String vin);

    List<RepairOrder> findByMechanicId(String mechanicId);
}
