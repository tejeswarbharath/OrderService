package com.practical.orderapplication.client;

import com.practical.orderapplication.dto.ProductDetails;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "PRODUCT-CATALOG-SERVICE")
public interface ProductCatalogClient {

    @GetMapping("/api/products/{productId}")
    ProductDetails getProduct(
            @PathVariable("productId") Long productId
    );
}