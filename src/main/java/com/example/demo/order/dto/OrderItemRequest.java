package com.example.demo.order.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** 下单或改单时的一行商品。 */
public record OrderItemRequest(
        @NotNull(message = "商品不能为空")
        Long productId,

        @NotNull(message = "数量不能为空")
        @Min(value = 1, message = "数量至少为 1")
        Integer quantity) {
}
