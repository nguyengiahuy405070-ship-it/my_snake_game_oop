package com.snakearena.render;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;

/**
 * SeagullAnimations quản lý và tiền xử lý sprite sheet của Hải Âu săn mồi (Map 2: OceanStage).
 * Nạp từ src/assets/seagull/seagull_sheet.png (lưới 2 hàng x 5 cột):
 * - Hàng 1 (0..4): 5 khung hình vỗ cánh bay lượn (Flap)
 * - Hàng 2, Cột 1: Hover / Lock mục tiêu
 * - Hàng 2, Cột 2: Bổ nhào (Dive)
 * - Hàng 2, Cột 3: Chạm mặt nước vồ mồi (Strike)
 * - Hàng 2, Cột 4: Bay vút lên trời (Ascend)
 * - Hàng 2, Cột 5: Lướt gió (Glide)
 * Tự động xóa nền magenta (#FF00FF / nền góc ảnh) và pre-bake sẵn bản lật ngang (Zero-GC).
 */
public final class SeagullAnimations {
    private static boolean initialized = false;
    private static boolean available = false;

    public static final double SEAGULL_BASE_SCALE = 0.62;
    private static final int COLS = 5;
    private static final int ROWS = 2;

    private static final BufferedImage[] flapRight = new BufferedImage[COLS];
    private static final BufferedImage[] flapLeft = new BufferedImage[COLS];

    private static BufferedImage hoverLockRight, hoverLockLeft;
    private static BufferedImage diveRight, diveLeft;
    private static BufferedImage strikeRight, strikeLeft;
    private static BufferedImage ascendRight, ascendLeft;
    private static BufferedImage glideRight, glideLeft;

    private SeagullAnimations() {}

    public static synchronized void init() {
        if (initialized) return;
        initialized = true;

        BufferedImage sheet = loadSheet();
        if (sheet == null) {
            available = false;
            return;
        }

        int cellW = Math.max(1, sheet.getWidth() / COLS);
        int cellH = Math.max(1, sheet.getHeight() / ROWS);

        for (int c = 0; c < COLS; c++) {
            BufferedImage raw = sheet.getSubimage(c * cellW, 0, cellW, cellH);
            flapRight[c] = processCell(raw);
            flapLeft[c] = flipHorizontal(flapRight[c]);
        }

        hoverLockRight = processCell(sheet.getSubimage(0, cellH, cellW, cellH));
        hoverLockLeft = flipHorizontal(hoverLockRight);

        diveRight = processCell(sheet.getSubimage(cellW, cellH, cellW, cellH));
        diveLeft = flipHorizontal(diveRight);

        strikeRight = processCell(sheet.getSubimage(cellW * 2, cellH, cellW, cellH));
        strikeLeft = flipHorizontal(strikeRight);

        ascendRight = processCell(sheet.getSubimage(cellW * 3, cellH, cellW, cellH));
        ascendLeft = flipHorizontal(ascendRight);

        glideRight = processCell(sheet.getSubimage(cellW * 4, cellH, cellW, cellH));
        glideLeft = flipHorizontal(glideRight);

        available = (flapRight[0] != null);
    }

    public static boolean isAvailable() {
        if (!initialized) init();
        return available;
    }

    private static BufferedImage loadSheet() {
        String[] filePaths = {
                "src/assets/seagull/seagull_sheet.png",
                "assets/seagull/seagull_sheet.png"
        };
        for (String p : filePaths) {
            File f = new File(p);
            if (f.exists()) {
                try {
                    BufferedImage img = ImageIO.read(f);
                    if (img != null) return img;
                } catch (Exception ignored) {}
            }
        }
        String[] resPaths = {
                "/assets/seagull/seagull_sheet.png",
                "seagull_sheet.png"
        };
        for (String rp : resPaths) {
            try (InputStream is = SeagullAnimations.class.getResourceAsStream(rp)) {
                if (is != null) {
                    BufferedImage img = ImageIO.read(is);
                    if (img != null) return img;
                }
            } catch (Exception ignored) {}
        }
        return null;
    }

    private static BufferedImage processCell(BufferedImage cell) {
        if (cell == null) return null;
        int w = cell.getWidth();
        int h = cell.getHeight();
        int bgRgb = cell.getRGB(0, 0);
        int bgR = (bgRgb >> 16) & 0xFF;
        int bgG = (bgRgb >> 8) & 0xFF;
        int bgB = bgRgb & 0xFF;

        BufferedImage clean = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int minX = w, minY = h, maxX = -1, maxY = -1;

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = cell.getRGB(x, y);
                int r = (argb >> 16) & 0xFF;
                int g = (argb >> 8) & 0xFF;
                int b = argb & 0xFF;

                boolean isMagenta = (r > 170 && b > 170 && g < 115 && (r - g) > 65 && (b - g) > 65);
                int dr = Math.abs(r - bgR);
                int dg = Math.abs(g - bgG);
                int db = Math.abs(b - bgB);
                boolean nearCornerBg = (dr + dg + db) <= 75;

                if (isMagenta || nearCornerBg) {
                    clean.setRGB(x, y, 0x00000000);
                } else {
                    clean.setRGB(x, y, (0xFF << 24) | (r << 16) | (g << 8) | b);
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                }
            }
        }

        if (maxX < minX || maxY < minY) {
            return clean;
        }
        int pad = 2;
        int cx0 = Math.max(0, minX - pad);
        int cy0 = Math.max(0, minY - pad);
        int cw = Math.min(w - cx0, (maxX - minX + 1) + pad * 2);
        int ch = Math.min(h - cy0, (maxY - minY + 1) + pad * 2);
        BufferedImage cropped = clean.getSubimage(cx0, cy0, cw, ch);

        int targetW = Math.max(1, (int) Math.round(cw * SEAGULL_BASE_SCALE));
        int targetH = Math.max(1, (int) Math.round(ch * SEAGULL_BASE_SCALE));
        Image scaled = cropped.getScaledInstance(targetW, targetH, Image.SCALE_AREA_AVERAGING);
        BufferedImage res = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = res.createGraphics();
        g2.drawImage(scaled, 0, 0, null);
        g2.dispose();
        return res;
    }

    private static BufferedImage flipHorizontal(BufferedImage src) {
        if (src == null) return null;
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage flipped = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = flipped.createGraphics();
        g.drawImage(src, w, 0, 0, h, 0, 0, w, h, null);
        g.dispose();
        return flipped;
    }

    public static BufferedImage getFlapFrame(int index, boolean facingRight) {
        if (!initialized) init();
        int idx = Math.floorMod(index, COLS);
        return facingRight ? flapRight[idx] : flapLeft[idx];
    }

    public static BufferedImage getHoverLockFrame(boolean facingRight) {
        if (!initialized) init();
        return facingRight ? hoverLockRight : hoverLockLeft;
    }

    public static BufferedImage getDiveFrame(boolean facingRight) {
        if (!initialized) init();
        return facingRight ? diveRight : diveLeft;
    }

    public static BufferedImage getStrikeFrame(boolean facingRight) {
        if (!initialized) init();
        return facingRight ? strikeRight : strikeLeft;
    }

    public static BufferedImage getAscendFrame(boolean facingRight) {
        if (!initialized) init();
        return facingRight ? ascendRight : ascendLeft;
    }

    public static BufferedImage getGlideFrame(boolean facingRight) {
        if (!initialized) init();
        return facingRight ? glideRight : glideLeft;
    }
}
