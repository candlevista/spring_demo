package com.example.demo.order.dto;

import jakarta.validation.Valid;
import java.util.List;

/** 修改订单。状态和明细至少要有一个。 */
public record UpdateOrderRequest(
        String status,
        List<@Valid OrderItemRequest> items) {
}
