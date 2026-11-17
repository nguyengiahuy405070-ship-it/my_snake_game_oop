package com.snakearena.tools;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

public class ExtractFrogSprites {
    public static void main(String[] args) throws Exception {
        File srcFile = new File("C:/Users/Gia Huy/.gemini/antigravity/brain/654b6c66-ba54-4cb1-9fa5-1e908db71677/.user_uploaded/media_1794548925792_2d78699f.jpg");
        if (!srcFile.exists()) {
            System.err.println("File not found: " + srcFile.getAbsolutePath());
            return;
        }
        BufferedImage sheet = ImageIO.read(srcFile);
        System.out.println("Sheet loaded: " + sheet.getWidth() + "x" + sheet.getHeight());

        // Target folders
        File outDir = new File("src/assets/frog");
        if (!outDir.exists()) outDir.mkdirs();
        File assetsOutDir = new File("assets/frog");
        if (!assetsOutDir.exists()) assetsOutDir.mkdirs();

        // 5 land frames (Row 0)
        // Let's define the 5 land cell bounding boxes
        // Based on content spans from AnalyzeFrogSprites:
        // Land 0: x ~ 20..160, y ~ 45..185
        // Land 1: x ~ 200..335, y ~ 45..185
        // Land 2: x ~ 360..510, y ~ 20..185
        // Land 3: x ~ 525..680, y ~ 40..185
        // Land 4: x ~ 700..835, y ~ 55..185 (avoid icons at y < 55)

        int[][] landBoxes = {
                {20, 50, 145, 138},
                {200, 40, 140, 148},
                {360, 20, 150, 168},
                {525, 45, 155, 143},
                {700, 55, 140, 133}
        };

        // 5 water frames (Row 1)
        // Water 0: x ~ 10..175, y ~ 200..375
        // Water 1: x ~ 180..370, y ~ 200..375 (with splash)
        // Water 2: x ~ 370..535, y ~ 200..375
        // Water 3: x ~ 535..685, y ~ 200..375
        // Water 4: x ~ 695..845, y ~ 200..375

        int[][] waterBoxes = {
                {10, 210, 168, 160},
                {180, 210, 190, 160},
                {370, 210, 165, 160},
                {535, 210, 155, 160},
                {695, 210, 150, 160}
        };

        // Let's test background removal and auto-cropping
        for (int i = 0; i < 5; i++) {
            int[] b = landBoxes[i];
            BufferedImage sub = sheet.getSubimage(b[0], b[1], b[2], b[3]);
            // Remove background & separate frog body vs shadow
            BufferedImage cleanWithShadow = removeCheckerboard(sub, false);
            BufferedImage cleanFrogOnly = removeCheckerboard(sub, true); // true = also remove shadow ellipse

            BufferedImage cropWithShadow = autoCrop(cleanWithShadow);
            BufferedImage cropFrogOnly = autoCrop(cleanFrogOnly);

            ImageIO.write(cropFrogOnly, "png", new File(outDir, "frog_land_" + i + ".png"));
            ImageIO.write(cropFrogOnly, "png", new File(assetsOutDir, "frog_land_" + i + ".png"));
            ImageIO.write(cropWithShadow, "png", new File(outDir, "frog_land_shadow_" + i + ".png"));
            System.out.printf("Saved frog_land_%d.png (%dx%d)\n", i, cropFrogOnly.getWidth(), cropFrogOnly.getHeight());
        }

        for (int i = 0; i < 5; i++) {
            int[] b = waterBoxes[i];
            BufferedImage sub = sheet.getSubimage(b[0], b[1], b[2], b[3]);
            BufferedImage clean = removeCheckerboard(sub, false);
            BufferedImage cropped = autoCrop(clean);

            ImageIO.write(cropped, "png", new File(outDir, "frog_swim_" + i + ".png"));
            ImageIO.write(cropped, "png", new File(assetsOutDir, "frog_swim_" + i + ".png"));
            System.out.printf("Saved frog_swim_%d.png (%dx%d)\n", i, cropped.getWidth(), cropped.getHeight());
        }

        // Also save base frog.png as frog_land_0
        BufferedImage baseFrog = ImageIO.read(new File(outDir, "frog_land_0.png"));
        ImageIO.write(baseFrog, "png", new File("src/assets/frog.png"));
        ImageIO.write(baseFrog, "png", new File("assets/frog.png"));
        System.out.println("Base frog.png updated!");
    }

    /**
     * Remove the faux checkerboard background.
     * Checkerboard consists of white / light gray / light blue squares:
     * (R>220, G>220, B>225) or (R>235, G>235, B>235)
     * If removeShadow is true, pixels that are part of the purple/blue ground shadow are also made transparent.
     */
    private static BufferedImage removeCheckerboard(BufferedImage src, boolean removeShadow) {
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage res = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgb = src.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;

                // Checkerboard check
                boolean isBg = false;
                if (r > 220 && g > 220 && b > 230) isBg = true;
                else if (r > 238 && g > 238 && b > 238) isBg = true;
                else if (r > 215 && g > 215 && b > 235 && Math.abs(r - g) < 15) isBg = true;

                // Check shadow check if requested:
                // The ground shadow in the drawing is a purple-gray oval:
                // typical R~115..155, G~120..160, B~170..215 where B > R + 25 and B > G + 20
                if (removeShadow && !isBg) {
                    if (b > r + 20 && b > g + 15 && b > 140 && g > 90) {
                        isBg = true;
                    }
                }

                if (!isBg) {
                    res.setRGB(x, y, rgb | 0xFF000000);
                } else {
                    res.setRGB(x, y, 0x00000000);
                }
            }
        }

        // Clean flood fill from edges to remove any disconnected noise outside the main frog
        return floodFillOutside(res);
    }

    private static BufferedImage floodFillOutside(BufferedImage src) {
        int w = src.getWidth();
        int h = src.getHeight();
        boolean[][] visited = new boolean[w][h];
        Queue<Point> queue = new ArrayDeque<>();

        // Add transparent perimeter pixels
        for (int x = 0; x < w; x++) {
            if ((src.getRGB(x, 0) >>> 24) == 0) { queue.add(new Point(x, 0)); visited[x][0] = true; }
            if ((src.getRGB(x, h - 1) >>> 24) == 0) { queue.add(new Point(x, h - 1)); visited[x][h - 1] = true; }
        }
        for (int y = 0; y < h; y++) {
            if ((src.getRGB(0, y) >>> 24) == 0 && !visited[0][y]) { queue.add(new Point(0, y)); visited[0][y] = true; }
            if ((src.getRGB(w - 1, y) >>> 24) == 0 && !visited[w - 1][y]) { queue.add(new Point(w - 1, y)); visited[w - 1][y] = true; }
        }

        int[] dx = {1, -1, 0, 0};
        int[] dy = {0, 0, 1, -1};

        while (!queue.isEmpty()) {
            Point p = queue.poll();
            for (int i = 0; i < 4; i++) {
                int nx = p.x + dx[i];
                int ny = p.y + dy[i];
                if (nx >= 0 && nx < w && ny >= 0 && ny < h && !visited[nx][ny]) {
                    int argb = src.getRGB(nx, ny);
                    int a = (argb >>> 24);
                    int r = (argb >> 16) & 0xFF;
                    int g = (argb >> 8) & 0xFF;
                    int b = argb & 0xFF;

                    // If it is transparent or very faint noise / checkerboard residue near edge
                    if (a == 0 || (r > 210 && g > 210 && b > 220)) {
                        src.setRGB(nx, ny, 0);
                        visited[nx][ny] = true;
                        queue.add(new Point(nx, ny));
                    }
                }
            }
        }
        return src;
    }

    private static BufferedImage autoCrop(BufferedImage src) {
        int w = src.getWidth();
        int h = src.getHeight();
        int minX = w, minY = h, maxX = -1, maxY = -1;

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int a = (src.getRGB(x, y) >>> 24);
                if (a > 20) {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                }
            }
        }

        if (maxX < minX || maxY < minY) {
            return new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB);
        }

        int cw = maxX - minX + 1;
        int ch = maxY - minY + 1;
        BufferedImage cropped = new BufferedImage(cw, ch, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = cropped.createGraphics();
        g.drawImage(src, 0, 0, cw, ch, minX, minY, maxX + 1, maxY + 1, null);
        g.dispose();
        return cropped;
    }
}
