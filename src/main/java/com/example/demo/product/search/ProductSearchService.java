package com.example.demo.product.search;

import com.example.demo.product.Product;
import com.example.demo.product.dto.ProductResponse;
import java.math.BigDecimal;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.query.Criteria;
import org.springframework.data.elasticsearch.core.query.CriteriaQuery;
import org.springframework.stereotype.Service;

/** 商品写入 Elasticsearch。ES 不可用时这个 Bean 不会创建。 */
@Service
@ConditionalOnBean(ProductSearchRepository.class)
public class ProductSearchService {

    private static final Logger log = LoggerFactory.getLogger(ProductSearchService.class);

    private final ProductSearchRepository productSearchRepository;
    private final ElasticsearchOperations elasticsearchOperations;

    public ProductSearchService(ProductSearchRepository productSearchRepository,
            ElasticsearchOperations elasticsearchOperations) {
        this.productSearchRepository = productSearchRepository;
        this.elasticsearchOperations = elasticsearchOperations;
    }

    public void index(Product product) {
        try {
            productSearchRepository.save(new ProductDocument(
                    String.valueOf(product.getId()),
                    product.getName(),
                    product.getDescription(),
                    product.getPrice()));
        } catch (RuntimeException ex) {
            log.warn("写入商品到 Elasticsearch 失败: {}", ex.getMessage());
        }
    }

    public void delete(Long id) {
        try {
            productSearchRepository.deleteById(String.valueOf(id));
        } catch (RuntimeException ex) {
            log.warn("从 Elasticsearch 删除商品失败: {}", ex.getMessage());
        }
    }

    public List<ProductResponse> search(String keyword, BigDecimal minPrice, BigDecimal maxPrice) {
        if (keyword == null || keyword.isBlank()) {
            return List.of();
        }
        try {
            Criteria criteria = new Criteria("name").contains(keyword);
            if (minPrice != null || maxPrice != null) {
                Criteria price = new Criteria("price");
                if (minPrice != null) {
                    price = price.greaterThanEqual(minPrice);
                }
                if (maxPrice != null) {
                    price = price.lessThanEqual(maxPrice);
                }
                criteria = criteria.and(price);
            }
            return elasticsearchOperations.search(new CriteriaQuery(criteria), ProductDocument.class)
                    .stream()
                    .map(SearchHit::getContent)
                    .map(doc -> new ProductResponse(
                            Long.valueOf(doc.getId()),
                            doc.getName(),
                            doc.getDescription(),
                            doc.getPrice()))
                    .toList();
        } catch (RuntimeException ex) {
            log.warn("搜索商品失败: {}", ex.getMessage());
            return List.of();
        }
    }
}
