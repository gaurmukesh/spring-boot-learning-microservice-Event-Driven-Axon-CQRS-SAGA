package com.mg.ProductsService.command.rest;

import java.util.UUID;

import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mg.ProductsService.command.CreateProductCommand;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/products")
public class ProductsCommandController {
	
	private final Environment environment;
	
	private final CommandGateway commandGateway;
	
	@Autowired
	public ProductsCommandController(Environment environment, CommandGateway commandGateway) {
		super();
		this.environment = environment;
		this.commandGateway = commandGateway;
	}

	
	
	@PostMapping
	public String createProduct(@Valid @RequestBody CreateProductRestModel createProductRestModel) {
		
		
		CreateProductCommand createProductCommand = CreateProductCommand.builder() .price(createProductRestModel.getPrice())
		  .quantity(createProductRestModel.getQuantity())
		  .title(createProductRestModel.getTitle())
		  .productId(UUID.randomUUID().toString()).build();
		String returnValue;
		returnValue = commandGateway.sendAndWait(createProductCommand);
		/*
		 * try { returnValue = commandGateway.sendAndWait(createProductCommand);
		 * }catch(Exception e) { returnValue = e.getLocalizedMessage(); }
		 */
		
		return returnValue;
	}

	/*
	 * @GetMapping public String getProduct() { return "HTTP GET handler"+
	 * environment.getProperty("local.server.port"); }
	 * 
	 * @PutMapping public String updateProduct() { return "HTTP UPdate handler"; }
	 * 
	 * @DeleteMapping public String deleteProduct() { return "HTTP Delete handler";
	 * }
	 */
}
