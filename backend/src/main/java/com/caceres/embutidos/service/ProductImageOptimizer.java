package com.caceres.embutidos.service;

import com.caceres.embutidos.exception.BusinessException;
import com.drew.imaging.ImageMetadataReader;
import com.drew.imaging.ImageProcessingException;
import com.drew.metadata.exif.ExifIFD0Directory;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.*;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.Semaphore;

@Component
public class ProductImageOptimizer {
    private static final int MAX_BYTES = 5 * 1024 * 1024;
    private static final int MAX_PIXELS = 20_000_000;
    private static final int MAX_EDGE = 1000;
    private static final int TARGET_BYTES = 300_000;
    private static final String INVALID = "La imagen no es válida. Usa un archivo JPG, PNG o WebP.";
    private final Semaphore decoder = new Semaphore(1);

    public byte[] optimize(MultipartFile file) {
        if (file.isEmpty()) throw new BusinessException(INVALID);
        if (file.getSize() > MAX_BYTES) throw new BusinessException("La imagen no puede superar los 5 MB.");
        if (!decoder.tryAcquire()) throw new BusinessException("Hay otra imagen en proceso. Intenta nuevamente.");
        try (var input = new MemoryCacheImageInputStream(file.getInputStream())) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new BusinessException(INVALID);
            ImageReader reader = readers.next();
            try {
                String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                validateFormat(file, format);
                reader.setInput(input, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                int edge = Math.max(width, height);
                if (width < 1 || height < 1 || edge > 10000 || (long) width * height > MAX_PIXELS) {
                    throw new BusinessException("La imagen supera los 20 megapíxeles o 10 000 píxeles por lado.");
                }
                ImageReadParam params = reader.getDefaultReadParam();
                if (format.equals("jpeg")) {
                    int sample = Math.max(1, edge / MAX_EDGE);
                    params.setSourceSubsampling(sample, sample, 0, 0);
                }
                reader.addIIOReadWarningListener((source, warning) -> { throw new BusinessException(INVALID); });
                BufferedImage source = reader.read(0, params);
                double scale = Math.min(1.0, (double) MAX_EDGE / edge);
                return compress(render(source, orientation(file), Math.max(1, (int) Math.round(width * scale)),
                        Math.max(1, (int) Math.round(height * scale))));
            } finally {
                reader.dispose();
            }
        } catch (BusinessException exception) {
            throw exception;
        } catch (IOException | ImageProcessingException | RuntimeException invalid) {
            throw new BusinessException(INVALID);
        } finally {
            decoder.release();
        }
    }

    private void validateFormat(MultipartFile file, String format) {
        String name = file.getOriginalFilename();
        String type = file.getContentType();
        if (!Set.of("jpeg", "png", "webp").contains(format) || name == null
                || !name.toLowerCase(Locale.ROOT).matches(".+\\." + (format.equals("jpeg") ? "jpe?g" : format))
                || (type != null && !type.equals("application/octet-stream") && !type.equalsIgnoreCase("image/" + format))) {
            throw new BusinessException(INVALID);
        }
    }

    private int orientation(MultipartFile file) throws IOException, ImageProcessingException {
        try (var stream = file.getInputStream()) {
            var exif = ImageMetadataReader.readMetadata(stream).getFirstDirectoryOfType(ExifIFD0Directory.class);
            Integer value = exif == null ? null : exif.getInteger(ExifIFD0Directory.TAG_ORIENTATION);
            return value == null ? 1 : value;
        }
    }

    // Apply camera rotation before discarding metadata and flatten transparency onto white.
    private BufferedImage render(BufferedImage source, int orientation, int width, int height) {
        boolean swap = orientation >= 5 && orientation <= 8;
        var result = new BufferedImage(swap ? height : width, swap ? width : height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = result.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.translate(result.getWidth() / 2.0, result.getHeight() / 2.0);
            switch (orientation) {
                case 3, 4 -> graphics.rotate(Math.PI);
                case 5, 8 -> graphics.rotate(-Math.PI / 2);
                case 6, 7 -> graphics.rotate(Math.PI / 2);
                default -> { }
            }
            if (orientation == 2 || orientation == 4 || orientation == 5 || orientation == 7) graphics.scale(-1, 1);
            graphics.translate(-width / 2.0, -height / 2.0);
            graphics.drawImage(source, 0, 0, width, height, Color.WHITE, null);
            return result;
        } finally {
            graphics.dispose();
        }
    }

    private byte[] compress(BufferedImage image) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        try {
            ImageWriteParam params = writer.getDefaultWriteParam();
            params.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            for (float quality : new float[]{0.87f, 0.76f, 0.63f, 0.5f, 0.35f}) {
                var bytes = new ByteArrayOutputStream();
                try (var output = new MemoryCacheImageOutputStream(bytes)) {
                    writer.setOutput(output);
                    params.setCompressionQuality(quality);
                    writer.write(null, new IIOImage(image, null, null), params);
                }
                if (bytes.size() < TARGET_BYTES) return bytes.toByteArray();
            }
            return compress(render(image, 1, Math.max(1, image.getWidth() / 2), Math.max(1, image.getHeight() / 2)));
        } finally {
            writer.dispose();
        }
    }
}
