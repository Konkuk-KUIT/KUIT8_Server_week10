package com.kuit.mission.service;

import com.kuit.mission.dto.OrderResponse;
import com.kuit.mission.domain.PurchaseOrder;
import com.kuit.mission.repository.OrderRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class OrderQueryService {
    private final OrderRepository orders;

    public OrderQueryService(OrderRepository orders) {
        this.orders = orders;
    }

    public List<OrderResponse> findBasic() {
        return orders.findAll(Sort.by("id")).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<OrderResponse> findWithFetchJoin() {
        return orders.findAllWithMember().stream()
                .map(this::toResponse)
                .toList();
    }

    public Page<OrderResponse> findPage(int page) {
        return orders.findPageWithMember(pageable(page)).map(this::toResponse);
    }

    public Page<OrderResponse> findPageAsDto(int page) {
        return orders.findPageAsDto(pageable(page));
    }

    private Pageable pageable(int page) {
        return PageRequest.of(page, 20, Sort.by("id"));
    }

    private OrderResponse toResponse(PurchaseOrder order) {
        return new OrderResponse(order.getId(), order.getMember().getName(),
                order.getItemName(), order.getPrice());
    }
}
