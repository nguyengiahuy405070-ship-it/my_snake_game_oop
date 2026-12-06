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
 * Ưu tiên nạp bộ sprite tách nền sạch từ src/assets/boss/dragon/ (dragon_*.png),
 * fallback về src/assets/boss/void_dragon_sheet.png (3 hàng x 6 cột) nếu thiếu file lẻ,
 * pre-bake bản lật trái/phải và các trạng thái Zero-GC.
 */
public final class VoidDragonAnimations {
    private static boolean initialized = false;
    private static boolean available = false;

    public static final double VOID_DRAGON_SCALE = 0.88;
    private static final int SHEET_ROWS = 3;
    private static final int SHEET_COLS = 6;
    private static final int DRAGON_FRAMES = 5;

    private static int activeFrameCount = DRAGON_FRAMES;
    private static final BufferedImage[] flyingRight = new BufferedImage[SHEET_COLS];
    private static final BufferedImage[] flyingLeft = new BufferedImage[SHEET_COLS];
    private static final BufferedImage[] crawlRight = new BufferedImage[SHEET_COLS];
    private static final BufferedImage[] crawlLeft = new BufferedImage[SHEET_COLS];

    private static BufferedImage idleRight, idleLeft;
    private static BufferedImage chargeRight, chargeLeft;
    private static BufferedImage attackRight, attackLeft;
    private static BufferedImage ultRight, ultLeft;
    private static BufferedImage exhaustedRight, exhaustedLeft;

    private VoidDragonAnimations() {}

    public static synchronized void init() {
        if (initialized) return;
        initialized = true;

        boolean loadedIndividual = loadIndividualSprites();
        if (!loadedIndividual) {
            loadFromSheetFallback();
        }

        available = (flyingRight[0] != null && crawlRight[0] != null
                && idleRight != null && chargeRight != null
                && attackRight != null && ultRight != null && exhaustedRight != null);
    }

    private static boolean loadIndividualSprites() {
        for (int i = 0; i < DRAGON_FRAMES; i++) {
            BufferedImage side = scaleImage(loadDragonAsset("dragon_slither_side_" + i + ".png"), VOID_DRAGON_SCALE);
            BufferedImage front = scaleImage(loadDragonAsset("dragon_slither_front_" + i + ".png"), VOID_DRAGON_SCALE);
            if (side == null || front == null) {
                return false;
            }
            flyingRight[i] = side;
            flyingLeft[i] = flipHorizontal(side);
            crawlRight[i] = front;
            crawlLeft[i] = flipHorizontal(front);
        }

        idleRight = scaleImage(loadDragonAsset("dragon_idle.png"), VOID_DRAGON_SCALE);
        chargeRight = scaleImage(loadDragonAsset("dragon_charge.png"), VOID_DRAGON_SCALE);
        attackRight = scaleImage(loadDragonAsset("dragon_spit.png"), VOID_DRAGON_SCALE);
        ultRight = scaleImage(loadDragonAsset("dragon_meteor.png"), VOID_DRAGON_SCALE);
        exhaustedRight = scaleImage(loadDragonAsset("dragon_recover.png"), VOID_DRAGON_SCALE);

        if (idleRight == null || chargeRight == null || attackRight == null
                || ultRight == null || exhaustedRight == null) {
            return false;
        }

        idleLeft = flipHorizontal(idleRight);
        chargeLeft = flipHorizontal(chargeRight);
        attackLeft = flipHorizontal(attackRight);
        ultLeft = flipHorizontal(ultRight);
        exhaustedLeft = flipHorizontal(exhaustedRight);

        activeFrameCount = DRAGON_FRAMES;
        return true;
    }

    private static void loadFromSheetFallback() {
        BufferedImage sheet = loadSheet();
        if (sheet == null) {
            return;
        }

        int cellW = Math.max(1, sheet.getWidth() / SHEET_COLS);
        int cellH = Math.max(1, sheet.getHeight() / SHEET_ROWS);

        for (int c = 0; c < SHEET_COLS; c++) {
            flyingRight[c] = processCell(sheet.getSubimage(c * cellW, 0, cellW, cellH));
            flyingLeft[c] = flipHorizontal(flyingRight[c]);

            crawlRight[c] = processCell(sheet.getSubimage(c * cellW, cellH, cellW, cellH));
            crawlLeft[c] = flipHorizontal(crawlRight[c]);
        }

        idleRight = processCell(sheet.getSubimage(0, cellH * 2, cellW, cellH));
        chargeRight = processCell(sheet.getSubimage(cellW, cellH * 2, cellW, cellH));
        attackRight = processCell(sheet.getSubimage(cellW * 2, cellH * 2, cellW, cellH));
        ultRight = processCell(sheet.getSubimage(cellW * 3, cellH * 2, cellW, cellH));
        exhaustedRight = processCell(sheet.getSubimage(cellW * 4, cellH * 2, cellW, cellH));

        idleLeft = flipHorizontal(idleRight);
        chargeLeft = flipHorizontal(chargeRight);
        attackLeft = flipHorizontal(attackRight);
        ultLeft = flipHorizontal(ultRight);
        exhaustedLeft = flipHorizontal(exhaustedRight);

        activeFrameCount = SHEET_COLS;
    }

    public static boolean isAvailable() {
        if (!initialized) init();
        return available;
    }

    public static BufferedImage getFlyingFrame(int index, boolean facingRight) {
        if (!initialized) init();
        int idx = Math.floorMod(index, activeFrameCount);
        return facingRight ? flyingRight[idx] : flyingLeft[idx];
    }

    public static BufferedImage getCrawlFrame(int index, boolean facingRight) {
        if (!initialized) init();
        int idx = Math.floorMod(index, activeFrameCount);
        return facingRight ? crawlRight[idx] : crawlLeft[idx];
    }

    public static BufferedImage getIdleFrame() {
        if (!initialized) init();
        return idleRight;
    }

    public static BufferedImage getChargeFrame() {
        if (!initialized) init();
        return chargeRight;
    }

    public static BufferedImage getAttackFrame() {
        if (!initialized) init();
        return attackRight;
    }

    public static BufferedImage getUltFrame() {
        if (!initialized) init();
        return ultRight;
    }

    public static BufferedImage getExhaustedFrame() {
        if (!initialized) init();
        return exhaustedRight;
    }

    public static BufferedImage getCurrentFrame(Boss boss) {
        if (!initialized) init();
        if (!available || boss == null) return null;

        boolean facingRight = Math.cos(boss.getAngle()) >= 0.0;
        Boss.SnakeBossState sState = boss.getSnakeState();

        if (boss.getStunTimer() > 0.0 || boss.isRecovering()) {
            return facingRight ? exhaustedRight : exhaustedLeft;
        }
        if (sState == Boss.SnakeBossState.ROAR_WINDUP) {
            if (boss.getSnakeSkillType() == Boss.SnakeSkillType.METEOR_RAIN) {
                return facingRight ? ultRight : ultLeft;
            }
            return facingRight ? chargeRight : chargeLeft;
        }
        if (sState == Boss.SnakeBossState.VENOM_SPIT) {
            return facingRight ? attackRight : attackLeft;
        }
        if (sState == Boss.SnakeBossState.COIL_DASH || sState == Boss.SnakeBossState.CHASE) {
            double sin = Math.sin(boss.getAngle());
            double cos = Math.cos(boss.getAngle());
            int idx = (int) (boss.getAnimTimer() * (sState == Boss.SnakeBossState.COIL_DASH ? 10.0 : 7.5));
            if (Math.abs(sin) > 0.70 && Math.abs(cos) < 0.65) {
                return getCrawlFrame(idx, facingRight);
            }
            return getFlyingFrame(idx, facingRight);
        }
        return facingRight ? idleRight : idleLeft;
    }

    private static BufferedImage loadDragonAsset(String name) {
        try (InputStream is = VoidDragonAnimations.class.getResourceAsStream("/assets/boss/dragon/" + name)) {
            if (is != null) {
                BufferedImage img = ImageIO.read(is);
                if (img != null) return img;
            }
        } catch (Exception ignored) {}

        String[] filePaths = {
                "src/assets/boss/dragon/" + name,
                "assets/boss/dragon/" + name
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
        return null;
    }

    private static BufferedImage scaleImage(BufferedImage src, double scale) {
        if (src == null) return null;
        int targetW = Math.max(1, (int) Math.round(src.getWidth() * scale));
        int targetH = Math.max(1, (int) Math.round(src.getHeight() * scale));
        BufferedImage res = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = res.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, targetW, targetH, null);
        g.dispose();
        return res;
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
