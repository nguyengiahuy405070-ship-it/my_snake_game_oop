package com.snakearena.tools;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

public class InspectFrogImage {
    public static void main(String[] args) throws Exception {
        File file = new File("C:/Users/Gia Huy/.gemini/antigravity/brain/654b6c66-ba54-4cb1-9fa5-1e908db71677/.user_uploaded/media_1794548925792_2d78699f.jpg");
        if (!file.exists()) {
            System.err.println("File not found: " + file.getAbsolutePath());
            return;
        }
        BufferedImage img = ImageIO.read(file);
        System.out.println("Dimensions: " + img.getWidth() + "x" + img.getHeight());

        // Check top row (row 0: land frogs), bottom row (row 1: water frogs)
        // Let's sample colors across the image to see what the background is.
        // The background is a faux transparency checkerboard: white/light-gray squares or light purple/blue.
        for (int y = 0; y < 10; y++) {
            int rgb = img.getRGB(y * 10, y * 10);
            int r = (rgb >> 16) & 0xFF;
            int g = (rgb >> 8) & 0xFF;
            int b = rgb & 0xFF;
            System.out.printf("Sample (%d, %d): R=%d G=%d B=%d\n", y * 10, y * 10, r, g, b);
        }
    }
}
