package com.kuit.mission.service;

import com.kuit.mission.domain.PurchaseOrder;
import com.kuit.mission.dto.OrderResponse;
import com.kuit.mission.repository.OrderRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class OrderQueryService {
    private final OrderRepository orders;
    public OrderQueryService(OrderRepository orders) { this.orders = orders; }

    public List<OrderResponse> findBasic() {
        // LAZY 회원 이름을 읽는 동안 추가 쿼리가 발생합니다. 같은 회원은 영속성 컨텍스트에서 재사용됩니다.
        return orders.findAll().stream()
                .map(order -> new OrderResponse(order.getId(), order.getMember().getName(),
                        order.getItemName(), order.getPrice()))
                .toList();
    }

    public List<OrderResponse> findWithFetchJoin() {
        return orders.findAllWithMember().stream()
                .map(order -> new OrderResponse(order.getId(), order.getMember().getName(),
                        order.getItemName(), order.getPrice()))
                .toList();
    }


    public Page<OrderResponse> findPage(int page) {
        PageRequest pageRequest = PageRequest.of(page, 20, Sort.by("id").ascending());
        Page<PurchaseOrder> ordersPage = orders.findPageWithMember(pageRequest);

        return ordersPage.map(order -> new OrderResponse(
                order.getId(),
                order.getMember().getName(),
                order.getItemName(),
                order.getPrice()
        ));
    }

    public Page<OrderResponse> findPageAsDto(int page) {
        PageRequest pageRequest = PageRequest.of(page, 20, Sort.by("id").ascending());
        return orders.findPageAsDto(pageRequest);
    }
}
