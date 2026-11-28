package com.kuit.mission.web;

import com.kuit.mission.dto.OrderResponse;
import com.kuit.mission.service.OrderQueryService;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.List;

@RestController
@RequestMapping("/orders")
public class OrderController {
    private final OrderQueryService service;
    public OrderController(OrderQueryService service) { this.service = service; }
    // 기본 Lazy join 조회 호출 컨트롤러
    @GetMapping
    public List<OrderResponse> findBasic() { return service.findBasic(); }
    // TODO: 서비스의 Fetch Join 조회를 호출하세요.
    @GetMapping("/fetch-join")
    public List<OrderResponse> findWithFetchJoin() {
        throw new UnsupportedOperationException("미션 2: API를 구현하세요.");
    }

    // TODO: 페이지 번호를 서비스에 전달하세요. 페이지 번호는 0부터 시작합니다.
    @GetMapping("/page")
    public Page<OrderResponse> findPage(@RequestParam(defaultValue = "0") int page) {
        throw new UnsupportedOperationException("미션 3: API를 구현하세요.");
    }

    // TODO: 같은 페이지 번호를 DTO Projection 서비스에 전달하세요.
    @GetMapping("/projection")
    public Page<OrderResponse> findPageAsDto(@RequestParam(defaultValue = "0") int page) {
        throw new UnsupportedOperationException("미션 4: API를 구현하세요.");
    }
}
