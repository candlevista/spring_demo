package com.example.demo.order.search;

import java.util.List;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

public interface OrderSearchRepository extends ElasticsearchRepository<OrderDocument, String> {

    List<OrderDocument> findByProductNamesContaining(String productNames);

    List<OrderDocument> findByUserIdAndProductNamesContaining(Long userId, String productNames);
}
