package com.example.demo.order.search;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

/** 订单搜索文档。按商品名检索，并用 userId 限制普通用户只能搜自己的订单。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(indexName = "demo_orders", createIndex = false)
public class OrderDocument {

    @Id
    private String id;

    @Field(type = FieldType.Long)
    private Long userId;

    @Field(type = FieldType.Keyword)
    private String username;

    @Field(type = FieldType.Keyword)
    private String status;

    /** 本单商品名拼在一起，供模糊搜索。 */
    @Field(type = FieldType.Text)
    private String productNames;
}
