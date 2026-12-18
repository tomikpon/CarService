package carservice.repository;

import carservice.domain.RepairOrder;
import carservice.domain.enumerate.OrderStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RepairOrderRepository extends JpaRepository<RepairOrder, String> {

    @Override
    @EntityGraph(attributePaths = {"tasks", "history", "car", "car.owner", "mechanic"})
    Optional<RepairOrder> findById(String id);

    @Override
    @EntityGraph(attributePaths = {"car", "mechanic"})
    List<RepairOrder> findAll();

    @Query("""
            select t.id from RepairOrder o
            join o.tasks t
            where o.id <> :orderId
            and t.id in :taskIds
            """)
    List<String> findTaskIdsInOtherOrders(@Param("orderId") String orderId, @Param("taskIds") List<String> taskIds);

    @Query("""
            select distinct o from RepairOrder o
            left join fetch o.tasks
            left join fetch o.car c
            left join fetch c.owner
            left join fetch o.mechanic
            where o.status = :status
            """)
    List<RepairOrder> findByStatus(@Param("status") OrderStatus status);

    @Query("""
            select distinct o from RepairOrder o
            left join fetch o.tasks
            left join fetch o.car c
            left join fetch c.owner
            left join fetch o.mechanic
            where c.vin = :vin
            """)
    List<RepairOrder> findByVin(@Param("vin") String vin);

    @Query("""
            select distinct o from RepairOrder o
            left join fetch o.tasks
            left join fetch o.car c
            left join fetch c.owner
            join fetch o.mechanic m
            where m.id = :mechanicId
            and o.status not in :excludedStatuses
            """)
    List<RepairOrder> findByMechanicIdExcludingStatuses(@Param("mechanicId") String mechanicId,
                                                        @Param("excludedStatuses") List<OrderStatus> excludedStatuses);
}
