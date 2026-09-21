package com.example.demo.order;

import java.util.Set;

/** 订单状态。修改接口只接受这三种。 */
public final class OrderStatus {

    public static final String CREATED = "CREATED";
    public static final String PAID = "PAID";
    public static final String CANCELLED = "CANCELLED";

    private static final Set<String> ALL = Set.of(CREATED, PAID, CANCELLED);

    private OrderStatus() {
    }

    public static boolean isValid(String status) {
        return status != null && ALL.contains(status);
    }
}
