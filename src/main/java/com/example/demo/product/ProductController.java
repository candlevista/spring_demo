package com.example.demo.product;

import com.example.demo.common.ApiResponse;
import com.example.demo.product.dto.CreateProductRequest;
import com.example.demo.product.dto.ProductResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 商品接口。添加、搜索、详情、删除都要登录。 */
@Tag(name = "商品", description = "商品 CRUD 与 ES 搜索；详情走 Redis 注解缓存")
@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @Operation(summary = "添加商品")
    @PostMapping
    public ApiResponse<ProductResponse> create(@Valid @RequestBody CreateProductRequest request) {
        return ApiResponse.ok("添加成功", productService.create(request));
    }

    /** 字面路径 /search 要写在 /{id} 前面，避免被当成商品 id。minPrice、maxPrice 可选。 */
    @Operation(summary = "搜索商品", description = "走 Elasticsearch；未启用 ES 时返回 503")
    @GetMapping("/search")
    public ApiResponse<List<ProductResponse>> search(
            @Parameter(description = "关键词", required = true, example = "茶") @RequestParam String q,
            @Parameter(description = "最低价（可选）") @RequestParam(required = false) BigDecimal minPrice,
            @Parameter(description = "最高价（可选）") @RequestParam(required = false) BigDecimal maxPrice) {
        return ApiResponse.ok(productService.search(q, minPrice, maxPrice));
    }

    @Operation(summary = "商品详情", description = "优先 Redis @Cacheable，未命中查 MySQL")
    @GetMapping("/{id}")
    public ApiResponse<ProductResponse> get(
            @Parameter(description = "商品 ID", example = "1") @PathVariable Long id) {
        return ApiResponse.ok(productService.get(id));
    }

    @Operation(summary = "删除商品", description = "同时清 Redis 缓存与 ES 文档")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(
            @Parameter(description = "商品 ID", example = "1") @PathVariable Long id) {
        productService.delete(id);
        return ApiResponse.ok("删除成功", null);
    }
}
