package com.caceres.embutidos.service;

import java.util.List;

import com.caceres.embutidos.dto.ProductRequest;
import com.caceres.embutidos.dto.ProductResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public interface ProductService {

    ProductResponse createProduct(@NotNull @Valid ProductRequest request);

    ProductResponse createProduct(@NotNull @Valid ProductRequest request, byte[] jpeg);

    ProductResponse getProductById(Long id);

    List<ProductResponse> getAllProducts();

    ProductResponse updateProduct(Long id, @NotNull @Valid ProductRequest request);

    ProductResponse updateProduct(Long id, @NotNull @Valid ProductRequest request, byte[] jpeg);

    void removeImage(Long id);

    void deactivateProduct(Long id);
}
