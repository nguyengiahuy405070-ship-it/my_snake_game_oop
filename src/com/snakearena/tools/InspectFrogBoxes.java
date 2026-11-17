package com.snakearena.tools;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

public class InspectFrogBoxes {
    public static void main(String[] args) throws Exception {
        File file = new File("C:/Users/Gia Huy/.gemini/antigravity/brain/654b6c66-ba54-4cb1-9fa5-1e908db71677/.user_uploaded/media_1794548925792_2d78699f.jpg");
        BufferedImage img = ImageIO.read(file);

        // Check top right area x: 700 to 860, y: 0 to 190
        int minFrogY = 190, maxFrogY = 0;
        int minFrogX = 861, maxFrogX = 0;

        for (int y = 50; y < 190; y++) {
            for (int x = 700; x < 860; x++) {
                int rgb = img.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                // Frog green or black outline
                if ((g > r + 20 && g > b) || (r < 60 && g < 60 && b < 60)) {
                    if (x < minFrogX) minFrogX = x;
                    if (x > maxFrogX) maxFrogX = x;
                    if (y < minFrogY) minFrogY = y;
                    if (y > maxFrogY) maxFrogY = y;
                }
            }
        }
        System.out.printf("Land Frog 5 bounds: X=[%d, %d] (w=%d), Y=[%d, %d] (h=%d)\n",
                minFrogX, maxFrogX, maxFrogX - minFrogX + 1,
                minFrogY, maxFrogY, maxFrogY - minFrogY + 1);

        // Check where the icons are:
        for (int y = 0; y < 50; y++) {
            for (int x = 700; x < 860; x++) {
                int rgb = img.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                if (r < 180 && g < 180 && b < 180) {
                    System.out.printf("Icon pixel found at (%d, %d): R=%d G=%d B=%d\n", x, y, r, g, b);
                    break;
                }
            }
        }
    }
}
