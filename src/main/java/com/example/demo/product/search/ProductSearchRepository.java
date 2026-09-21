package com.example.demo.product.search;

import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

/** 商品索引的增删。按名称和价格搜索在 ProductSearchService 里用 Criteria 拼。 */
public interface ProductSearchRepository extends ElasticsearchRepository<ProductDocument, String> {
}
