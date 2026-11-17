package com.snakearena.tools;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayDeque;
import java.util.Queue;

public class ExtractSubmergedFrogSprites {
    public static void main(String[] args) throws Exception {
        File file = new File("C:/Users/Gia Huy/.gemini/antigravity/brain/654b6c66-ba54-4cb1-9fa5-1e908db71677/.user_uploaded/media_1794549615479_9d8f6bb3.png");
        BufferedImage sheet = ImageIO.read(file);

        File outDir = new File("src/assets/frog");
        if (!outDir.exists()) outDir.mkdirs();
        File assetsOutDir = new File("assets/frog");
        if (!assetsOutDir.exists()) assetsOutDir.mkdirs();

        // 2 submerged ripple frogs:
        // Left: x 15..170, y 10..160
        // Right: x 185..345, y 10..160
        int[][] boxes = {
                {15, 10, 155, 150},
                {185, 10, 160, 150}
        };

        for (int i = 0; i < 2; i++) {
            int[] b = boxes[i];
            BufferedImage sub = sheet.getSubimage(b[0], b[1], b[2], b[3]);
            BufferedImage clean = removeCheckerboard(sub);
            BufferedImage cropped = autoCrop(clean);

            ImageIO.write(cropped, "png", new File(outDir, "frog_water_ripple_" + i + ".png"));
            ImageIO.write(cropped, "png", new File(assetsOutDir, "frog_water_ripple_" + i + ".png"));
            System.out.printf("Saved frog_water_ripple_%d.png (%dx%d)\n", i, cropped.getWidth(), cropped.getHeight());
        }
    }

    private static BufferedImage removeCheckerboard(BufferedImage src) {
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage res = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgb = src.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;

                // Checkerboard background is white or light gray/lavender
                boolean isBg = false;
                if (r > 220 && g > 220 && b > 230) isBg = true;
                else if (r > 238 && g > 238 && b > 238) isBg = true;
                else if (r > 215 && g > 215 && b > 235 && Math.abs(r - g) < 15) isBg = true;

                if (!isBg) {
                    res.setRGB(x, y, rgb | 0xFF000000);
                } else {
                    res.setRGB(x, y, 0x00000000);
                }
            }
        }

        return floodFillOutside(res);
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
