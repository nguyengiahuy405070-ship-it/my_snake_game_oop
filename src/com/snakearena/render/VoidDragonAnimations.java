package com.snakearena.render;

import com.snakearena.entity.Boss;
import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;

/**
 * Quản lý hoạt ảnh sprite 16-bit cho Boss Màn 3: Hư Không Thần Long (VOID_DRAGON).
 * Nạp từ src/assets/boss/void_dragon_sheet.png (3 hàng x 6 cột), khử nền magenta/góc ảnh,
 * pre-bake bản lật trái/phải và các trạng thái Zero-GC.
 */
public final class VoidDragonAnimations {
    private static boolean initialized = false;
    private static boolean available = false;

    public static final double VOID_DRAGON_SCALE = 0.88;
    private static final int ROWS = 3;
    private static final int COLS = 6;

    private static final BufferedImage[] flyingRight = new BufferedImage[COLS];
    private static final BufferedImage[] flyingLeft = new BufferedImage[COLS];
    private static final BufferedImage[] crawlRight = new BufferedImage[COLS];
    private static final BufferedImage[] crawlLeft = new BufferedImage[COLS];

    private static BufferedImage idleFrame;
    private static BufferedImage chargeFrame;
    private static BufferedImage attackFrame;
    private static BufferedImage ultFrame;
    private static BufferedImage exhaustedFrame;

    private VoidDragonAnimations() {}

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
            flyingRight[c] = processCell(sheet.getSubimage(c * cellW, 0, cellW, cellH));
            flyingLeft[c] = flipHorizontal(flyingRight[c]);

            crawlRight[c] = processCell(sheet.getSubimage(c * cellW, cellH, cellW, cellH));
            crawlLeft[c] = flipHorizontal(crawlRight[c]);
        }

        idleFrame = processCell(sheet.getSubimage(0, cellH * 2, cellW, cellH));
        chargeFrame = processCell(sheet.getSubimage(cellW, cellH * 2, cellW, cellH));
        attackFrame = processCell(sheet.getSubimage(cellW * 2, cellH * 2, cellW, cellH));
        ultFrame = processCell(sheet.getSubimage(cellW * 3, cellH * 2, cellW, cellH));
        exhaustedFrame = processCell(sheet.getSubimage(cellW * 4, cellH * 2, cellW, cellH));

        available = (flyingRight[0] != null);
    }

    public static boolean isAvailable() {
        if (!initialized) init();
        return available;
    }

    public static BufferedImage getFlyingFrame(int index, boolean facingRight) {
        if (!initialized) init();
        int idx = Math.floorMod(index, COLS);
        return facingRight ? flyingRight[idx] : flyingLeft[idx];
    }

    public static BufferedImage getCrawlFrame(int index, boolean facingRight) {
        if (!initialized) init();
        int idx = Math.floorMod(index, COLS);
        return facingRight ? crawlRight[idx] : crawlLeft[idx];
    }

    public static BufferedImage getIdleFrame() {
        if (!initialized) init();
        return idleFrame;
    }

    public static BufferedImage getChargeFrame() {
        if (!initialized) init();
        return chargeFrame;
    }

    public static BufferedImage getAttackFrame() {
        if (!initialized) init();
        return attackFrame;
    }

    public static BufferedImage getUltFrame() {
        if (!initialized) init();
        return ultFrame;
    }

    public static BufferedImage getExhaustedFrame() {
        if (!initialized) init();
        return exhaustedFrame;
    }

    public static BufferedImage getCurrentFrame(Boss boss) {
        if (!initialized) init();
        if (!available || boss == null) return null;

        boolean facingRight = Math.cos(boss.getAngle()) >= 0.0;
        Boss.SnakeBossState sState = boss.getSnakeState();

        if (boss.getStunTimer() > 0.0 || boss.isRecovering()) {
            return exhaustedFrame;
        }
        if (sState == Boss.SnakeBossState.ROAR_WINDUP) {
            return (boss.getSnakeSkillType() == Boss.SnakeSkillType.METEOR_RAIN) ? ultFrame : chargeFrame;
        }
        if (sState == Boss.SnakeBossState.VENOM_SPIT) {
            return attackFrame;
        }
        if (sState == Boss.SnakeBossState.COIL_DASH) {
            int idx = (int) (boss.getAnimTimer() * 10.0);
            return getCrawlFrame(idx, facingRight);
        }
        int idx = (int) (boss.getAnimTimer() * 7.5);
        return getFlyingFrame(idx, facingRight);
    }

    private static BufferedImage loadSheet() {
        String[] filePaths = {
                "src/assets/boss/void_dragon_sheet.png",
                "assets/boss/void_dragon_sheet.png"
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
                "/assets/boss/void_dragon_sheet.png",
                "void_dragon_sheet.png"
        };
        for (String rp : resPaths) {
            try (InputStream is = VoidDragonAnimations.class.getResourceAsStream(rp)) {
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

                boolean isPureMagenta = (r > 180 && b > 180 && g < 100 && (r - g) > 80 && (b - g) > 80);
                boolean nearCornerBg = (Math.abs(r - bgR) <= 34 && Math.abs(g - bgG) <= 28 && Math.abs(b - bgB) <= 34);

                if (isPureMagenta || nearCornerBg) {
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

        int targetW = Math.max(1, (int) Math.round(cw * VOID_DRAGON_SCALE));
        int targetH = Math.max(1, (int) Math.round(ch * VOID_DRAGON_SCALE));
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
}
