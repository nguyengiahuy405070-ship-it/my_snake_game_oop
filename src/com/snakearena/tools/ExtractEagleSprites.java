package com.snakearena.tools;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

public class ExtractEagleSprites {
    public static void main(String[] args) {
        try {
            File srcFile = new File("C:/Users/Gia Huy/.gemini/antigravity/brain/654b6c66-ba54-4cb1-9fa5-1e908db71677/.user_uploaded/media_1794547806009_a05eb225.jpg");
            if (!srcFile.exists()) {
                System.err.println("Source image not found at " + srcFile.getAbsolutePath());
                return;
            }

            BufferedImage sheet = ImageIO.read(srcFile);

            int[] colX = {40, 350, 655};
            int[] colW = {285, 280, 275};
            int[] rowY = {30, 200, 370, 540};
            int[] rowH = {150, 150, 150, 150};

            File outDir = new File("src/assets/eagle");
            if (!outDir.exists()) outDir.mkdirs();
            File assetsOutDir = new File("assets/eagle");
            if (!assetsOutDir.exists()) assetsOutDir.mkdirs();

            BufferedImage[] rawCells = new BufferedImage[12];
            int idx = 0;
            for (int r = 0; r < 4; r++) {
                for (int c = 0; c < 3; c++) {
                    int x = colX[c];
                    int y = rowY[r];
                    int w = colW[c];
                    int h = rowH[r];

                    if (x + w > sheet.getWidth()) w = sheet.getWidth() - x;
                    if (y + h > sheet.getHeight()) h = sheet.getHeight() - y;

                    BufferedImage cell = sheet.getSubimage(x, y, w, h);
                    BufferedImage clean = removeBackground(cell);
                    BufferedImage filtered = filterSmallArtifacts(clean);
                    BufferedImage cropped = autoCrop(filtered);

                    rawCells[idx++] = cropped;
                }
            }

            // Map frames:
            // Flap cycle (6 frames): 2 (wings high), 0 (wings mid-high), 1 (wings spread), 3 (wings flat), 4 (wings mid), 5 (wings down)
            int[] flapIndices = {2, 0, 1, 3, 4, 5};
            for (int i = 0; i < flapIndices.length; i++) {
                BufferedImage f = rawCells[flapIndices[i]];
                saveBoth(f, "eagle_flap_" + i + ".png", outDir, assetsOutDir);
            }

            // Dive frame: index 10 (diving with wings back)
            BufferedImage diveImg = rawCells[10];
            saveBoth(diveImg, "eagle_dive.png", outDir, assetsOutDir);

            // Strike frame: index 7 (talons extended)
            BufferedImage strikeImg = rawCells[7];
            saveBoth(strikeImg, "eagle_strike.png", outDir, assetsOutDir);

            // Ascend frame: index 2 (wings up pulling into air)
            BufferedImage ascendImg = rawCells[2];
            saveBoth(ascendImg, "eagle_ascend.png", outDir, assetsOutDir);

            // Save default eagle.png (frame 0) for backward compatibility
            saveBoth(rawCells[0], "eagle.png", new File("src/assets"), new File("assets"));

            System.out.println("All eagle sprite animations extracted and saved successfully!");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void saveBoth(BufferedImage img, String name, File dir1, File dir2) throws Exception {
        ImageIO.write(img, "png", new File(dir1, name));
        ImageIO.write(img, "png", new File(dir2, name));
        System.out.println("Saved " + name + " (" + img.getWidth() + "x" + img.getHeight() + ")");
    }

    private static boolean isBackground(int rgb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;

        if (r > 240 && g > 240 && b > 240) return true;
        if (b > r + 12 && b > 150) return true;
        if (b > 195 && g > 185 && r < 235) return true;
        if (b >= g && b > r + 6 && b > 140) return true;

        return false;
    }

    private static BufferedImage removeBackground(BufferedImage src) {
        int w = src.getWidth();
        int h = src.getHeight();
        boolean[][] visited = new boolean[w][h];
        Queue<Point> queue = new ArrayDeque<>();

        for (int x = 0; x < w; x++) {
            if (isBackground(src.getRGB(x, 0))) {
                visited[x][0] = true;
                queue.add(new Point(x, 0));
            }
            if (isBackground(src.getRGB(x, h - 1))) {
                visited[x][h - 1] = true;
                queue.add(new Point(x, h - 1));
            }
        }
        for (int y = 0; y < h; y++) {
            if (isBackground(src.getRGB(0, y))) {
                visited[0][y] = true;
                queue.add(new Point(0, y));
            }
            if (isBackground(src.getRGB(w - 1, y))) {
                visited[w - 1][y] = true;
                queue.add(new Point(w - 1, y));
            }
        }

        int[] dx = {0, 0, 1, -1};
        int[] dy = {1, -1, 0, 0};

        while (!queue.isEmpty()) {
            Point p = queue.poll();
            for (int i = 0; i < 4; i++) {
                int nx = p.x + dx[i];
                int ny = p.y + dy[i];
                if (nx >= 0 && nx < w && ny >= 0 && ny < h && !visited[nx][ny]) {
                    if (isBackground(src.getRGB(nx, ny))) {
                        visited[nx][ny] = true;
                        queue.add(new Point(nx, ny));
                    }
                }
            }
        }

        BufferedImage res = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (!visited[x][y]) {
                    res.setRGB(x, y, src.getRGB(x, y));
                }
            }
        }
        return res;
    }

    private static BufferedImage filterSmallArtifacts(BufferedImage src) {
        int w = src.getWidth();
        int h = src.getHeight();
        boolean[][] visited = new boolean[w][h];
        BufferedImage res = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);

        int[] dx = {0, 0, 1, -1};
        int[] dy = {1, -1, 0, 0};

        List<List<Point>> allComponents = new ArrayList<>();

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int alpha = (src.getRGB(x, y) >> 24) & 0xFF;
                if (alpha > 20 && !visited[x][y]) {
                    List<Point> comp = new ArrayList<>();
                    Queue<Point> q = new ArrayDeque<>();
                    visited[x][y] = true;
                    Point start = new Point(x, y);
                    q.add(start);
                    comp.add(start);

                    while (!q.isEmpty()) {
                        Point p = q.poll();
                        for (int i = 0; i < 4; i++) {
                            int nx = p.x + dx[i];
                            int ny = p.y + dy[i];
                            if (nx >= 0 && nx < w && ny >= 0 && ny < h && !visited[nx][ny]) {
                                int a = (src.getRGB(nx, ny) >> 24) & 0xFF;
                                if (a > 20) {
                                    visited[nx][ny] = true;
                                    Point np = new Point(nx, ny);
                                    q.add(np);
                                    comp.add(np);
                                }
                            }
                        }
                    }
                    allComponents.add(comp);
                }
            }
        }

        // Find the maximum component size (the eagle body)
        int maxSize = 0;
        for (List<Point> comp : allComponents) {
            maxSize = Math.max(maxSize, comp.size());
        }

        // Keep the main body and any significant connected parts (> 500 pixels)
        for (List<Point> comp : allComponents) {
            if (comp.size() >= Math.max(500, (int) (maxSize * 0.15))) {
                for (Point p : comp) {
                    res.setRGB(p.x, p.y, src.getRGB(p.x, p.y));
                }
            }
        }
        return res;
    }

    private static BufferedImage autoCrop(BufferedImage src) {
        int w = src.getWidth();
        int h = src.getHeight();
        int minX = w, maxX = 0, minY = h, maxY = 0;
        boolean hasPixels = false;

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int alpha = (src.getRGB(x, y) >> 24) & 0xFF;
                if (alpha > 20) {
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                    minY = Math.min(minY, y);
                    maxY = Math.max(maxY, y);
                    hasPixels = true;
                }
            }
        }

        if (!hasPixels) return src;

        minX = Math.max(0, minX - 1);
        minY = Math.max(0, minY - 1);
        maxX = Math.min(w - 1, maxX + 1);
        maxY = Math.min(h - 1, maxY + 1);

        int cropW = maxX - minX + 1;
        int cropH = maxY - minY + 1;
        return src.getSubimage(minX, minY, cropW, cropH);
    }
}
