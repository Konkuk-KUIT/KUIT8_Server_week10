package com.kuit.mission.service;

import com.kuit.mission.dto.OrderResponse;
import com.kuit.mission.repository.OrderRepository;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

//step2
import com.kuit.mission.domain.PurchaseOrder;
import org.springframework.data.domain.Sort;
//step3
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@Service
@Transactional(readOnly = true)
public class OrderQueryService {
    private final OrderRepository orders;
    public OrderQueryService(OrderRepository orders) { this.orders = orders; }

    public List<OrderResponse> findBasic() {
        return orders.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream()
                .map(this::toResponse)
                .toList();
    }
    // TODO: findAllWithMember()의 결과를 OrderResponse 목록으로 변환하세요. (미션2)
    public List<OrderResponse> findWithFetchJoin() {
        return orders.findAllWithMember()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private OrderResponse toResponse(PurchaseOrder order) {
        return new OrderResponse(
                order.getId(),
                order.getMember().getName(),
                order.getItemName(),
                order.getPrice()
        );
    }



    // TODO: ID 오름차순, 페이지 크기 20으로 엔티티를 조회하고 DTO로 변환하세요. (미션3)
    public Page<OrderResponse> findPage(int page) {
        Pageable pageable = PageRequest.of(
                page,
                20,
                Sort.by(Sort.Direction.ASC, "id")
        );

        return orders.findPageWithMember(pageable)
                .map(this::toResponse);
    }

    // TODO: 미션 3과 같은 페이지 조건으로 DTO Projection을 호출하세요. (미션4)
    public Page<OrderResponse> findPageAsDto(int page) {
        Pageable pageable = PageRequest.of(
                page,
                20,
                Sort.by(Sort.Direction.ASC, "id")
        );

        return orders.findPageAsDto(pageable);
    }
}
