package com.mg.ProductsService.query;

import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.ResetHandler;
import org.axonframework.messaging.interceptors.ExceptionHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

import com.mg.ProductsService.core.data.ProductEntity;
import com.mg.ProductsService.core.data.ProductsRepository;
import com.mg.ProductsService.core.events.ProductCreatedEvent;
import com.mg.core.events.ProductReservationCancelledEvent;
import com.mg.core.events.ProductReservedEvent;

@Component
@ProcessingGroup("product-group")
public class ProductEventsHandler {

	private ProductsRepository productsRepository;
	
	private static final Logger LOGGER = LoggerFactory.getLogger(ProductEventsHandler.class);

	//@Autowired
	public ProductEventsHandler(ProductsRepository productsRepository) {
		this.productsRepository = productsRepository;
	}
	
	@ExceptionHandler(resultType= Exception.class)	
	public void handle(Exception exeption) throws Exception {
		throw exeption;
	}

	@ExceptionHandler(resultType= IllegalArgumentException.class)	
	public void handle(IllegalArgumentException exeption) {
		
	}
	
	@EventHandler
	public void on(ProductCreatedEvent productCreatedEvent) {
		ProductEntity productEntity = new ProductEntity();
		BeanUtils.copyProperties(productCreatedEvent, productEntity);

		try {
			productsRepository.save(productEntity);
		} catch (IllegalArgumentException ex) {
			ex.printStackTrace();
		}
		//if(true) throw new Exception("Forcing exception in ProductEventsHandler class");
	}
	
	@EventHandler
	public void on(ProductReservedEvent productReservedEvent) {
		
		ProductEntity productEntity = productsRepository.findByProductId(productReservedEvent.getProductId());
		
		LOGGER.debug("productReservedEvent: curent product quantity"+productReservedEvent.getQuantity());
		productEntity.setQuantity(productEntity.getQuantity()- productReservedEvent.getQuantity());
		productsRepository.save(productEntity);
		LOGGER.debug("productReservedEvent: Save product quantity"+productReservedEvent.getQuantity());
		
		LOGGER.info("productReservedEvent handler for orderId:"+productReservedEvent.getOrderId()
		+" and productId: "+productReservedEvent.getProductId());
	}
	
	@EventHandler
	public void on(ProductReservationCancelledEvent productReservationCancelledEvent){
		
		ProductEntity currentlyStoredProduct = productsRepository.findByProductId(productReservationCancelledEvent.getProductId());
		
		LOGGER.debug("ProductReservationCancelledEvent: current product quantity"+productReservationCancelledEvent.getQuantity());
		int newQuantity = currentlyStoredProduct.getQuantity() + productReservationCancelledEvent.getQuantity();
		currentlyStoredProduct.setQuantity(newQuantity);
		productsRepository.save(currentlyStoredProduct);
		
		LOGGER.debug("ProductReservationCancelledEvent: New product quantity"+productReservationCancelledEvent.getQuantity());
		
	}
	
	@ResetHandler
	public void reset() {
		productsRepository.deleteAll();
	}
}
