package com.caceres.embutidos;

import com.caceres.embutidos.controller.ProductController;
import com.caceres.embutidos.dto.ProductRequest;
import com.caceres.embutidos.exception.BusinessException;
import com.caceres.embutidos.repository.ProductImageRepository;
import com.caceres.embutidos.repository.ProductRepository;
import com.caceres.embutidos.service.ProductImageOptimizer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:images;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class ProductImageTest {
    @Autowired ProductController controller;
    @Autowired ProductImageOptimizer optimizer;
    @Autowired ProductImageRepository images;
    @Autowired ProductRepository products;

    private ProductRequest request(String url) {
        return new ProductRequest("Sample", null, BigDecimal.TEN, 20, 1, url);
    }

    private MockMultipartFile image(String format, int width, int height) throws IOException {
        var bytes = new ByteArrayOutputStream();
        try (var output = new MemoryCacheImageOutputStream(bytes)) {
            ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), format, output);
        }
        return new MockMultipartFile("image", "test." + format, "image/" + format, bytes.toByteArray());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void savesReplacesAndRemovesWithoutChangingStock() throws IOException {
        var product = controller.createWithImage(request(null), image("png", 1600, 800)).getBody();
        Long id = product.id();
        assertEquals(0, product.stock());
        assertTrue(product.imageUrl().startsWith("/api/products/" + id + "/image?v="));
        byte[] bytes = controller.getImage(id).getBody();
        assertTrue(bytes.length < 300000);
        BufferedImage photo = ImageIO.read(new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes)));
        assertEquals(1000, photo.getWidth());
        assertEquals(500, photo.getHeight());
        controller.updateProduct(id, request(product.imageUrl()));
        assertArrayEquals(bytes, controller.getImage(id).getBody());
        var next = controller.updateWithImage(id, request(null), image("jpeg", 10, 15));
        assertNotEquals(product.imageUrl(), next.imageUrl());
        assertThrows(BusinessException.class, () -> controller.updateProduct(id, request(product.imageUrl())));
        assertEquals(next.imageUrl(), controller.getProductById(id).getBody().imageUrl());
        controller.updateProduct(id, request("https://example.org/photo.png"));
        assertFalse(images.existsById(id));
        assertEquals("https://example.org/photo.png", controller.getProductById(id).getBody().imageUrl());
        controller.updateWithImage(id, request(null), image("png", 8, 9));
        controller.removeImage(id);
        assertFalse(images.existsById(id));
        assertNull(controller.getProductById(id).getBody().imageUrl());
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void employeeCannotWriteImages() throws IOException {
        var file = image("jpeg", 8, 6);
        assertThrows(AccessDeniedException.class, () -> controller.createWithImage(request(null), file));
        assertThrows(AccessDeniedException.class, () -> controller.updateWithImage(1L, request(null), file));
        assertThrows(AccessDeniedException.class, () -> controller.removeImage(1L));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void rejectsFakeOversizedAndMismatchedImagesWithoutInsertingProducts() throws IOException {
        long count = products.count();
        var png = image("png", 4, 4);
        for (var file : new MockMultipartFile[] {
                new MockMultipartFile("image", "test.jpg", "image/jpeg", new byte[]{1, 2, 3}),
                new MockMultipartFile("image", "test.jpg", "image/jpeg", png.getBytes()),
                new MockMultipartFile("image", "test.png", "image/png", new byte[5242881]),
                image("png", 10001, 1), image("gif", 4, 4)
        }) {
            assertThrows(BusinessException.class, () -> controller.createWithImage(request(null), file));
        }
        assertThrows(BusinessException.class, () -> controller.createProduct(request("data:image/png;base64,AAAA")));
        assertEquals(count, products.count());
    }

    @Test
    void decodesWebpAndProducesJpeg() {
        byte[] webp = Base64.getDecoder().decode(
                "UklGRjwAAABXRUJQVlA4IDAAAADQAQCdASoIAAQAAgA0JaACdLoB+AADsAD+8Oj3/yC5YXXI1/8gP+QH/ID/+PIAAAA=");
        var result = optimizer.optimize(new MockMultipartFile("image", "sample.webp", "image/webp", webp));
        assertEquals(0xff, result[0] & 0xff);
        assertEquals(0xd8, result[1] & 0xff);
    }
}
