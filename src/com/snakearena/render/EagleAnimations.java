package com.snakearena.render;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;

/**
 * EagleAnimations quản lý và tiền xử lý hoạt ảnh sprite của Đại bàng săn mồi.
 * Bao gồm:
 * 1. Chu kỳ vỗ cánh bay lượn (6 frames: flap 0..5).
 * 2. Tư thế bổ nhào tốc độ cao (dive frame).
 * 3. Tư thế vồ chạm đất giương móng vuốt (strike frame).
 * 4. Tư thế vút cánh bay lên trời (ascend frame).
 * Tất cả được tạo sẵn bản lật ngang (Facing Left và Facing Right) để render Zero-GC.
 */
public class EagleAnimations {
    private static boolean initialized = false;

    // Kích thước chuẩn trong game (native ~223x150 -> scale 0.60 -> ~136x90 px)
    public static final double EAGLE_BASE_SCALE = 0.60;
    private static int baseWidth = 136;
    private static int baseHeight = 90;

    // Flap cycle frames [0..5]
    private static BufferedImage[] flapFramesRight = new BufferedImage[6];
    private static BufferedImage[] flapFramesLeft = new BufferedImage[6];

    // Dive, Strike, Ascend
    private static BufferedImage diveFrameRight;
    private static BufferedImage diveFrameLeft;
    private static BufferedImage strikeFrameRight;
    private static BufferedImage strikeFrameLeft;
    private static BufferedImage ascendFrameRight;
    private static BufferedImage ascendFrameLeft;

    public static synchronized void init() {
        if (initialized) return;

        for (int i = 0; i < 6; i++) {
            BufferedImage raw = loadEagleAsset("eagle_flap_" + i + ".png");
            if (raw == null) raw = loadEagleAsset("eagle.png");
            flapFramesRight[i] = scaleImageProportional(raw, EAGLE_BASE_SCALE);
            flapFramesLeft[i] = flipHorizontal(flapFramesRight[i]);
        }

        BufferedImage diveRaw = loadEagleAsset("eagle_dive.png");
        diveFrameRight = scaleImageProportional(diveRaw != null ? diveRaw : flapFramesRight[3], EAGLE_BASE_SCALE);
        diveFrameLeft = flipHorizontal(diveFrameRight);

        BufferedImage strikeRaw = loadEagleAsset("eagle_strike.png");
        strikeFrameRight = scaleImageProportional(strikeRaw != null ? strikeRaw : flapFramesRight[1], EAGLE_BASE_SCALE);
        strikeFrameLeft = flipHorizontal(strikeFrameRight);

        BufferedImage ascendRaw = loadEagleAsset("eagle_ascend.png");
        ascendFrameRight = scaleImageProportional(ascendRaw != null ? ascendRaw : flapFramesRight[0], EAGLE_BASE_SCALE);
        ascendFrameLeft = flipHorizontal(ascendFrameRight);

        initialized = true;
    }

    private static BufferedImage scaleImageProportional(BufferedImage src, double scale) {
        if (src == null) return null;
        int targetW = (int) Math.round(src.getWidth() * scale);
        int targetH = (int) Math.round(src.getHeight() * scale);
        return scaleImage(src, targetW, targetH);
    }

    private static BufferedImage loadEagleAsset(String filename) {
        String[] paths = {
                "src/assets/eagle/" + filename,
                "assets/eagle/" + filename,
                "src/assets/" + filename,
                "assets/" + filename
        };

        for (String p : paths) {
            File f = new File(p);
            if (f.exists()) {
                try {
                    BufferedImage img = ImageIO.read(f);
                    if (img != null) return img;
                } catch (Exception ignored) {
                }
            }
        }

        String[] resPaths = {
                "/assets/eagle/" + filename,
                "/assets/" + filename,
                filename
        };
        for (String rp : resPaths) {
            try (InputStream is = EagleAnimations.class.getResourceAsStream(rp)) {
                if (is != null) {
                    BufferedImage img = ImageIO.read(is);
                    if (img != null) return img;
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private static BufferedImage scaleImage(BufferedImage src, int targetW, int targetH) {
        if (src == null) {
            BufferedImage fallback = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = fallback.createGraphics();
            g.setColor(new java.awt.Color(180, 83, 9));
            g.fillOval(2, 2, targetW - 4, targetH - 4);
            g.dispose();
            return fallback;
        }
        Image scaled = src.getScaledInstance(targetW, targetH, Image.SCALE_AREA_AVERAGING);
        BufferedImage res = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = res.createGraphics();
        g.drawImage(scaled, 0, 0, null);
        g.dispose();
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

    public static BufferedImage getFlapFrame(int frame, boolean facingRight) {
        if (!initialized) init();
        int idx = Math.max(0, Math.min(5, frame));
        return facingRight ? flapFramesRight[idx] : flapFramesLeft[idx];
    }

    public static BufferedImage getDiveFrame(boolean facingRight) {
        if (!initialized) init();
        return facingRight ? diveFrameRight : diveFrameLeft;
    }

    public static BufferedImage getStrikeFrame(boolean facingRight) {
        if (!initialized) init();
        return facingRight ? strikeFrameRight : strikeFrameLeft;
    }

    public static BufferedImage getAscendFrame(boolean facingRight) {
        if (!initialized) init();
        return facingRight ? ascendFrameRight : ascendFrameLeft;
    }

    public static int getBaseWidth() {
        return baseWidth;
    }

    public static int getBaseHeight() {
        return baseHeight;
    }
}
