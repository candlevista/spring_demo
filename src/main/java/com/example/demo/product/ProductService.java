package com.example.demo.product;

import com.example.demo.common.BusinessException;
import com.example.demo.product.dto.CreateProductRequest;
import com.example.demo.product.dto.ProductResponse;
import com.example.demo.product.search.ProductSearchService;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** 商品的添加、详情、删除和搜索。搜索走 Elasticsearch，详情和删除以 MySQL 为准。 */
@Service
public class ProductService {

    private final ProductMapper productMapper;
    private final ObjectProvider<ProductSearchService> productSearchService;

    public ProductService(ProductMapper productMapper, ObjectProvider<ProductSearchService> productSearchService) {
        this.productMapper = productMapper;
        this.productSearchService = productSearchService;
    }

    public ProductResponse create(CreateProductRequest request) {
        Product product = new Product(request.name(), request.description(), request.price());
        productMapper.insert(product);
        productSearchService.ifAvailable(search -> search.index(product));
        return ProductResponse.from(product);
    }

    public ProductResponse get(Long id) {
        Product product = require(id);
        return ProductResponse.from(product);
    }

    public void delete(Long id) {
        require(id);
        productMapper.deleteById(id);
        productSearchService.ifAvailable(search -> search.delete(id));
    }

    private Product require(Long id) {
        Product product = productMapper.selectById(id);
        if (product == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "商品不存在");
        }
        return product;
    }

    public List<ProductResponse> search(String keyword, BigDecimal minPrice, BigDecimal maxPrice) {
        if ((minPrice != null && minPrice.signum() < 0) || (maxPrice != null && maxPrice.signum() < 0)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "价格不能为负数");
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "最低价不能高于最高价");
        }
        ProductSearchService search = productSearchService.getIfAvailable();
        if (search == null) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "Elasticsearch 未启用");
        }
        return search.search(keyword, minPrice, maxPrice);
    }
}
