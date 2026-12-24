package com.caceres.embutidos.service;

import com.caceres.embutidos.entity.Product;
import com.caceres.embutidos.entity.ProductImage;
import com.caceres.embutidos.exception.BusinessException;
import com.caceres.embutidos.exception.ResourceNotFoundException;
import com.caceres.embutidos.repository.ProductImageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.util.UUID;

@Service
public class ProductImageService {
    private final ProductImageRepository images;

    public ProductImageService(ProductImageRepository images) {
        this.images = images;
    }

    @Transactional(readOnly = true)
    public byte[] read(Long id) {
        return images.findById(id).orElseThrow(() ->
                new ResourceNotFoundException("El producto no tiene una imagen subida.")).getContent();
    }

    @Transactional
    public void replace(Product product, byte[] jpeg) {
        ProductImage image = images.findById(product.getId()).orElseGet(() -> new ProductImage(product));
        image.replace(jpeg);
        images.save(image);
        product.setImageUrl("/api/products/" + product.getId() + "/image?v=" + UUID.randomUUID());
    }

    @Transactional
    public void applyUrl(Product product, String value) {
        String url = value == null || value.isBlank() ? null : value.trim();
        String previous = product.getImageUrl();
        if (url != null && url.equals(previous)) {
            return;
        }
        if (url != null && !isExternalUrl(url)) {
            throw new BusinessException("La imagen debe tener una URL http o https válida.");
        }
        if (previous != null && previous.startsWith("/api/products/")) {
            images.deleteById(product.getId());
        }
        product.setImageUrl(url);
    }

    private boolean isExternalUrl(String url) {
        try {
            URI uri = URI.create(url);
            return uri.getHost() != null && ("https".equalsIgnoreCase(uri.getScheme())
                    || "http".equalsIgnoreCase(uri.getScheme()));
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }
}
