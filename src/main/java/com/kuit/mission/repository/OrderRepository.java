package com.kuit.mission.repository;

import com.kuit.mission.domain.PurchaseOrder;
import com.kuit.mission.dto.OrderResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface OrderRepository extends JpaRepository<PurchaseOrder, Long> {
    @Query("select o from PurchaseOrder o join fetch o.member order by o.id")
    List<PurchaseOrder> findAllWithMember();

    @Query(
            value = "select o from PurchaseOrder o join fetch o.member",
            countQuery = "select count(o) from PurchaseOrder o"
    )
    Page<PurchaseOrder> findPageWithMember(Pageable pageable);

    @Query(
            value = """
                select new com.kuit.mission.dto.OrderResponse(
                    o.id, m.name, o.itemName, o.price
                )
                from PurchaseOrder o
                join o.member m
                """,
            countQuery = "select count(o) from PurchaseOrder o"
    )
    Page<OrderResponse> findPageAsDto(Pageable pageable);
}
