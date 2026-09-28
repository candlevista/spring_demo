package com.example.demo.order;

import com.example.demo.common.ApiResponse;
import com.example.demo.order.dto.CreateOrderRequest;
import com.example.demo.order.dto.OrderResponse;
import com.example.demo.order.dto.UpdateOrderRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 订单接口。用户取当前登录人；管理员可以改、删别人的订单。 */
@Tag(name = "订单", description = "下单、详情、改删与 ES 搜索；详情走 Redis 编程缓存")
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @Operation(summary = "下单", description = "订单归属当前登录用户")
    @PostMapping
    public ApiResponse<OrderResponse> create(@Valid @RequestBody CreateOrderRequest request,
            Authentication authentication) {
        return ApiResponse.ok("下单成功", orderService.create(request, authentication.getName()));
    }

    @Operation(summary = "搜索订单", description = "走 Elasticsearch；普通用户只搜自己的，管理员可搜全部")
    @GetMapping("/search")
    public ApiResponse<List<OrderResponse>> search(
            @Parameter(description = "关键词（订单内商品名等）", required = true, example = "红茶")
            @RequestParam String q,
            Authentication authentication) {
        return ApiResponse.ok(orderService.search(q, authentication.getName(), isAdmin(authentication)));
    }

    @Operation(summary = "订单详情", description = "本人或管理员可查看；优先读 Redis")
    @GetMapping("/{id}")
    public ApiResponse<OrderResponse> get(
            @Parameter(description = "订单 ID", example = "1") @PathVariable Long id,
            Authentication authentication) {
        return ApiResponse.ok(orderService.get(id, authentication.getName(), isAdmin(authentication)));
    }

    @Operation(summary = "修改订单", description = "可改状态和/或明细；本人或管理员")
    @PutMapping("/{id}")
    public ApiResponse<OrderResponse> update(
            @Parameter(description = "订单 ID", example = "1") @PathVariable Long id,
            @Valid @RequestBody UpdateOrderRequest request,
            Authentication authentication) {
        return ApiResponse.ok("修改成功",
                orderService.update(id, request, authentication.getName(), isAdmin(authentication)));
    }

    @Operation(summary = "删除订单", description = "本人或管理员；同时清 Redis 与 ES")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(
            @Parameter(description = "订单 ID", example = "1") @PathVariable Long id,
            Authentication authentication) {
        orderService.delete(id, authentication.getName(), isAdmin(authentication));
        return ApiResponse.ok("删除成功", null);
    }

    private static boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_ADMIN"::equals);
    }
}
