package com.snakearena.tools;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;

public class ExtractBearSlamSprites {

    // Checkerboard detection with soft edge blending
    public static boolean isBackgroundPixel(int r, int g, int b) {
        // Square 1: ~204, 205, 186
        // Square 2: ~191, 189, 169
        if (Math.abs(r - 204) <= 16 && Math.abs(g - 205) <= 16 && Math.abs(b - 186) <= 16) return true;
        if (Math.abs(r - 191) <= 16 && Math.abs(g - 189) <= 16 && Math.abs(b - 169) <= 16) return true;
        // Blend boundaries of the checkerboard squares
        if (r >= 180 && r <= 218 && g >= 180 && g <= 218 && b >= 160 && b <= 200 && Math.abs(r - g) <= 9 && Math.abs(g - b) <= 28) {
            return true;
        }
        return false;
    }

    public static BufferedImage makeTransparentAndCrop(BufferedImage src, int x0, int y0, int w, int h) {
        BufferedImage sub = src.getSubimage(x0, y0, w, h);
        BufferedImage res = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);

        int minX = w, maxX = -1, minY = h, maxY = -1;

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgb = sub.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;

                if (isBackgroundPixel(r, g, b)) {
                    res.setRGB(x, y, 0x00000000);
                } else {
                    res.setRGB(x, y, rgb | 0xFF000000);
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                }
            }
        }

        // Clean isolated noise / single pixel artifacts
        for (int y = 1; y < h - 1; y++) {
            for (int x = 1; x < w - 1; x++) {
                if ((res.getRGB(x, y) & 0xFF000000) != 0) {
                    int neighborCount = 0;
                    for (int dy = -1; dy <= 1; dy++) {
                        for (int dx = -1; dx <= 1; dx++) {
                            if (dx == 0 && dy == 0) continue;
                            if ((res.getRGB(x + dx, y + dy) & 0xFF000000) != 0) {
                                neighborCount++;
                            }
                        }
                    }
                    if (neighborCount <= 1) {
                        res.setRGB(x, y, 0x00000000);
                    }
                }
            }
        }

        if (maxX >= minX && maxY >= minY) {
            int cropW = maxX - minX + 1;
            int cropH = maxY - minY + 1;
            BufferedImage cropped = new BufferedImage(cropW, cropH, BufferedImage.TYPE_INT_ARGB);
            for (int cy = 0; cy < cropH; cy++) {
                for (int cx = 0; cx < cropW; cx++) {
                    cropped.setRGB(cx, cy, res.getRGB(minX + cx, minY + cy));
                }
            }
            return cropped;
        }

        return res;
    }

    public static void main(String[] args) throws Exception {
        File file = new File("C:/Users/Gia Huy/.gemini/antigravity/brain/654b6c66-ba54-4cb1-9fa5-1e908db71677/.user_uploaded/media_1794550806493_8a04129a.jpg");
        BufferedImage img = ImageIO.read(file);

        File outDir = new File("C:/Users/Gia Huy/.gemini/antigravity/scratch/snake_arena_ecosystem/src/assets/bear/slam");
        outDir.mkdirs();

        // Row 0: Walk & Sprint
        // col 0: 23..143 (walk)
        // col 1: 175..296 (walk growl)
        // col 2: 329..483 (charge start)
        // col 3: 499..694 (charge fast)
        BufferedImage r0c0 = makeTransparentAndCrop(img, 20, 18, 125, 105);
        BufferedImage r0c1 = makeTransparentAndCrop(img, 170, 18, 130, 105);
        BufferedImage r0c2 = makeTransparentAndCrop(img, 325, 18, 160, 105);
        BufferedImage r0c3 = makeTransparentAndCrop(img, 495, 18, 205, 105);

        // Row 1: Roar / Target Lock & Jump Prep
        // col 0: 34..138 (roar 1)
        // col 1: 180..289 (roar 2)
        // col 2: 413..522 (leap prep 1)
        // col 3: 570..679 (leap prep 2)
        BufferedImage r1c0 = makeTransparentAndCrop(img, 30, 134, 115, 122);
        BufferedImage r1c1 = makeTransparentAndCrop(img, 175, 134, 120, 122);
        BufferedImage r1c2 = makeTransparentAndCrop(img, 408, 134, 120, 122);
        BufferedImage r1c3 = makeTransparentAndCrop(img, 565, 134, 120, 122);

        // Row 2: Slam Impact & Shockwave & Recovery
        // col 0: 18..161 (slam 1)
        // col 1: 192..332 (slam 2 impact)
        // col 2: 364..524 (shockwave FX)
        // col 3: 549..704 (recovery skid)
        BufferedImage r2c0 = makeTransparentAndCrop(img, 15, 265, 155, 140);
        BufferedImage r2c1 = makeTransparentAndCrop(img, 185, 265, 155, 140);
        BufferedImage r2c2 = makeTransparentAndCrop(img, 360, 265, 165, 140);
        BufferedImage r2c3 = makeTransparentAndCrop(img, 545, 265, 165, 140);

        ImageIO.write(r0c2, "PNG", new File(outDir, "bear_charge_0.png"));
        ImageIO.write(r0c3, "PNG", new File(outDir, "bear_charge_1.png"));

        ImageIO.write(r1c0, "PNG", new File(outDir, "bear_roar_0.png"));
        ImageIO.write(r1c1, "PNG", new File(outDir, "bear_roar_1.png"));
        ImageIO.write(r1c2, "PNG", new File(outDir, "bear_leap_0.png"));
        ImageIO.write(r1c3, "PNG", new File(outDir, "bear_leap_1.png"));

        ImageIO.write(r2c0, "PNG", new File(outDir, "bear_slam_0.png"));
        ImageIO.write(r2c1, "PNG", new File(outDir, "bear_slam_impact.png"));
        ImageIO.write(r2c2, "PNG", new File(outDir, "bear_shockwave_fx.png"));
        ImageIO.write(r2c3, "PNG", new File(outDir, "bear_slam_recover.png"));

        System.out.println("Extracted bear slam sprites successfully to: " + outDir.getAbsolutePath());
    }
}
