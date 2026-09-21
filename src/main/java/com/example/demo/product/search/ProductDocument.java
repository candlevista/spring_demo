package com.example.demo.product.search;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

/**
 * Elasticsearch 里的商品文档。详情仍以 MySQL 为准，这里只给按名称搜索用。
 * {@code createIndex = false}：没开 ES 时启动不建索引。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(indexName = "demo_products", createIndex = false)
public class ProductDocument {

    @Id
    private String id;

    @Field(type = FieldType.Text)
    private String name;

    @Field(type = FieldType.Text)
    private String description;

    @Field(type = FieldType.Double)
    private BigDecimal price;
}
