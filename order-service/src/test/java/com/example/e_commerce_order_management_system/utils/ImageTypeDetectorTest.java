package com.example.e_commerce_order_management_system.utils;

import com.example.e_commerce_order_management_system.utils.ImageTypeDetector.ImageType;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImageTypeDetectorTest {

    private static byte[] padded(int... head) {
        byte[] data = new byte[32];
        for (int i = 0; i < head.length; i++) data[i] = (byte) head[i];
        return data;
    }

    @Test
    void detectsJpeg() {
        assertEquals(ImageType.JPEG, ImageTypeDetector.detect(padded(0xFF, 0xD8, 0xFF, 0xE0)).orElseThrow());
    }

    @Test
    void detectsPng() {
        assertEquals(ImageType.PNG,
                ImageTypeDetector.detect(padded(0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)).orElseThrow());
    }

    @Test
    void detectsWebp() {
        byte[] data = padded('R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P');
        assertEquals(ImageType.WEBP, ImageTypeDetector.detect(data).orElseThrow());
    }

    @Test
    void rejectsSvgHtmlAndGarbageEvenWithAnImageFileName() {
        byte[] svg = "<svg xmlns='http://www.w3.org/2000/svg' onload='alert(1)'></svg>".getBytes(StandardCharsets.UTF_8);
        byte[] html = "<html><script>alert(1)</script></html>".getBytes(StandardCharsets.UTF_8);
        assertTrue(ImageTypeDetector.detect(svg).isEmpty());
        assertTrue(ImageTypeDetector.detect(html).isEmpty());
        assertTrue(ImageTypeDetector.detect(new byte[64]).isEmpty());
    }

    @Test
    void rejectsNullAndTooShortInput() {
        assertTrue(ImageTypeDetector.detect(null).isEmpty());
        assertTrue(ImageTypeDetector.detect(Arrays.copyOf(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}, 3)).isEmpty());
    }
}
