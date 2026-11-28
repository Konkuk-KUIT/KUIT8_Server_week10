package com.kuit.mission.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "purchase_orders")
public class PurchaseOrder {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 주문을 조회할 때 회원을 바로 가져오지 않아, 회원 이름에 접근하는 시점에 추가 SQL이 발생할 수 있습니다.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @Column(nullable = false)
    private String itemName;

    @Column(nullable = false)
    private int price;

    protected PurchaseOrder() {}
    public PurchaseOrder(Member member, String itemName, int price) {
        this.member = member;
        this.itemName = itemName;
        this.price = price;
    }
    public Long getId() { return id; }
    public Member getMember() { return member; }
    public String getItemName() { return itemName; }
    public int getPrice() { return price; }
}
