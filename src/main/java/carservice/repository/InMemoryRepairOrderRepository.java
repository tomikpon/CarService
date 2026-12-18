package carservice.repository;

import carservice.domain.enums.OrderStatus;
import carservice.domain.exception.DomainException;
import carservice.domain.model.RepairOrder;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

public class InMemoryRepairOrderRepository implements RepairOrderRepository {

    private final Map<String, RepairOrder> orders = new HashMap<>();

    @Override
    public void save(RepairOrder order) {
        if (order == null) {
            throw new DomainException("Order to save must not be null");
        }
        orders.put(order.getId(), order.copy());
    }

    @Override
    public Optional<RepairOrder> findById(String id) {
        return Optional.ofNullable(orders.get(id)).map(RepairOrder::copy);
    }

    @Override
    public boolean existsById(String id) {
        return orders.containsKey(id);
    }

    @Override
    public List<RepairOrder> findAll() {
        return find(o -> true);
    }

    @Override
    public List<RepairOrder> findByStatus(OrderStatus status) {
        return find(o -> o.getStatus() == status);
    }

    @Override
    public List<RepairOrder> findByVin(String vin) {
        return find(o -> o.getCar().getVin().equals(vin));
    }

    @Override
    public List<RepairOrder> findByMechanicId(String mechanicId) {
        return find(o -> o.getMechanic() != null && o.getMechanic().getId().equals(mechanicId)
                && o.getStatus() != OrderStatus.COMPLETED && o.getStatus() != OrderStatus.CANCELLED);
    }

    private List<RepairOrder> find(Predicate<RepairOrder> filter) {
        return orders.values().stream().filter(filter).map(RepairOrder::copy).toList();
    }
}
