package com.caceres.embutidos.controller;

import java.util.List;

import com.caceres.embutidos.dto.ProductRequest;
import com.caceres.embutidos.dto.ProductResponse;
import com.caceres.embutidos.security.AuthorizationRules;
import com.caceres.embutidos.service.ProductService;
import com.caceres.embutidos.service.ProductImageService;
import com.caceres.embutidos.service.ProductImageOptimizer;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    private final ProductImageService images;
    private final ProductImageOptimizer optimizer;

    public ProductController(ProductService productService, ProductImageService images, ProductImageOptimizer optimizer) {
        this.productService = productService;
        this.images = images;
        this.optimizer = optimizer;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(AuthorizationRules.ADMIN_ONLY)
    public ResponseEntity<ProductResponse> createWithImage(@Valid @RequestPart("product") ProductRequest request,
                                                         @RequestPart("image") MultipartFile image) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(productService.createProduct(request, optimizer.optimize(image)));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(AuthorizationRules.ADMIN_ONLY)
    public ProductResponse updateWithImage(@PathVariable Long id, @Valid @RequestPart("product") ProductRequest request,
                                           @RequestPart("image") MultipartFile image) {
        return productService.updateProduct(id, request, optimizer.optimize(image));
    }

    @GetMapping(value = "/{id}/image", produces = MediaType.IMAGE_JPEG_VALUE)
    @PreAuthorize(AuthorizationRules.ADMIN_OR_EMPLOYEE)
    public ResponseEntity<byte[]> getImage(@PathVariable Long id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.IMAGE_JPEG).body(images.read(id));
    }

    @DeleteMapping("/{id}/image")
    @PreAuthorize(AuthorizationRules.ADMIN_ONLY)
    public ResponseEntity<Void> removeImage(@PathVariable Long id) {
        productService.removeImage(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize(AuthorizationRules.ADMIN_ONLY)
    public ResponseEntity<ProductResponse> createProduct(@Valid @RequestBody ProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.createProduct(request));
    }

    @GetMapping
    @PreAuthorize(AuthorizationRules.ADMIN_OR_EMPLOYEE)
    public ResponseEntity<List<ProductResponse>> getAllProducts() {
        return ResponseEntity.ok(productService.getAllProducts());
    }

    @GetMapping("/{id}")
    @PreAuthorize(AuthorizationRules.ADMIN_OR_EMPLOYEE)
    public ResponseEntity<ProductResponse> getProductById(@PathVariable Long id) {
        return ResponseEntity.ok(productService.getProductById(id));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize(AuthorizationRules.ADMIN_ONLY)
    public ResponseEntity<ProductResponse> updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody ProductRequest request
    ) {
        return ResponseEntity.ok(productService.updateProduct(id, request));
    }

    @PatchMapping("/{id}/deactivate")
    @PreAuthorize(AuthorizationRules.ADMIN_ONLY)
    public ResponseEntity<Void> deactivateProduct(@PathVariable Long id) {
        productService.deactivateProduct(id);
        return ResponseEntity.ok().build();
    }
}
