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
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class OrderQueryMeasurementTest {
    @Autowired private OrderQueryService service;
    @Autowired private EntityManager em;
    @Autowired private EntityManagerFactory entityManagerFactory;

    @Test
    void 기본_조회에서_회원_조회_쿼리를_측정한다() {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();

        // 데이터 생성이나 이전 조회의 영향을 제외하고, DTO 변환까지 측정합니다.
        em.flush();
        em.clear();
        statistics.clear();
        List<OrderResponse> result = service.findBasic();
        long statementCount = statistics.getPrepareStatementCount();

        System.out.printf("기본 조회: 반환 건수=%d, 준비된 SQL 문 수=%d%n", result.size(), statementCount);
        assertThat(result).hasSize(10_000);
        // 주문 10개가 같은 회원을 공유하므로 회원 1,000명에 대한 조회가 각각 한 번 발생합니다.
        assertThat(statementCount).isEqualTo(1_001);
    }

    // 네 가지 방식의 비교는 OrderQueryComparisonTest에서 실행합니다.
    @Test
    void Fetch_Join에서_회원_조회_쿼리를_측정한다() {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();

        // 데이터 생성이나 이전 조회의 영향을 제외하고, DTO 변환까지 측정합니다.
        em.flush();
        em.clear();
        statistics.clear();
        List<OrderResponse> result = service.findWithFetchJoin();
        long statementCount = statistics.getPrepareStatementCount();

        System.out.printf("기본 조회: 반환 건수=%d, 준비된 SQL 문 수=%d%n", result.size(), statementCount);
        assertThat(result).hasSize(10_000);
        // Fetch_Join을 수행하면 하나만 나와야 함
        assertThat(statementCount).isEqualTo(1);
    }
}
