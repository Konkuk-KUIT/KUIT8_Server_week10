package com.kuit.mission.service;

import com.kuit.mission.domain.PurchaseOrder;
import com.kuit.mission.dto.OrderResponse;
import com.kuit.mission.repository.OrderRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class OrderQueryService {
    private final OrderRepository orders;
    public OrderQueryService(OrderRepository orders) { this.orders = orders; }

    public List<OrderResponse> findBasic() {
        // LAZY 회원 이름을 읽는 동안 추가 쿼리가 발생합니다. 같은 회원은 영속성 컨텍스트에서 재사용됩니다.
        return orders.findAll().stream().sorted(Comparator.comparing(PurchaseOrder::getId))
                .map(order -> new OrderResponse(order.getId(), order.getMember().getName(),
                        order.getItemName(), order.getPrice()))
                .toList();
    }
    // TODO: findAllWithMember()의 결과를 OrderResponse 목록으로 변환하세요.
    public List<OrderResponse> findWithFetchJoin() {
        return orders.findAllWithMember().stream().sorted(Comparator.comparing(PurchaseOrder::getId))
                .map(order -> new OrderResponse(order.getId(), order.getMember().getName(),
                        order.getItemName(), order.getPrice()))
                .toList();
    }

    // TODO: ID 오름차순, 페이지 크기 20으로 엔티티를 조회하고 DTO로 변환하세요.
    public Page<OrderResponse> findPage(int page) {
        Pageable pageable = PageRequest.of(page, 20, Sort.by("id").ascending());

        return orders.findPageWithMember(pageable)
                .map(order -> new OrderResponse(
                        order.getId(),
                        order.getMember().getName(),
                        order.getItemName(),
                        order.getPrice()
                ));
    }

    // TODO: 미션 3과 같은 페이지 조건으로 DTO Projection을 호출하세요.
    public Page<OrderResponse> findPageAsDto(int page) {
        Pageable pageable = PageRequest.of(page, 20, Sort.by("id").ascending());
       return orders.findPageAsDto(pageable);
    }
}
