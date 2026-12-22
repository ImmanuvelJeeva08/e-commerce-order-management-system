package com.example.e_commerce_order_management_system.utils;

import java.util.Optional;

/**
 * Identifies an uploaded image from its first bytes ("magic numbers"), never from the file name or the
 * Content-Type header, both of which the client controls. Only formats that are safe to serve inline are
 * accepted. SVG is deliberately excluded because it can carry scripts.
 */
public final class ImageTypeDetector {

    public enum ImageType {
        JPEG("image/jpeg", "jpg"),
        PNG("image/png", "png"),
        WEBP("image/webp", "webp");

        private final String contentType;
        private final String extension;

        ImageType(String contentType, String extension) {
            this.contentType = contentType;
            this.extension = extension;
        }

        public String contentType() { return contentType; }
        public String extension() { return extension; }
    }

    private ImageTypeDetector() { }

    public static Optional<ImageType> detect(byte[] d) {
        if (d == null || d.length < 12) {
            return Optional.empty();
        }
        if ((d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8 && (d[2] & 0xFF) == 0xFF) {
            return Optional.of(ImageType.JPEG);
        }
        if ((d[0] & 0xFF) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G'
                && d[4] == 0x0D && d[5] == 0x0A && d[6] == 0x1A && d[7] == 0x0A) {
            return Optional.of(ImageType.PNG);
        }
        if (d[0] == 'R' && d[1] == 'I' && d[2] == 'F' && d[3] == 'F'
                && d[8] == 'W' && d[9] == 'E' && d[10] == 'B' && d[11] == 'P') {
            return Optional.of(ImageType.WEBP);
        }
        return Optional.empty();
    }
}
