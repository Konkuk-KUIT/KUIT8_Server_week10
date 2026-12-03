package com.kuit.mission.repository;

import com.kuit.mission.domain.PurchaseOrder;
import com.kuit.mission.dto.OrderResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface OrderRepository extends JpaRepository<PurchaseOrder, Long> {
    // TODO: 주문과 회원을 함께 조회하도록 Fetch Join 쿼리를 작성하세요.
    // 구현할 때 default와 본문을 제거하고 @Query를 사용하세요.
    @Query("""
        select o
        from PurchaseOrder o
        join fetch o.member
        order by o.id asc
        """)
    List<PurchaseOrder> findAllWithMember();

    // TODO: 회원을 함께 조회하는 페이지 쿼리와 전체 건수 쿼리를 작성하세요.
    @Query(
            value = """
                select o
                from PurchaseOrder o
                join fetch o.member
                """,
            countQuery = """
                select count(o)
                from PurchaseOrder o
                """
    )
    Page<PurchaseOrder> findPageWithMember(Pageable pageable);

    // TODO: 응답에 필요한 필드로 OrderResponse를 직접 생성하는 쿼리를 작성하세요.
    @Query(
            value = """
                select new com.kuit.mission.dto.OrderResponse(
                    o.id, m.name, o.itemName, o.price
                )
                from PurchaseOrder o
                join o.member m
                """,
            countQuery = """
                select count(o)
                from PurchaseOrder o
                """
    )
    Page<OrderResponse> findPageAsDto(Pageable pageable);
}
