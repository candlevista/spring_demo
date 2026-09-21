package com.example.demo.product.search;

import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

/** 商品索引的增删。搜索在 ProductSearchService 里用 QueryBuilders 拼。 */
public interface ProductSearchRepository extends ElasticsearchRepository<ProductDocument, String> {
}
