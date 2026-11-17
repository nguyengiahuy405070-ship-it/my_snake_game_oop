package com.snakearena.tools;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

public class AnalyzeBearImage {
    public static boolean isBackground(int r, int g, int b) {
        if (Math.abs(r - 204) < 18 && Math.abs(g - 205) < 18 && Math.abs(b - 186) < 18) return true;
        if (Math.abs(r - 191) < 18 && Math.abs(g - 189) < 18 && Math.abs(b - 169) < 18) return true;
        if (r >= 180 && r <= 215 && g >= 180 && g <= 215 && b >= 160 && b <= 195 && Math.abs(r - g) <= 8 && Math.abs(g - b) <= 25) {
            return true;
        }
        return false;
    }

    public static void main(String[] args) throws Exception {
        File file = new File("C:/Users/Gia Huy/.gemini/antigravity/brain/654b6c66-ba54-4cb1-9fa5-1e908db71677/.user_uploaded/media_1794550806493_8a04129a.jpg");
        BufferedImage img = ImageIO.read(file);
        int w = img.getWidth();
        int h = img.getHeight();

        int[][] rowBands = {
            {18, 120},
            {134, 255},
            {265, 405},
            {415, 525}
        };

        for (int rIdx = 0; rIdx < rowBands.length; rIdx++) {
            int y0 = rowBands[rIdx][0];
            int y1 = rowBands[rIdx][1];
            int[] colCounts = new int[w];
            for (int x = 0; x < w; x++) {
                for (int y = y0; y <= y1; y++) {
                    int rgb = img.getRGB(x, y);
                    int r = (rgb >> 16) & 0xFF;
                    int g = (rgb >> 8) & 0xFF;
                    int b = rgb & 0xFF;
                    // Also ignore the outer frame if x < 5 or x > w-5
                    if (x >= 5 && x <= w - 6 && !isBackground(r, g, b)) {
                        colCounts[x]++;
                    }
                }
            }

            System.out.printf("\nRow %d (y=%d..%d) col segments:\n", rIdx, y0, y1);
            boolean inCol = false;
            int colStart = 0;
            for (int x = 5; x <= w - 6; x++) {
                if (colCounts[x] > 5) {
                    if (!inCol) {
                        inCol = true;
                        colStart = x;
                    }
                } else {
                    if (inCol) {
                        inCol = false;
                        if (x - colStart >= 20) {
                            System.out.printf("  Col: x=%d to %d (w=%d)\n", colStart, x - 1, x - colStart);
                        }
                    }
                }
            }
            if (inCol && (w - 6 - colStart >= 20)) {
                System.out.printf("  Col: x=%d to %d (w=%d)\n", colStart, w - 6, w - 5 - colStart);
            }
        }
    }
}
