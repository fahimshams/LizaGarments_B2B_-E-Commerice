package com.lizagarments.garments.product.service;

import com.lizagarments.garments.category.entity.Category;
import com.lizagarments.garments.category.repository.CategoryRepository;
import com.lizagarments.garments.common.exception.ResourceNotFoundException;
import com.lizagarments.garments.product.dto.ProductRequest;
import com.lizagarments.garments.product.dto.ProductResponse;
import com.lizagarments.garments.product.entity.Product;
import com.lizagarments.garments.product.mapper.ProductMapper;
import com.lizagarments.garments.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductMapper productMapper;

    @Override
    @Transactional
    public ProductResponse create(ProductRequest request) {
        Category category = resolveCategory(request.getCategoryId());
        Product product = productMapper.toEntity(request);
        product.setCategory(category);
        product.setActive(true);
        return productMapper.toResponse(productRepository.save(product));
    }

    @Override
    @Transactional
    public ProductResponse update(UUID id, ProductRequest request) {
        Product product = findProductOrThrow(id);
        Category category = resolveCategory(request.getCategoryId());
        productMapper.updateEntityFromRequest(request, product);
        product.setCategory(category);
        return productMapper.toResponse(productRepository.save(product));
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        Product product = findProductOrThrow(id);
        product.setActive(false);
        productRepository.save(product);
    }

    @Override
    public ProductResponse getById(UUID id) {
        return productMapper.toResponse(findProductOrThrow(id));
    }

    @Override
    public List<ProductResponse> getAll() {
        return productRepository.findAllByActiveTrue()
                .stream()
                .map(productMapper::toResponse)
                .toList();
    }

    private Product findProductOrThrow(UUID id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
    }

    private Category resolveCategory(UUID categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category", categoryId));
    }
}
