package com.snakearena.render;

import com.snakearena.entity.Boss;
import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;

/**
 * SnakeBossAnimations quản lý và tiền xử lý hoạt ảnh sprite của Boss Rắn thứ hai (GIANT_PYTHON).
 * Nạp từ Sprite Sheet (image_13.png) đã cắt chuẩn 3x5:
 * - Hàng 1 (Row 0): Di chuyển uốn lượn sang ngang (Slither Side - 5 frames, lật trái/phải)
 * - Hàng 2 (Row 1): Di chuyển uốn lượn nhìn trực diện/hướng xuống (Slither Front - 5 frames)
 * - Hàng 3 (Row 2):
 *    + Col 0: Trạng thái nhàn rỗi (Idle cuộn mình)
 *    + Col 1: Tích tụ năng lượng (Charge há họng phát sáng vàng)
 *    + Col 2: Bắn đạn chùm 3 cầu năng lượng (Spit Volley 1)
 *    + Col 3: Bắn đạn chùm 5 cầu năng lượng tỏa ra (Spit Volley 2)
 *    + Col 4: Hồi chiêu / Kiệt sức thở khói (Recover)
 */
public class SnakeBossAnimations {
    private static boolean initialized = false;

    // Tỉ lệ scale hiển thị trong game (chuẩn pixel art 2D top-down)
    public static final double BOSS_SNAKE_SCALE = 0.85;

    // 5 frames Slither Side x 2 hướng (phải / trái)
    private static BufferedImage[] slitherSideRight = new BufferedImage[5];
    private static BufferedImage[] slitherSideLeft = new BufferedImage[5];

    // 5 frames Slither Front (nhìn thẳng)
    private static BufferedImage[] slitherFront = new BufferedImage[5];

    // Trạng thái kỹ năng & hành động đặc biệt x 2 hướng
    private static BufferedImage idleRight, idleLeft;
    private static BufferedImage chargeRight, chargeLeft;
    private static BufferedImage spit1Right, spit1Left;
    private static BufferedImage spit2Right, spit2Left;
    private static BufferedImage recoverRight, recoverLeft;

    public static synchronized void init() {
        if (initialized) return;

        // 1. Nạp Row 0: Slither Side
        for (int i = 0; i < 5; i++) {
            BufferedImage raw = loadAsset("snake_slither_side_" + i + ".png");
            slitherSideRight[i] = scaleImage(raw, BOSS_SNAKE_SCALE);
            slitherSideLeft[i] = flipHorizontal(slitherSideRight[i]);
        }

        // 2. Nạp Row 1: Slither Front
        for (int i = 0; i < 5; i++) {
            BufferedImage raw = loadAsset("snake_slither_front_" + i + ".png");
            slitherFront[i] = scaleImage(raw, BOSS_SNAKE_SCALE);
        }

        // 3. Nạp Row 2: Skills & Idle
        idleRight = scaleImage(loadAsset("snake_idle.png"), BOSS_SNAKE_SCALE);
        idleLeft = flipHorizontal(idleRight);

        chargeRight = scaleImage(loadAsset("snake_charge.png"), BOSS_SNAKE_SCALE);
        chargeLeft = flipHorizontal(chargeRight);

        spit1Right = scaleImage(loadAsset("snake_spit_1.png"), BOSS_SNAKE_SCALE);
        spit1Left = flipHorizontal(spit1Right);

        spit2Right = scaleImage(loadAsset("snake_spit_2.png"), BOSS_SNAKE_SCALE);
        spit2Left = flipHorizontal(spit2Right);

        recoverRight = scaleImage(loadAsset("snake_recover.png"), BOSS_SNAKE_SCALE);
        recoverLeft = flipHorizontal(recoverRight);

        initialized = true;
        System.out.println("[SnakeBossAnimations] Khởi tạo thành công toàn bộ hoạt họa Boss Rắn thứ hai!");
    }

    /**
     * Lấy Sprite phù hợp nhất theo trạng thái và hướng nhìn của Boss Rắn
     */
    public static BufferedImage getCurrentFrame(Boss boss) {
        if (!initialized) init();

        boolean faceLeft = Math.cos(boss.getAngle()) < 0.0;
        Boss.SnakeBossState sState = boss.getSnakeState();

        // 1. Bị choáng hoặc đang hồi chiêu
        if (boss.getStunTimer() > 0.0 || boss.isRecovering()) {
            return faceLeft ? recoverLeft : recoverRight;
        }

        // 2. Tụ lực há họng (Roar Windup)
        if (sState == Boss.SnakeBossState.ROAR_WINDUP) {
            return faceLeft ? chargeLeft : chargeRight;
        }

        // 3. Bắn chùm cầu năng lượng (Venom Spit / Volley)
        if (sState == Boss.SnakeBossState.VENOM_SPIT) {
            double prog = boss.getSnakeStateProgress();
            if (prog < 0.5) {
                return faceLeft ? spit1Left : spit1Right;
            } else {
                return faceLeft ? spit2Left : spit2Right;
            }
        }

        // 4. Di chuyển uốn lượn (Chase hoặc Coil Dash)
        double sin = Math.sin(boss.getAngle());
        double cos = Math.cos(boss.getAngle());
        double fps = (sState == Boss.SnakeBossState.COIL_DASH) ? 10.0 : 7.5;
        int frameIdx = Math.floorMod((int) (boss.getAnimTimer() * fps), 5);

        // Nếu di chuyển theo phương dọc (lên hoặc xuống)
        if (Math.abs(sin) > 0.70 && Math.abs(cos) < 0.65) {
            return slitherFront[frameIdx];
        }

        // Di chuyển ngang hoặc chéo
        return faceLeft ? slitherSideLeft[frameIdx] : slitherSideRight[frameIdx];
    }

    public static BufferedImage getIdleFrame(boolean faceLeft) {
        if (!initialized) init();
        return faceLeft ? idleLeft : idleRight;
    }

    private static BufferedImage loadAsset(String name) {
        try {
            InputStream is = SnakeBossAnimations.class.getResourceAsStream("/assets/boss/snake/" + name);
            if (is != null) {
                BufferedImage img = ImageIO.read(is);
                if (img != null) return img;
            }
        } catch (Exception ignored) {}

        File f1 = new File("src/assets/boss/snake/" + name);
        if (f1.exists()) {
            try { return ImageIO.read(f1); } catch (Exception ignored) {}
        }
        File f2 = new File("assets/boss/snake/" + name);
        if (f2.exists()) {
            try { return ImageIO.read(f2); } catch (Exception ignored) {}
        }
        return new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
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

    private static BufferedImage flipHorizontal(BufferedImage src) {
        if (src == null) return null;
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage res = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = res.createGraphics();
        g.drawImage(src, w, 0, -w, h, null);
        g.dispose();
        return res;
    }
}
