package com.example.demo.order.search;

import com.example.demo.order.OrderItem;
import java.util.List;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.stereotype.Service;

/** 订单写入 Elasticsearch。ES 不可用时这个 Bean 不会创建。 */
@Service
@ConditionalOnBean(OrderSearchRepository.class)
public class OrderSearchService {

    private static final Logger log = LoggerFactory.getLogger(OrderSearchService.class);

    private final OrderSearchRepository orderSearchRepository;

    public OrderSearchService(OrderSearchRepository orderSearchRepository) {
        this.orderSearchRepository = orderSearchRepository;
    }

    public void index(Long orderId, Long userId, String username, String status, List<OrderItem> items) {
        try {
            String names = items.stream().map(OrderItem::getProductName).collect(Collectors.joining(" "));
            orderSearchRepository.save(new OrderDocument(
                    String.valueOf(orderId), userId, username, status, names));
        } catch (RuntimeException ex) {
            log.warn("写入订单到 Elasticsearch 失败: {}", ex.getMessage());
        }
    }

    public List<Long> search(String keyword, Long userId, boolean admin) {
        if (keyword == null || keyword.isBlank()) {
            return List.of();
        }
        try {
            List<OrderDocument> docs = admin
                    ? orderSearchRepository.findByProductNamesContaining(keyword)
                    : orderSearchRepository.findByUserIdAndProductNamesContaining(userId, keyword);
            return docs.stream().map(doc -> Long.valueOf(doc.getId())).toList();
        } catch (RuntimeException ex) {
            log.warn("搜索订单失败: {}", ex.getMessage());
            return List.of();
        }
    }

    public void delete(Long orderId) {
        try {
            orderSearchRepository.deleteById(String.valueOf(orderId));
        } catch (RuntimeException ex) {
            log.warn("从 Elasticsearch 删除订单失败: {}", ex.getMessage());
        }
    }
}
