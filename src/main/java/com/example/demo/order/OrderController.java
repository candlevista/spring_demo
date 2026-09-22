package com.example.demo.order;

import com.example.demo.common.ApiResponse;
import com.example.demo.order.dto.CreateOrderRequest;
import com.example.demo.order.dto.OrderResponse;
import com.example.demo.order.dto.UpdateOrderRequest;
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
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    public ApiResponse<OrderResponse> create(@Valid @RequestBody CreateOrderRequest request,
            Authentication authentication) {
        return ApiResponse.ok("下单成功", orderService.create(request, authentication.getName()));
    }

    @GetMapping("/search")
    public ApiResponse<List<OrderResponse>> search(@RequestParam String q, Authentication authentication) {
        return ApiResponse.ok(orderService.search(q, authentication.getName(), isAdmin(authentication)));
    }

    @GetMapping("/{id}")
    public ApiResponse<OrderResponse> get(@PathVariable Long id, Authentication authentication) {
        return ApiResponse.ok(orderService.get(id, authentication.getName(), isAdmin(authentication)));
    }

    @PutMapping("/{id}")
    public ApiResponse<OrderResponse> update(@PathVariable Long id, @Valid @RequestBody UpdateOrderRequest request,
            Authentication authentication) {
        return ApiResponse.ok("修改成功",
                orderService.update(id, request, authentication.getName(), isAdmin(authentication)));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id, Authentication authentication) {
        orderService.delete(id, authentication.getName(), isAdmin(authentication));
        return ApiResponse.ok("删除成功", null);
    }

    private static boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_ADMIN"::equals);
    }
}
