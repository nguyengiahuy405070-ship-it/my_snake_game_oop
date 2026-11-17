package com.snakearena.tools;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

public class InspectPixels {
    public static void main(String[] args) throws Exception {
        BufferedImage spit2 = ImageIO.read(new File("src/assets/boss/snake/snake_spit_2.png"));
        int w = spit2.getWidth();
        int h = spit2.getHeight();
        System.out.println("snake_spit_2 size: " + w + "x" + h);

        // Check for pixels near the right edge (x > w - 10)
        for (int y = 0; y < h; y++) {
            for (int x = w - 15; x < w; x++) {
                int rgb = spit2.getRGB(x, y);
                int a = (rgb >>> 24);
                if (a > 0) {
                    int r = (rgb >> 16) & 0xFF;
                    int g = (rgb >> 8) & 0xFF;
                    int b = rgb & 0xFF;
                    int diff = Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b));
                    if (diff <= 15) {
                        System.out.printf("Residual pixel in spit_2 at (%d,%d): RGB(%d,%d,%d), diff=%d\n", x, y, r, g, b, diff);
                    }
                }
            }
        }
    }
}
