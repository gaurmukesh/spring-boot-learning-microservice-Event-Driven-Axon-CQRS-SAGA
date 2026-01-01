package com.mg.ProductsService.command.interceptor;

import java.util.List;
import java.util.function.BiFunction;

import org.axonframework.messaging.Message;
import org.axonframework.messaging.MessageDispatchInterceptor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.mg.ProductsService.command.CreateProductCommand;
import com.mg.ProductsService.core.data.ProductLookupEntity;
import com.mg.ProductsService.core.data.ProductLookupRepository;

@Component
public class CreateProductCommandInterceptor implements MessageDispatchInterceptor<Message<?>> {

	private static final Logger LOGGER = LoggerFactory.getLogger(CreateProductCommandInterceptor.class);
	
	private final ProductLookupRepository productLookupRepository;

	public CreateProductCommandInterceptor(ProductLookupRepository productLookupRepository) {
		this.productLookupRepository = productLookupRepository;
	}

	

	@Override
	public BiFunction<Integer, Message<?>, Message<?>> handle(List<? extends Message<?>> messages) {
		// TODO Auto-generated method stub
		return (index, command) -> {
			
			LOGGER.info("Intercepted command: " + command.getPayloadType());
			
			if (CreateProductCommand.class.equals(command.getPayloadType())) {
				CreateProductCommand createProductCommand = (CreateProductCommand) command.getPayload();

				ProductLookupEntity productLookupEntity = productLookupRepository.findByProductIdOrTitle(createProductCommand.getProductId(), 
						createProductCommand.getTitle());
				if (productLookupEntity != null) {
					throw new IllegalStateException(
							String.format("Product with productId %s or title %s already exist", 
									createProductCommand.getProductId(), createProductCommand.getTitle())
							);
				}
				 // if (createProductCommand.getPrice().compareTo(BigDecimal.ZERO) <= 0) { throw
				  //new IllegalArgumentException("Price cannot less or equal than zero"); }
				  
				 // if (createProductCommand.getTitle() == null ||
				  //createProductCommand.getTitle().isBlank()) { throw new
				  //IllegalArgumentException("Title cannot be empty"); }
				 

			}
			return command;
		};

	}

}
