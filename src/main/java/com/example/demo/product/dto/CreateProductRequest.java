package com.example.demo.product.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** 添加商品的请求体。 */
public record CreateProductRequest(
        @NotBlank(message = "商品名不能为空")
        @Size(max = 100, message = "商品名最长 100 个字符")
        String name,

        @Size(max = 500, message = "商品描述最长 500 个字符")
        String description,

        @NotNull(message = "价格不能为空")
        @DecimalMin(value = "0.01", message = "价格至少为 0.01")
        @Digits(integer = 8, fraction = 2, message = "价格最多两位小数")
        BigDecimal price) {
}
