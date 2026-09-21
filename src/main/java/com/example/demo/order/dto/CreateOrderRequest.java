package com.example.demo.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/** 新建订单。用户取当前登录人，不从请求体传。 */
public record CreateOrderRequest(
        @NotEmpty(message = "订单至少包含一件商品")
        List<@Valid OrderItemRequest> items) {
}
