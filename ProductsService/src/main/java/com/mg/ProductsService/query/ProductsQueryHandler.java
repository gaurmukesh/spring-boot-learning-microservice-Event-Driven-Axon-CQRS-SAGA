package com.mg.ProductsService.query;

import java.util.ArrayList;
import java.util.List;

import org.axonframework.queryhandling.QueryHandler;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

import com.mg.ProductsService.core.data.ProductEntity;
import com.mg.ProductsService.core.data.ProductsRepository;
import com.mg.ProductsService.query.rest.ProductRestModel;

@Component
public class ProductsQueryHandler {

	private final ProductsRepository productsRepository;

	public ProductsQueryHandler(ProductsRepository productsRepository) {
		this.productsRepository = productsRepository;
	}

	@QueryHandler
	public List<ProductRestModel> findProducts(FindProductsQuery findProductsQuery) {
		List<ProductRestModel> productRest = new ArrayList<>();
		
		List<ProductEntity> storeProduct = productsRepository.findAll();
		
		for (ProductEntity productEntity:storeProduct) {
			ProductRestModel productRestModel = new ProductRestModel();
			BeanUtils.copyProperties(productEntity, productRestModel);
			productRest.add(productRestModel);
		}
		return productRest;
	}

}
