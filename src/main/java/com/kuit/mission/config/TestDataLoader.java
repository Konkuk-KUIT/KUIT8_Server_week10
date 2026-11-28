package com.kuit.mission.config;

import com.kuit.mission.domain.Member;
import com.kuit.mission.domain.PurchaseOrder;
import jakarta.persistence.EntityManager;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class TestDataLoader implements ApplicationRunner {
    private final EntityManager em;
    public TestDataLoader(EntityManager em) { this.em = em; }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        for (int i = 1; i <= 1000; i++) {
            Member member = new Member("회원 " + i);
            em.persist(member);
            for (int j = 1; j <= 10; j++) {
                em.persist(new PurchaseOrder(member, "상품 " + j, j * 1000));
            }
            // 대량 데이터 생성 중 영속성 컨텍스트에 엔티티가 계속 쌓이지 않도록 비웁니다.
            if (i % 100 == 0) { em.flush(); em.clear(); }
        }
    }
}
