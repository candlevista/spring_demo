package com.example.demo.product.dto;

import com.example.demo.product.Product;
import java.math.BigDecimal;

/** 商品详情和搜索结果共用的返回体。 */
public record ProductResponse(Long id, String name, String description, BigDecimal price) {

    public static ProductResponse from(Product product) {
        return new ProductResponse(product.getId(), product.getName(), product.getDescription(), product.getPrice());
    }
}
