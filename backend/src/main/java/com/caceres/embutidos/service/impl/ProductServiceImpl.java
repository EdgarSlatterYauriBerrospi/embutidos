package com.caceres.embutidos.service.impl;

import java.util.List;

import com.caceres.embutidos.dto.ProductRequest;
import com.caceres.embutidos.dto.ProductResponse;
import com.caceres.embutidos.entity.Product;
import com.caceres.embutidos.exception.ResourceNotFoundException;
import com.caceres.embutidos.repository.ProductRepository;
import com.caceres.embutidos.service.ProductService;
import com.caceres.embutidos.service.ProductImageService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;

    private final ProductImageService images;

    public ProductServiceImpl(ProductRepository productRepository, ProductImageService images) {
        this.productRepository = productRepository;
        this.images = images;
    }

    @Override
    @Transactional
    public ProductResponse createProduct(ProductRequest request) {
        return createProduct(request, null);
    }

    @Override
    @Transactional
    public ProductResponse createProduct(ProductRequest request, byte[] jpeg) {
        Product product = new Product();
        product.setStock(0);
        applyEditableFields(product, request);
        product = productRepository.save(product);
        applyImage(product, request, jpeg);
        return toResponse(product);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {
        return toResponse(findProduct(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> getAllProducts() {
        return productRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        return updateProduct(id, request, null);
    }

    @Override
    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request, byte[] jpeg) {
        Product product = lockProduct(id);
        applyEditableFields(product, request);
        applyImage(product, request, jpeg);
        return toResponse(product);
    }

    private void applyImage(Product product, ProductRequest request, byte[] jpeg) {
        if (jpeg == null) {
            images.applyUrl(product, request.imageUrl());
        } else {
            images.replace(product, jpeg);
        }
    }

    @Override
    @Transactional
    public void removeImage(Long id) {
        images.applyUrl(lockProduct(id), null);
    }

    private Product lockProduct(Long id) {
        return productRepository.findForUpdateById(id)
                .orElseThrow(() -> new ResourceNotFoundException("El producto no existe."));
    }

    @Override
    @Transactional
    public void deactivateProduct(Long id) {
        Product product = findProduct(id);
        product.setActive(false);
        productRepository.save(product);
    }

    private Product findProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
    }

    private void applyEditableFields(Product product, ProductRequest request) {
        product.setName(request.name());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setMinimumStock(request.minimumStock());
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getStock(),
                product.getMinimumStock(),
                product.getImageUrl(),
                product.isActive()
        );
    }
}
