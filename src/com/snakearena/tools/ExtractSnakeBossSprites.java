package com.snakearena.tools;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.io.File;

public class ExtractSnakeBossSprites {
    public static void main(String[] args) throws Exception {
        File file = new File("C:/Users/Gia Huy/.gemini/antigravity/brain/654b6c66-ba54-4cb1-9fa5-1e908db71677/.user_uploaded/media_1794554360414_ea38478a.jpg");
        BufferedImage sheet = ImageIO.read(file);
        int w = sheet.getWidth();
        int h = sheet.getHeight();
        System.out.println("Loaded Boss Rắn Sheet: " + w + "x" + h);

        File outDir = new File("src/assets/boss/snake");
        if (!outDir.exists()) outDir.mkdirs();
        File assetsOutDir = new File("assets/boss/snake");
        if (!assetsOutDir.exists()) assetsOutDir.mkdirs();

        int cols = 5;
        int rows = 3;

        // Bounding boxes chính xác từng ô (bỏ viền ngoài ảnh, phân cách rõ ràng)
        int[][] row0Boxes = {
                {4, 4, 138, 172},
                {142, 4, 142, 172},
                {284, 4, 142, 172},
                {426, 4, 142, 172},
                {568, 4, 146, 172}
        };

        int[][] row1Boxes = {
                {4, 176, 138, 174},
                {142, 176, 142, 174},
                {284, 176, 142, 174},
                {426, 176, 142, 174},
                {568, 176, 146, 174}
        };

        int[][] row2Boxes = {
                {4, 351, 138, 175},     // 0: Idle cuộn mình
                {143, 351, 140, 175},   // 1: Charge há họng phát sáng
                {284, 351, 163, 175},   // 2: Spit 1 (3 cầu lửa)
                {448, 351, 134, 175},   // 3: Spit 2 (5 cầu lửa)
                {583, 351, 131, 175}    // 4: Recover thở khói
        };

        int[][][] allBoxes = { row0Boxes, row1Boxes, row2Boxes };
        BufferedImage[][] frames = new BufferedImage[rows][cols];

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int[] b = allBoxes[r][c];
                BufferedImage cell = sheet.getSubimage(b[0], b[1], b[2], b[3]);
                BufferedImage clean = cleanCheckerboard(cell, r, c);
                BufferedImage cropped = autoCrop(clean);
                frames[r][c] = cropped;

                String frameName;
                if (r == 0) {
                    frameName = "snake_slither_side_" + c + ".png";
                } else if (r == 1) {
                    frameName = "snake_slither_front_" + c + ".png";
                } else {
                    frameName = switch (c) {
                        case 0 -> "snake_idle.png";
                        case 1 -> "snake_charge.png";
                        case 2 -> "snake_spit_1.png";
                        case 3 -> "snake_spit_2.png";
                        case 4 -> "snake_recover.png";
                        default -> "snake_skill_" + c + ".png";
                    };
                }

                ImageIO.write(cropped, "png", new File(outDir, frameName));
                ImageIO.write(cropped, "png", new File(assetsOutDir, frameName));
                System.out.printf("Row %d, Col %d -> %-24s (%dx%d px)\n", r, c, frameName, cropped.getWidth(), cropped.getHeight());
            }
        }

        // Master Transparent Sprite Sheet 5x3
        int cellWidth = 160;
        int cellHeight = 160;
        BufferedImage masterSheet = new BufferedImage(cellWidth * cols, cellHeight * rows, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gSheet = masterSheet.createGraphics();

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                BufferedImage f = frames[r][c];
                int dx = c * cellWidth + (cellWidth - f.getWidth()) / 2;
                int dy = r * cellHeight + (cellHeight - f.getHeight()) / 2;
                gSheet.drawImage(f, dx, dy, null);
            }
        }
        gSheet.dispose();

        ImageIO.write(masterSheet, "png", new File(outDir, "snake_boss_sheet.png"));
        ImageIO.write(masterSheet, "png", new File(assetsOutDir, "snake_boss_sheet.png"));
        System.out.println("Đã lưu Master Sheet: snake_boss_sheet.png (" + masterSheet.getWidth() + "x" + masterSheet.getHeight() + " px)");

        File previewFile = new File("C:/Users/Gia Huy/.gemini/antigravity/brain/654b6c66-ba54-4cb1-9fa5-1e908db71677/boss_snake_second_preview.png");
        ImageIO.write(masterSheet, "png", previewFile);
        System.out.println("Đã xuất ảnh Preview: " + previewFile.getAbsolutePath());
    }

    /**
     * Làm sạch nền caro hoàn hảo:
     * 1. Xóa tất cả pixel thuộc nền caro xám trung tính (kể cả JPEG compression artifacts).
     * 2. Tuyệt đối bảo vệ 100% vảy đen, mắt đỏ, miệng phát sáng và cầu năng lượng.
     */
    private static BufferedImage cleanCheckerboard(BufferedImage src, int row, int col) {
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage res = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgb = src.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;

                int max = Math.max(r, Math.max(g, b));
                int min = Math.min(r, Math.min(g, b));
                int diff = max - min;

                // Nền caro và các biến thể nén JPEG xám nhạt:
                // diff <= 16 và min >= 150 (hoặc diff <= 20 và min >= 170)
                boolean isChecker = (diff <= 16 && min >= 150);

                if (isChecker) {
                    res.setRGB(x, y, 0x00000000);
                } else {
                    res.setRGB(x, y, 0xFF000000 | (r << 16) | (g << 8) | b);
                }
            }
        }

        // Khử viền xám mờ chuyển tiếp ở biên giáp với pixel trong suốt (chỉ xóa nếu diff <= 15 và min >= 120)
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgb = res.getRGB(x, y);
                if ((rgb >>> 24) != 0) {
                    int r = (rgb >> 16) & 0xFF;
                    int g = (rgb >> 8) & 0xFF;
                    int b = rgb & 0xFF;
                    int max = Math.max(r, Math.max(g, b));
                    int min = Math.min(r, Math.min(g, b));
                    int diff = max - min;

                    if (diff <= 12 && min >= 140) {
                        boolean adjacentToTransparent = false;
                        for (int dy = -1; dy <= 1; dy++) {
                            for (int dx = -1; dx <= 1; dx++) {
                                int nx = x + dx;
                                int ny = y + dy;
                                if (nx >= 0 && nx < w && ny >= 0 && ny < h) {
                                    if ((res.getRGB(nx, ny) >>> 24) == 0) {
                                        adjacentToTransparent = true;
                                        break;
                                    }
                                }
                            }
                            if (adjacentToTransparent) break;
                        }
                        if (adjacentToTransparent) {
                            res.setRGB(x, y, 0x00000000);
                        }
                    }
                }
            }
        }

        return res;
    }

    private static BufferedImage autoCrop(BufferedImage src) {
        int w = src.getWidth();
        int h = src.getHeight();
        int minX = w, minY = h, maxX = -1, maxY = -1;

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int a = (src.getRGB(x, y) >>> 24);
                if (a > 15) {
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
