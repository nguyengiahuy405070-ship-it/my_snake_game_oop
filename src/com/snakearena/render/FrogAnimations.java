package com.snakearena.render;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;

/**
 * FrogAnimations quản lý và tiền xử lý hoạt ảnh sprite của Chú ếch (Prey.Type.FROG).
 * Bao gồm:
 * 1. Chu kỳ nhảy trên cạn (Land Hop Cycle - 5 frames):
 *    - Frame 0: Ngồi nghỉ (Idle / Rest)
 *    - Frame 1: Bật nhảy / Vươn người (Spring / Launch)
 *    - Frame 2: Đỉnh cao không trung (Mid-air Peak)
 *    - Frame 3: Chuẩn bị tiếp đất (Descend / Prep)
 *    - Frame 4: Tiếp đất nhún mình (Land / Squash)
 * 2. Chu kỳ bơi dưới nước (Water Swim Cycle - 5 frames):
 *    - Frame 0: Lướt trôi, chân duỗi thẳng (Streamline Glide)
 *    - Frame 1: Đạp nước mạnh tung bọt (Power Kick & Splash)
 *    - Frame 2: Lướt tiến kèm bọt nhỏ (Coast forward)
 *    - Frame 3: Co chân chuẩn bị đạp (Legs Tuck)
 *    - Frame 4: Thả lỏng dập dềnh (Idle Float)
 *
 * Tất cả được tiền xử lý thu nhỏ (Pre-scale) bằng Area-Averaging và tạo sẵn bản lật ngang
 * (Facing Right và Facing Left) để render Zero-GC trong vòng lặp game.
 */
public class FrogAnimations {
    private static boolean initialized = false;

    // Tỉ lệ scale chuẩn so với kích thước gốc (~124x122 -> ~36x35 px trên cạn, ~42x26 px dưới nước)
    public static final double FROG_SCALE = 0.28;

    private static int landWidth = 36;
    private static int landHeight = 35;
    private static int swimWidth = 44;
    private static int swimHeight = 28;
    private static int rippleWidth = 42;
    private static int rippleHeight = 28;

    // Anchor: điểm tiếp đất chân ếch (căn giữa đáy)
    private static int landAnchorX = 18;
    private static int landAnchorY = 34;
    private static int swimAnchorX = 22;
    private static int swimAnchorY = 14;
    private static int rippleAnchorX = 21;
    private static int rippleAnchorY = 14;

    // 5 frames Land x 2 hướng nhìn
    private static BufferedImage[] landFramesRight = new BufferedImage[5];
    private static BufferedImage[] landFramesLeft = new BufferedImage[5];

    // 5 frames Swim x 2 hướng nhìn
    private static BufferedImage[] swimFramesRight = new BufferedImage[5];
    private static BufferedImage[] swimFramesLeft = new BufferedImage[5];

    // 2 frames Nổi ngâm mình tạo sóng gợn (Submerged Ripple) x 2 hướng nhìn
    private static BufferedImage[] rippleFramesRight = new BufferedImage[2];
    private static BufferedImage[] rippleFramesLeft = new BufferedImage[2];

    public static synchronized void init() {
        if (initialized) return;

        // 1. Nạp và tiền xử lý 5 frames Trên cạn (Land)
        for (int i = 0; i < 5; i++) {
            BufferedImage raw = loadFrogAsset("frog_land_" + i + ".png");
            if (raw == null) raw = loadFrogAsset("frog.png");
            landFramesRight[i] = scaleImageAreaAveraging(raw, landWidth, landHeight);
            landFramesLeft[i] = flipHorizontal(landFramesRight[i]);
        }

        // 2. Nạp và tiền xử lý 5 frames Dưới nước (Swim)
        for (int i = 0; i < 5; i++) {
            BufferedImage raw = loadFrogAsset("frog_swim_" + i + ".png");
            if (raw == null) raw = loadFrogAsset("frog.png");
            swimFramesRight[i] = scaleImageAreaAveraging(raw, swimWidth, swimHeight);
            swimFramesLeft[i] = flipHorizontal(swimFramesRight[i]);
        }

        // 3. Nạp và tiền xử lý 2 frames Ngâm mình gợn sóng (Ripple)
        for (int i = 0; i < 2; i++) {
            BufferedImage raw = loadFrogAsset("frog_water_ripple_" + i + ".png");
            if (raw == null) raw = loadFrogAsset("frog.png");
            rippleFramesRight[i] = scaleImageAreaAveraging(raw, rippleWidth, rippleHeight);
            rippleFramesLeft[i] = flipHorizontal(rippleFramesRight[i]);
        }

        initialized = true;
    }

    private static BufferedImage loadFrogAsset(String filename) {
        String[] paths = {
                "src/assets/frog/" + filename,
                "assets/frog/" + filename,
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
                "/assets/frog/" + filename,
                "/assets/" + filename,
                filename
        };
        for (String rp : resPaths) {
            try (InputStream is = FrogAnimations.class.getResourceAsStream(rp)) {
                if (is != null) {
                    BufferedImage img = ImageIO.read(is);
                    if (img != null) return img;
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private static BufferedImage scaleImageAreaAveraging(BufferedImage src, int targetW, int targetH) {
        if (src == null) {
            BufferedImage fallback = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = fallback.createGraphics();
            g.setColor(new Color(74, 222, 128));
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

    public static BufferedImage getLandFrame(int frame, boolean facingRight) {
        if (!initialized) init();
        int idx = Math.max(0, Math.min(4, frame));
        return facingRight ? landFramesRight[idx] : landFramesLeft[idx];
    }

    public static BufferedImage getSwimFrame(int frame, boolean facingRight) {
        if (!initialized) init();
        int idx = Math.max(0, Math.min(4, frame));
        return facingRight ? swimFramesRight[idx] : swimFramesLeft[idx];
    }

    public static BufferedImage getRippleFrame(int frame, boolean facingRight) {
        if (!initialized) init();
        int idx = Math.max(0, Math.min(1, frame));
        return facingRight ? rippleFramesRight[idx] : rippleFramesLeft[idx];
    }

    public static int getLandWidth() { return landWidth; }
    public static int getLandHeight() { return landHeight; }
    public static int getSwimWidth() { return swimWidth; }
    public static int getSwimHeight() { return swimHeight; }
    public static int getRippleWidth() { return rippleWidth; }
    public static int getRippleHeight() { return rippleHeight; }

    public static int getLandAnchorX(boolean facingRight) {
        return facingRight ? landAnchorX : (landWidth - 1 - landAnchorX);
    }
    public static int getLandAnchorY() { return landAnchorY; }

    public static int getSwimAnchorX(boolean facingRight) {
        return facingRight ? swimAnchorX : (swimWidth - 1 - swimAnchorX);
    }
    public static int getSwimAnchorY() { return swimAnchorY; }

    public static int getRippleAnchorX(boolean facingRight) {
        return facingRight ? rippleAnchorX : (rippleWidth - 1 - rippleAnchorX);
    }
    public static int getRippleAnchorY() { return rippleAnchorY; }

    public static void drawSpriteWithHitFlash(Graphics2D g, BufferedImage img, int x, int y,
                                             double scaleX, double scaleY,
                                             boolean hidden, boolean stunned) {
        if (img == null) return;

        Composite oldComp = g.getComposite();
        if (hidden) {
            g.setComposite(PreyAnimations.COMPOSITE_HIDDEN);
        }

        if (Math.abs(scaleX - 1.0) < 0.01 && Math.abs(scaleY - 1.0) < 0.01) {
            // Không co giãn squash/stretch
            g.drawImage(img, x, y, null);
        } else {
            // Vẽ có co giãn squash/stretch quanh điểm neo đáy
            int w = (int) Math.round(img.getWidth() * scaleX);
            int h = (int) Math.round(img.getHeight() * scaleY);
            int dx = x + (img.getWidth() - w) / 2;
            int dy = y + (img.getHeight() - h);
            g.drawImage(img, dx, dy, w, h, null);
        }

        if (stunned) {
            long time = System.currentTimeMillis();
            if ((time / 100) % 2 == 0) {
                g.setColor(new Color(254, 240, 138, 120));
                g.fillOval(x + img.getWidth() / 2 - 6, y + img.getHeight() / 2 - 6, 12, 12);
            }
        }

        if (hidden) {
            g.setComposite(oldComp);
        }
    }
}
