package com.example.demo.order.dto;

import java.math.BigDecimal;
import java.util.List;

public record OrderResponse(
        Long id,
        Long userId,
        String username,
        String status,
        BigDecimal total,
        List<OrderItemResponse> items) {
}
