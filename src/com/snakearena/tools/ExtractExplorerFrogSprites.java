package com.snakearena.tools;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayDeque;
import java.util.Queue;

public class ExtractExplorerFrogSprites {
    public static void main(String[] args) throws Exception {
        File file = new File("C:/Users/Gia Huy/.gemini/antigravity/brain/654b6c66-ba54-4cb1-9fa5-1e908db71677/.user_uploaded/media_1794553600956_49863069.jpg");
        BufferedImage sheet = ImageIO.read(file);

        // Precise boxes isolating frog bodies and clean water splashes
        int[][] landBoxes = {
                {20, 30, 125, 180},    // 0: Idle sit
                {145, 20, 160, 175},   // 1: Launch jump
                {310, 20, 140, 145},   // 2: Peak jump (stops before ground shadow at y=190)
                {445, 20, 140, 185},   // 3: Descend
                {580, 45, 135, 170}    // 4: Land squash
        };

        int[][] waterBoxes = {
                {10, 275, 135, 235},   // 0: Water sit & ripples
                {140, 275, 165, 235},  // 1: Water launch splash
                {300, 275, 140, 150},  // 2: Peak jump over water (stops before ground shadow at y=440)
                {435, 275, 155, 235},  // 3: Splashdown landing rings
                {585, 275, 132, 235}   // 4: Floating resting ring
        };

        File outDir = new File("src/assets/frog");
        if (!outDir.exists()) outDir.mkdirs();
        File assetsOutDir = new File("assets/frog");
        if (!assetsOutDir.exists()) assetsOutDir.mkdirs();

        BufferedImage[] landFrames = new BufferedImage[5];
        BufferedImage[] waterFrames = new BufferedImage[5];

        System.out.println("--- Trích xuất 5 Frames Trên Cạn (Land) ---");
        for (int i = 0; i < 5; i++) {
            int[] b = landBoxes[i];
            BufferedImage sub = sheet.getSubimage(b[0], b[1], b[2], b[3]);
            BufferedImage clean = removeBackground(sub, true);
            BufferedImage cropped = autoCrop(clean);
            landFrames[i] = cropped;

            ImageIO.write(cropped, "png", new File(outDir, "frog_land_" + i + ".png"));
            ImageIO.write(cropped, "png", new File(assetsOutDir, "frog_land_" + i + ".png"));
            System.out.printf("Land %d: %dx%d px\n", i, cropped.getWidth(), cropped.getHeight());
        }

        System.out.println("\n--- Trích xuất 5 Frames Dưới Nước (Water) ---");
        for (int i = 0; i < 5; i++) {
            int[] b = waterBoxes[i];
            BufferedImage sub = sheet.getSubimage(b[0], b[1], b[2], b[3]);
            BufferedImage clean = removeBackground(sub, false);
            BufferedImage cropped = autoCrop(clean);
            waterFrames[i] = cropped;

            ImageIO.write(cropped, "png", new File(outDir, "frog_swim_" + i + ".png"));
            ImageIO.write(cropped, "png", new File(assetsOutDir, "frog_swim_" + i + ".png"));
            System.out.printf("Water %d: %dx%d px\n", i, cropped.getWidth(), cropped.getHeight());
        }

        // Tạo ảnh cơ sở frog.png từ Frame 0
        ImageIO.write(landFrames[0], "png", new File("src/assets/frog.png"));
        ImageIO.write(landFrames[0], "png", new File("assets/frog.png"));

        // Tạo Sprite Sheet trong suốt 5x2 chuẩn cho Unity / Game Engine
        int cellW = 160;
        int cellH = 140;
        BufferedImage fullSheet = new BufferedImage(cellW * 5, cellH * 2, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gSheet = fullSheet.createGraphics();

        // Row 0: Land 0..4
        for (int i = 0; i < 5; i++) {
            BufferedImage f = landFrames[i];
            int dx = i * cellW + (cellW - f.getWidth()) / 2;
            int dy = cellH - f.getHeight() - 10;
            gSheet.drawImage(f, dx, dy, null);
        }

        // Row 1: Water 0..4
        for (int i = 0; i < 5; i++) {
            BufferedImage f = waterFrames[i];
            int dx = i * cellW + (cellW - f.getWidth()) / 2;
            int dy = cellH + (cellH - f.getHeight()) / 2;
            gSheet.drawImage(f, dx, dy, null);
        }
        gSheet.dispose();

        ImageIO.write(fullSheet, "png", new File(outDir, "frog_sheet.png"));
        ImageIO.write(fullSheet, "png", new File(assetsOutDir, "frog_sheet.png"));
        System.out.println("\nĐã tạo sprite sheet chuẩn: frog_sheet.png (" + fullSheet.getWidth() + "x" + fullSheet.getHeight() + " px)");
    }

    private static BufferedImage removeBackground(BufferedImage src, boolean removeShadow) {
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage res = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgb = src.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;

                boolean isBg = isCheckerboardPixel(r, g, b);

                if (removeShadow && !isBg) {
                    if (b > r + 10 && b > g + 8 && b >= 95 && b <= 165 && r >= 70 && r <= 140 && g >= 70 && g <= 140) {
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

        return floodFillOutside(res);
    }

    private static boolean isCheckerboardPixel(int r, int g, int b) {
        int max = Math.max(r, Math.max(g, b));
        int min = Math.min(r, Math.min(g, b));
        int diff = max - min;

        // Outer border
        if (max < 55) return true;

        // Checkerboard gray
        if (diff <= 8 && min >= 105 && max <= 195) {
            return true;
        }

        return false;
    }

    private static BufferedImage floodFillOutside(BufferedImage src) {
        int w = src.getWidth();
        int h = src.getHeight();
        boolean[][] visited = new boolean[w][h];
        Queue<Point> queue = new ArrayDeque<>();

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

                    if (a == 0 || isCheckerboardPixel(r, g, b)) {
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
            return new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        }

        int cropW = maxX - minX + 1;
        int cropH = maxY - minY + 1;
        BufferedImage cropped = new BufferedImage(cropW, cropH, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < cropH; y++) {
            for (int x = 0; x < cropW; x++) {
                cropped.setRGB(x, y, src.getRGB(minX + x, minY + y));
            }
        }
        return cropped;
    }
}
