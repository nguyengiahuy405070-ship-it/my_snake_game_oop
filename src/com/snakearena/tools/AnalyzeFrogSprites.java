package com.snakearena.tools;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

public class AnalyzeFrogSprites {
    public static void main(String[] args) throws Exception {
        File file = new File("C:/Users/Gia Huy/.gemini/antigravity/brain/654b6c66-ba54-4cb1-9fa5-1e908db71677/.user_uploaded/media_1794548925792_2d78699f.jpg");
        BufferedImage img = ImageIO.read(file);

        int w = img.getWidth();
        int h = img.getHeight();

        // Check horizontal profiles for row 0 (land, y: 0 to h/2) and row 1 (water, y: h/2 to h)
        int midY = h / 2;
        System.out.println("MidY = " + midY);

        // Let's print non-background pixel counts along X for top half and bottom half
        // What is background?
        // Checkerboard colors are R > 230, G > 230, B > 230.
        // Also the top-right download icons are gray: around x > 780, y < 80.
        int[] topNonBg = new int[w];
        int[] bottomNonBg = new int[w];

        for (int x = 0; x < w; x++) {
            for (int y = 0; y < midY; y++) {
                if (isContent(img.getRGB(x, y))) topNonBg[x]++;
            }
            for (int y = midY; y < h; y++) {
                if (isContent(img.getRGB(x, y))) bottomNonBg[x]++;
            }
        }

        System.out.println("Top row content spans (x with > 5 content pixels):");
        printSpans(topNonBg, 5);

        System.out.println("Bottom row content spans:");
        printSpans(bottomNonBg, 5);
    }

    private static boolean isContent(int rgb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        // Background is near-white or light lavender/checkerboard
        // Any pixel with min(r, g, b) < 210 or substantial saturation is content.
        if (r > 225 && g > 225 && b > 235) return false;
        if (r > 240 && g > 240 && b > 240) return false;
        return true;
    }

    private static void printSpans(int[] arr, int thresh) {
        int start = -1;
        for (int i = 0; i < arr.length; i++) {
            if (arr[i] > thresh) {
                if (start == -1) start = i;
            } else {
                if (start != -1) {
                    if (i - start > 10) {
                        System.out.printf("Span: [%d -> %d] width=%d\n", start, i - 1, i - start);
                    }
                    start = -1;
                }
            }
        }
        if (start != -1 && arr.length - start > 10) {
            System.out.printf("Span: [%d -> %d] width=%d\n", start, arr.length - 1, arr.length - start);
        }
    }
}
