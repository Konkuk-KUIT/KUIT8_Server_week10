package com.kuit.mission.dto;

public record OrderResponse(Long orderId, String memberName, String itemName, int price) {}
