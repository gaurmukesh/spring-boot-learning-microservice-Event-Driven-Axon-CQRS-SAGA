package com.mg.OrdersService.saga;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.axonframework.commandhandling.CommandCallback;
import org.axonframework.commandhandling.CommandMessage;
import org.axonframework.commandhandling.CommandResultMessage;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.deadline.DeadlineManager;
import org.axonframework.deadline.annotation.DeadlineHandler;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.modelling.saga.EndSaga;
import org.axonframework.modelling.saga.SagaEventHandler;
import org.axonframework.modelling.saga.StartSaga;
import org.axonframework.queryhandling.QueryGateway;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.axonframework.spring.stereotype.Saga;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;

import com.mg.OrdersService.command.commands.ApprovedOrderCommand;
import com.mg.OrdersService.command.commands.RejectOrderCommand;
import com.mg.OrdersService.core.events.OrderApprovedEvent;
import com.mg.OrdersService.core.events.OrderCreatedEvent;
import com.mg.OrdersService.core.events.OrderRejectedEvent;
import com.mg.OrdersService.core.model.OrderSummary;
import com.mg.OrdersService.query.FindOrderQuery;
import com.mg.core.commands.CancelProductReservationCommand;
import com.mg.core.commands.ProcessPaymentCommand;
import com.mg.core.commands.ReserveProductCommand;
import com.mg.core.events.PaymentProcessedEvent;
import com.mg.core.events.ProductReservationCancelledEvent;
import com.mg.core.events.ProductReservedEvent;
import com.mg.core.model.User;
import com.mg.core.query.FetchUserPaymentDetailsQuery;

@Saga
public class OrderSaga {

	@Autowired
	private transient CommandGateway commandGateway;

	@Autowired
	private transient QueryGateway queryGateway;

	@Autowired
	private transient DeadlineManager deadlineManager;

	@Autowired
	private transient QueryUpdateEmitter queryUpdateEmitter;

	private static final Logger LOGGER = LoggerFactory.getLogger(OrderSaga.class);

	private final String PAYMENT_PROCESSING_TIMEOUT_DEADLINE = "payment-processing-deadline";

	private String scheduleId;

	@StartSaga
	@SagaEventHandler(associationProperty = "orderId")
	public void handle(OrderCreatedEvent orderCreatedEvent) {
		ReserveProductCommand reserveProductCommand = ReserveProductCommand.builder()
				.orderId(orderCreatedEvent.getOrderId()).productId(orderCreatedEvent.getProductId())
				.quantity(orderCreatedEvent.getQuantity()).userId(orderCreatedEvent.getUserId()).build();

		LOGGER.info("OrderCreatedEvent handler for orderId:" + reserveProductCommand.getOrderId() + " and productId: "
				+ reserveProductCommand.getProductId());

		commandGateway.send(reserveProductCommand, new CommandCallback<ReserveProductCommand, Object>() {

			@Override
			public void onResult(CommandMessage<? extends ReserveProductCommand> commandMessage,
					CommandResultMessage<? extends Object> commandResultMessage) {
				if (commandResultMessage.isExceptional()) {
					// Start a compensating transaction
					RejectOrderCommand rejectOrderCommand = new RejectOrderCommand(orderCreatedEvent.getOrderId(),
							commandResultMessage.exceptionResult().getMessage());

					commandGateway.send(rejectOrderCommand);
				}

			}

		});
	}

	@SagaEventHandler(associationProperty = "orderId")
	public void handle(ProductReservedEvent productReservedEvent) {
		// Process user payment
		LOGGER.info("ProductReservedEvent is called for orderId:" + productReservedEvent.getOrderId()
				+ " and productId: " + productReservedEvent.getProductId());

		FetchUserPaymentDetailsQuery fetchUserPaymentDetailsQuery = new FetchUserPaymentDetailsQuery(
				productReservedEvent.getUserId());

		User userPaymentDetails = null;
		try {
			userPaymentDetails = queryGateway.query(fetchUserPaymentDetailsQuery, ResponseTypes.instanceOf(User.class))
					.join();
		} catch (Exception ex) {
			LOGGER.error(ex.getMessage());

			// start compensating transaction
			cancelProductReservation(productReservedEvent, ex.getMessage());
			return;
		}
		if (userPaymentDetails == null) {
			// start compensating transaction
			cancelProductReservation(productReservedEvent, "Could not fetch user payment details");
			return;
		}
		LOGGER.info("Successfully fetched user payment details for user" + userPaymentDetails.getFirstName());

		scheduleId = deadlineManager.schedule(Duration.of(10, ChronoUnit.SECONDS), PAYMENT_PROCESSING_TIMEOUT_DEADLINE,
				productReservedEvent);

		ProcessPaymentCommand processPaymentCommand = ProcessPaymentCommand.builder()
				.orderId(productReservedEvent.getProductId()).paymentDetails(userPaymentDetails.getPaymentDetails())
				.paymentId(UUID.randomUUID().toString()).build();

		String result = null;
		try {
			result = commandGateway.sendAndWait(processPaymentCommand);
		} catch (Exception ex) {
			LOGGER.error(ex.getMessage());
			// Start compensating transactions
			cancelProductReservation(productReservedEvent, ex.getMessage());
			return;
		}
		if (result == null) {
			LOGGER.info("ProcessPaymentCommand result in null. Inistating transaction is called for orderId:");
			cancelProductReservation(productReservedEvent,
					"Could not process user payment with provided payment details");
		}
	}

	private void cancelProductReservation(ProductReservedEvent productReservedEvent, String reason) {
		cancelDeadline();

		CancelProductReservationCommand publishProductReservationCommand = CancelProductReservationCommand.builder()
				.orderId(productReservedEvent.getOrderId()).productId(productReservedEvent.getProductId())
				.quantity(productReservedEvent.getQuantity()).userId(productReservedEvent.getUserId()).reason(reason)
				.build();

		commandGateway.send(publishProductReservationCommand);

	}

	@SagaEventHandler(associationProperty = "orderId")
	public void handle(PaymentProcessedEvent paymentProcessedEvent) {
		// Process user payment
		cancelDeadline();
		deadlineManager.cancelAll(PAYMENT_PROCESSING_TIMEOUT_DEADLINE);
		ApprovedOrderCommand approvedOrderCommand = new ApprovedOrderCommand(paymentProcessedEvent.getOrderId());
		commandGateway.send(approvedOrderCommand);
	}

	@SagaEventHandler(associationProperty = "orderId")
	public void handle(ProductReservationCancelledEvent productReservationCancelledEvent) {

		// Create and send a RejectOrderCommand
		RejectOrderCommand rejectOrderCommand = new RejectOrderCommand(productReservationCancelledEvent.getOrderId(),
				productReservationCancelledEvent.getReason());

		commandGateway.send(rejectOrderCommand);
	}

	public void cancelDeadline() {
		if (scheduleId != null) {
			deadlineManager.cancelSchedule(PAYMENT_PROCESSING_TIMEOUT_DEADLINE, scheduleId);
			scheduleId = null;
		}

	}

	@SagaEventHandler(associationProperty = "orderId")
	public void handle(OrderApprovedEvent orderApprovedEvent) {

		LOGGER.info("Order is Approved, orderSaga is complete for orderId:" + orderApprovedEvent.getOrderId());
		// SagaLifecycle.end();
		queryUpdateEmitter.emit(FindOrderQuery.class, query -> true,
				new OrderSummary(orderApprovedEvent.getOrderId(), orderApprovedEvent.getOrderStatus(),""));
	}

	@EndSaga
	@SagaEventHandler(associationProperty = "orderId")
	public void handle(OrderRejectedEvent orderRejectedEvent) {

		LOGGER.info("Order is Approved, orderSaga is complete for orderId:" + orderRejectedEvent.getOrderId());

		// SagaLifecycle.end();
		queryUpdateEmitter.emit(FindOrderQuery.class, query -> true,
				new OrderSummary(orderRejectedEvent.getOrderId(), orderRejectedEvent.getOrderstatus(),orderRejectedEvent.getReason()));
		
	}

	@DeadlineHandler(deadlineName = PAYMENT_PROCESSING_TIMEOUT_DEADLINE)
	public void handlePaymentDeadline(ProductReservedEvent productReservedEvent) {
		LOGGER.info(
				"Payment processing deadline took place. Sending a compensating command to cancel the product reservation");
		cancelProductReservation(productReservedEvent, "Payment timeout");
	}

}
