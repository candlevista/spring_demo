package com.example.demo.order;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.demo.common.BusinessException;
import com.example.demo.order.dto.CreateOrderRequest;
import com.example.demo.order.dto.OrderItemRequest;
import com.example.demo.order.dto.OrderItemResponse;
import com.example.demo.order.dto.OrderResponse;
import com.example.demo.order.dto.UpdateOrderRequest;
import com.example.demo.order.search.OrderSearchService;
import com.example.demo.product.Product;
import com.example.demo.product.ProductMapper;
import com.example.demo.user.User;
import com.example.demo.user.UserMapper;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 订单以 MySQL 为准。详情可走 Redis 编程缓存；搜索走 Elasticsearch。 */
@Service
public class OrderService {

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final ProductMapper productMapper;
    private final UserMapper userMapper;
    private final ObjectProvider<OrderSearchService> orderSearchService;
    private final ObjectProvider<OrderCacheService> orderCacheService;

    public OrderService(OrderMapper orderMapper, OrderItemMapper orderItemMapper, ProductMapper productMapper,
            UserMapper userMapper, ObjectProvider<OrderSearchService> orderSearchService,
            ObjectProvider<OrderCacheService> orderCacheService) {
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
        this.productMapper = productMapper;
        this.userMapper = userMapper;
        this.orderSearchService = orderSearchService;
        this.orderCacheService = orderCacheService;
    }

    @Transactional
    public OrderResponse create(CreateOrderRequest request, String username) {
        User user = requireUser(username);
        List<OrderItem> items = toItems(null, request.items());
        Order order = new Order();
        order.setUserId(user.getId());
        order.setStatus(OrderStatus.CREATED);
        order.setTotal(totalOf(items));
        orderMapper.insert(order);
        items.forEach(item -> {
            item.setOrderId(order.getId());
            orderItemMapper.insert(item);
        });
        index(order, user.getUsername(), items);
        return toResponse(order, user.getUsername(), items);
    }

    /**
     * 先读 Redis，未命中再查库并回填；无论是否命中都做本人/管理员校验。
     */
    public OrderResponse get(Long id, String username, boolean admin) {
        OrderCacheService cache = orderCacheService.getIfAvailable();
        OrderResponse response = cache == null ? null : cache.get(id).orElse(null);
        if (response == null) {
            Order order = requireOrder(id);
            User owner = userMapper.selectById(order.getUserId());
            if (owner == null) {
                throw new BusinessException(HttpStatus.NOT_FOUND, "用户不存在");
            }
            List<OrderItem> items = itemsOf(id);
            response = toResponse(order, owner.getUsername(), items);
            if (cache != null) {
                cache.put(response);
            }
        }
        if (!admin && !response.username().equals(username)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "不能查看别人的订单");
        }
        return response;
    }

    @Transactional
    public OrderResponse update(Long id, UpdateOrderRequest request, String username, boolean admin) {
        if ((request.status() == null || request.status().isBlank())
                && (request.items() == null || request.items().isEmpty())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "没有要修改的内容");
        }
        if (request.status() != null && !request.status().isBlank() && !OrderStatus.isValid(request.status())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "订单状态不合法");
        }
        Order order = requireOrder(id);
        User owner = requireOwner(order, username, admin);
        List<OrderItem> items = itemsOf(id);
        if (request.status() != null && !request.status().isBlank()) {
            order.setStatus(request.status());
        }
        if (request.items() != null && !request.items().isEmpty()) {
            orderItemMapper.delete(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, id));
            items = toItems(id, request.items());
            items.forEach(orderItemMapper::insert);
            order.setTotal(totalOf(items));
        }
        orderMapper.updateById(order);
        index(order, owner.getUsername(), items);
        OrderResponse response = toResponse(order, owner.getUsername(), items);
        orderCacheService.ifAvailable(c -> c.evict(id));
        return response;
    }

    @Transactional
    public void delete(Long id, String username, boolean admin) {
        Order order = requireOrder(id);
        requireOwner(order, username, admin);
        orderItemMapper.delete(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, id));
        orderMapper.deleteById(id);
        orderSearchService.ifAvailable(search -> search.delete(id));
        orderCacheService.ifAvailable(cache -> cache.evict(id));
    }

    public List<OrderResponse> search(String keyword, String username, boolean admin) {
        OrderSearchService search = orderSearchService.getIfAvailable();
        if (search == null) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "Elasticsearch 未启用");
        }
        User user = requireUser(username);
        List<OrderResponse> result = new ArrayList<>();
        for (Long id : search.search(keyword, user.getId(), admin)) {
            Order order = orderMapper.selectById(id);
            if (order == null) {
                continue;
            }
            User owner = userMapper.selectById(order.getUserId());
            result.add(toResponse(order, owner == null ? "" : owner.getUsername(), itemsOf(id)));
        }
        return result;
    }

    private List<OrderItem> toItems(Long orderId, List<OrderItemRequest> requests) {
        List<OrderItem> items = new ArrayList<>();
        for (OrderItemRequest request : requests) {
            Product product = productMapper.selectById(request.productId());
            if (product == null) {
                throw new BusinessException(HttpStatus.NOT_FOUND, "商品不存在");
            }
            OrderItem item = new OrderItem();
            item.setOrderId(orderId);
            item.setProductId(product.getId());
            item.setProductName(product.getName());
            item.setQuantity(request.quantity());
            item.setPrice(product.getPrice());
            items.add(item);
        }
        return items;
    }

    private void index(Order order, String username, List<OrderItem> items) {
        orderSearchService.ifAvailable(search -> search.index(
                order.getId(), order.getUserId(), username, order.getStatus(), items));
    }

    private Order requireOrder(Long id) {
        Order order = orderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "订单不存在");
        }
        return order;
    }

    /** 管理员可以改别人的订单；普通用户只能动自己的。返回订单所属用户，方便写搜索文档。 */
    private User requireOwner(Order order, String username, boolean admin) {
        User owner = userMapper.selectById(order.getUserId());
        if (owner == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "用户不存在");
        }
        if (!admin && !owner.getUsername().equals(username)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "不能操作别人的订单");
        }
        return owner;
    }

    private User requireUser(String username) {
        return userMapper.findByUsername(username)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "用户不存在"));
    }

    private List<OrderItem> itemsOf(Long orderId) {
        return orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, orderId));
    }

    private static BigDecimal totalOf(List<OrderItem> items) {
        return items.stream()
                .map(item -> item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static OrderResponse toResponse(Order order, String username, List<OrderItem> items) {
        List<OrderItemResponse> lines = items.stream()
                .map(item -> new OrderItemResponse(
                        item.getProductId(), item.getProductName(), item.getQuantity(), item.getPrice()))
                .toList();
        return new OrderResponse(order.getId(), order.getUserId(), username, order.getStatus(), order.getTotal(), lines);
    }
}
