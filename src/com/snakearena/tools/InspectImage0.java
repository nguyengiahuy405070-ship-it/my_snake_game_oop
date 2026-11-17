package com.snakearena.tools;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

public class InspectImage0 {
    public static void main(String[] args) throws Exception {
        File file = new File("C:/Users/Gia Huy/.gemini/antigravity/brain/654b6c66-ba54-4cb1-9fa5-1e908db71677/.user_uploaded/media_1794549615479_9d8f6bb3.png");
        BufferedImage img = ImageIO.read(file);
        System.out.printf("Image0 dimensions: %dx%d\n", img.getWidth(), img.getHeight());

        // Check if there are 2 frogs
        // Left frog roughly x: 0 to 186, Right frog roughly x: 186 to 372
        int w = img.getWidth();
        int h = img.getHeight();

        int[] colCounts = new int[w];
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                int rgb = img.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                // Check if not checkerboard
                if (!(r > 220 && g > 220 && b > 230) && !(r > 240 && g > 240 && b > 240)) {
                    colCounts[x]++;
                }
            }
        }

        int start = -1;
        for (int x = 0; x < w; x++) {
            if (colCounts[x] > 5) {
                if (start == -1) start = x;
            } else {
                if (start != -1) {
                    System.out.printf("Span: [%d, %d] width=%d\n", start, x - 1, x - start);
                    start = -1;
                }
            }
        }
        if (start != -1) {
            System.out.printf("Span: [%d, %d] width=%d\n", start, w - 1, w - start);
        }
    }
}
