package com.mg.OrdersService.core.events;

import com.mg.OrdersService.core.model.OrderStatus;

import lombok.Value;

@Value
public class OrderRejectedEvent {
	private final String orderId;
	private final String reason;
	private final OrderStatus orderstatus = OrderStatus.REJECTED;
}
