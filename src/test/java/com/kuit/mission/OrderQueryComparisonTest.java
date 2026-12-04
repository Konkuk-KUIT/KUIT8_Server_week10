package com.kuit.mission;

import com.kuit.mission.dto.OrderResponse;
import com.kuit.mission.service.OrderQueryService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class OrderQueryComparisonTest {
    private static final int WARMUPS = 3;
    private static final int RUNS = 10;

    @Autowired private OrderQueryService service;
    @Autowired private EntityManager em;
    @Autowired private EntityManagerFactory entityManagerFactory;

    @Test
    void 네_가지_주문_조회_방식을_비교한다() {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();

        Measurement<List<OrderResponse>> basic = measure(statistics, service::findBasic);
        Measurement<List<OrderResponse>> joined = measure(statistics, service::findWithFetchJoin);
        Measurement<Page<OrderResponse>> page = measure(statistics, () -> service.findPage(0));
        Measurement<Page<OrderResponse>> projection = measure(statistics, () -> service.findPageAsDto(0));

        System.out.println("\n========== 주문 조회 비교 (준비 3회, 측정 10회 중앙값) ==========");
        print("기본 조회", basic.result().size(), basic);
        print("Fetch Join", joined.result().size(), joined);
        print("페이지 엔티티 → DTO", page.result().getNumberOfElements(), page);
        print("페이지 DTO Projection", projection.result().getNumberOfElements(), projection);
        System.out.println("===============================================================\n");

        assertThat(basic.result()).hasSize(10_000).containsExactlyElementsOf(joined.result());
        assertThat(basic.result()).extracting(OrderResponse::orderId).isSorted();
        assertThat(page.result().getContent()).hasSize(20)
                .containsExactlyElementsOf(projection.result().getContent())
                .containsExactlyElementsOf(basic.result().subList(0, 20));
        assertThat(page.result().getTotalElements()).isEqualTo(10_000)
                .isEqualTo(projection.result().getTotalElements());
        assertThat(page.result().getSize()).isEqualTo(20);
        assertThat(projection.result().getSize()).isEqualTo(20);

        reset(statistics);
        Page<OrderResponse> next = service.findPage(1);
        assertThat(next.getContent()).hasSize(20)
                .containsExactlyElementsOf(basic.result().subList(20, 40));
        assertThat(next.getContent()).extracting(OrderResponse::orderId)
                .doesNotContainAnyElementsOf(page.result().getContent().stream().map(OrderResponse::orderId).toList());
    }

    @Test
    void fetchJoinMatchesBasicQuery() {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();

        Measurement<List<OrderResponse>> basic = measure(statistics, service::findBasic);
        Measurement<List<OrderResponse>> joined = measure(statistics, service::findWithFetchJoin);

        assertThat(basic.result()).hasSize(10_000).containsExactlyElementsOf(joined.result());
        assertThat(basic.result()).extracting(OrderResponse::orderId).isSorted();
        assertThat(basic.statements()).isEqualTo(1_001);
        assertThat(joined.statements()).isEqualTo(1);

        print("기본 조회", basic.result().size(), basic);
        print("Fetch Join", joined.result().size(), joined);
    }

    @Test
    void pagesContainDistinctOrdersInIdOrder() {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        reset(statistics);
        List<OrderResponse> all = service.findWithFetchJoin();

        reset(statistics);
        Page<OrderResponse> first = service.findPage(0);
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(2);

        reset(statistics);
        Page<OrderResponse> next = service.findPage(1);
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(2);

        assertThat(first.getSize()).isEqualTo(20);
        assertThat(next.getSize()).isEqualTo(20);
        assertThat(first.getTotalElements()).isEqualTo(10_000);
        assertThat(next.getTotalElements()).isEqualTo(10_000);
        assertThat(first.getContent()).containsExactlyElementsOf(all.subList(0, 20));
        assertThat(next.getContent()).containsExactlyElementsOf(all.subList(20, 40));
        assertThat(next.getContent()).extracting(OrderResponse::orderId)
                .doesNotContainAnyElementsOf(first.getContent().stream().map(OrderResponse::orderId).toList());
    }

    private <T> Measurement<T> measure(Statistics statistics, Supplier<T> query) {
        reset(statistics);
        T result = query.get();
        long statements = statistics.getPrepareStatementCount();

        for (int i = 0; i < WARMUPS; i++) {
            reset(statistics);
            query.get();
        }
        long[] times = new long[RUNS];
        for (int i = 0; i < RUNS; i++) {
            reset(statistics);
            long start = System.nanoTime();
            query.get();
            times[i] = System.nanoTime() - start;
        }
        Arrays.sort(times);
        double medianMs = (times[RUNS / 2 - 1] + times[RUNS / 2]) / 2.0 / 1_000_000;
        return new Measurement<>(result, statements, medianMs);
    }

    private void reset(Statistics statistics) {
        em.flush();
        em.clear();
        statistics.clear();
    }

    private void print(String name, int size, Measurement<?> result) {
        System.out.printf("%s: 반환 %d건 | SQL 문 %d개 | 중앙값 %.3f ms%n",
                name, size, result.statements(), result.medianMs());
    }

    private record Measurement<T>(T result, long statements, double medianMs) {}
}
