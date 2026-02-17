package com.lizagarments.garments.product.service;

import com.lizagarments.garments.product.dto.ProductRequest;
import com.lizagarments.garments.product.dto.ProductResponse;

import java.util.List;
import java.util.UUID;

public interface ProductService {

    ProductResponse create(ProductRequest request);

    ProductResponse update(UUID id, ProductRequest request);

    void delete(UUID id);

    ProductResponse getById(UUID id);

    List<ProductResponse> getAll();
}
