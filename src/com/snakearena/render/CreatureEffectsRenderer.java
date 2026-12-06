package com.snakearena.render;

import com.snakearena.core.Camera;
import com.snakearena.core.Config;
import com.snakearena.entity.AISnake;
import com.snakearena.entity.Boss;
import com.snakearena.entity.Eagle;
import com.snakearena.entity.SnakeSegment;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Hiệu ứng báo đòn (telegraph) cho Boss Đại Dương và hiển thị biến thể Rắn Dung Nham (Màn 3).
 */
public final class CreatureEffectsRenderer {
    private static final Color OCTO_TELEGRAPH_FILL = new Color(244, 63, 94, 55);
    private static final Color OCTO_TELEGRAPH_RING = new Color(244, 63, 94, 195);
    private static final Color SWAMP_TELEGRAPH_FILL = new Color(56, 189, 248, 55);
    private static final Color SWAMP_TELEGRAPH_RING = new Color(56, 189, 248, 200);
    private static final Stroke STROKE_TELE = new BasicStroke(2.2f);
    private static final Stroke STROKE_AIM = new BasicStroke(3.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

    private static final Color VOLCANO_SNAKE_OUTLINE = new Color(28, 12, 8);
    private static final Color VOLCANO_SNAKE_BODY = new Color(68, 24, 18);
    private static final Color VOLCANO_SNAKE_STRIPE = new Color(249, 115, 22);
    private static final Color VOLCANO_SNAKE_CORE = new Color(253, 186, 116);

    private static final Color SEAGULL_SHADOW = new Color(7, 36, 56, 75);
    private static final Color SEAGULL_SWOOP_LINE = new Color(224, 242, 254, 175);
    private static final Color SEAGULL_RIPPLE = new Color(186, 230, 253, 170);
    private static final Stroke SEAGULL_RIPPLE_STROKE = new BasicStroke(2.2f);
    private static final Color FALLBACK_WING_BACK = new Color(148, 163, 184);
    private static final Color FALLBACK_WING_INNER = new Color(241, 245, 249);
    private static final Color FALLBACK_WING_TIP = new Color(30, 41, 59);
    private static final Color FALLBACK_BEAK = new Color(250, 204, 21);
    private static final int[] fbWxL = new int[5], fbWyL = new int[5], fbWxR = new int[5], fbWyR = new int[5];

    private static final Color VOID_SHADOW = new Color(10, 6, 18, 95);
    private static final Color VOID_TAIL_OUTLINE = new Color(20, 8, 36);
    private static final Color VOID_TAIL_BODY = new Color(46, 16, 84);
    private static final Color VOID_TAIL_ENRAGED = new Color(92, 24, 118);
    private static final Color VOID_SPINE_EMBER = new Color(249, 115, 22);
    private static final Color VOID_ULT_HALO = new Color(168, 85, 247, 95);
    private static final Color VOID_ULT_RING = new Color(250, 204, 21, 195);
    private static final Stroke VOID_ULT_STROKE = new BasicStroke(3.0f);

    private CreatureEffectsRenderer() {}

    public static void drawOceanBossTelegraph(Graphics2D g, double cx, double cy, Boss boss) {
        if (boss == null) return;
        Stroke oldStroke = g.getStroke();

        if (boss.isOceanWindup()) {
            double p = boss.getOceanWindupProgress();
            boolean isOcto = (boss.getType() == Boss.Type.OCTOPUS);
            Color fill = isOcto ? OCTO_TELEGRAPH_FILL : SWAMP_TELEGRAPH_FILL;
            Color ring = isOcto ? OCTO_TELEGRAPH_RING : SWAMP_TELEGRAPH_RING;

            int outerR = (int) Math.round(78.0 - p * 34.0);
            g.setColor(fill);
            g.fillOval((int) Math.round(cx - outerR), (int) Math.round(cy - outerR), outerR * 2, outerR * 2);

            g.setColor(ring);
            g.setStroke(STROKE_TELE);
            g.drawOval((int) Math.round(cx - outerR), (int) Math.round(cy - outerR), outerR * 2, outerR * 2);

            // Đường ngắm hướng tung chiêu
            double aimLen = 110.0 + p * 120.0;
            int tx = (int) Math.round(cx + Math.cos(boss.getAngle()) * aimLen);
            int ty = (int) Math.round(cy + Math.sin(boss.getAngle()) * aimLen);
            g.setStroke(STROKE_AIM);
            g.drawLine((int) Math.round(cx), (int) Math.round(cy), tx, ty);
        } else if (boss.isOceanSurging()) {
            // Vệt sóng lao của Hải Long Cự Thần
            g.setColor(SWAMP_TELEGRAPH_RING);
            g.setStroke(STROKE_AIM);
            double backX = cx - Math.cos(boss.getAngle()) * 42.0;
            double backY = cy - Math.sin(boss.getAngle()) * 42.0;
            g.drawOval((int) Math.round(backX - 28), (int) Math.round(backY - 28), 56, 56);
        }

        g.setStroke(oldStroke);
    }

    public static void drawVolcanoAISnake(Graphics2D g, Camera camera, AISnake snake) {
        if (snake == null || !snake.isAlive()) return;
        List<SnakeSegment> segs = snake.getSegments();
        if (segs == null || segs.isEmpty()) return;

        boolean isHunter = (snake.getRole() == AISnake.Role.HUNTER);
        Color bodyCol = isHunter ? VOLCANO_SNAKE_BODY : new Color(55, 42, 38);
        Color accentCol = isHunter ? VOLCANO_SNAKE_STRIPE : new Color(234, 179, 8);

        // Vẽ thân từ đuôi lên đầu
        for (int i = segs.size() - 1; i >= 1; i--) {
            SnakeSegment seg = segs.get(i);
            Point2D.Double sp = camera.worldToScreen(seg.x, seg.y);
            double taper = Math.max(0.45, 1.0 - (i / (double) segs.size()) * 0.55);
            int r = (int) Math.round(10.0 * taper);

            g.setColor(VOLCANO_SNAKE_OUTLINE);
            g.fillOval((int) Math.round(sp.x - r - 1), (int) Math.round(sp.y - r - 1), (r + 1) * 2, (r + 1) * 2);
            g.setColor(bodyCol);
            g.fillOval((int) Math.round(sp.x - r), (int) Math.round(sp.y - r), r * 2, r * 2);

            if (i % 2 == 0) {
                g.setColor(accentCol);
                int ir = Math.max(2, r / 2);
                g.fillOval((int) Math.round(sp.x - ir), (int) Math.round(sp.y - ir), ir * 2, ir * 2);
            }
        }

        // Đầu rắn dung nham
        Point2D.Double hp = camera.worldToScreen(snake.getX(), snake.getY());
        AffineTransform old = g.getTransform();
        g.translate(hp.x, hp.y);
        g.rotate(snake.getAngle());

        g.setColor(VOLCANO_SNAKE_OUTLINE);
        g.fillOval(-12, -10, 24, 20);
        g.setColor(bodyCol);
        g.fillOval(-10, -8, 20, 16);

        // Hoa văn vảy lửa trên trán
        g.setColor(accentCol);
        g.fillPolygon(new int[]{-4, 4, -2}, new int[]{-5, 0, 5}, 3);

        // Mắt dung nham phát sáng
        g.setColor(VOLCANO_SNAKE_CORE);
        g.fillOval(3, -6, 5, 4);
        g.fillOval(3, 2, 5, 4);
        g.setColor(Color.BLACK);
        g.fillRect(5, -5, 2, 2);
        g.fillRect(5, 3, 2, 2);

        g.setTransform(old);

        // Thanh máu & Nhãn
        int barW = 42;
        int barH = 4;
        int bx = (int) Math.round(hp.x - barW * 0.5);
        int by = (int) Math.round(hp.y - 24);
        g.setColor(new Color(15, 23, 42, 200));
        g.fillRoundRect(bx - 1, by - 1, barW + 2, barH + 2, 3, 3);
        double hpRatio = Math.max(0.0, Math.min(1.0, (double) snake.getHealth() / Math.max(1, snake.getMaxHealth())));
        g.setColor(new Color(249, 115, 22));
        g.fillRoundRect(bx, by, (int) Math.round(barW * hpRatio), barH, 2, 2);

        g.setFont(LayeredRenderer.FONT_SMALL_BOLD);
        String title = isHunter ? "RẮN DUNG NHAM [SĂN]" : "RẮN DUNG NHAM";
        int tw = g.getFontMetrics().stringWidth(title);
        g.setColor(Color.BLACK);
        g.drawString(title, (int) Math.round(hp.x - tw * 0.5 + 1), by - 3);
        g.setColor(VOLCANO_SNAKE_CORE);
        g.drawString(title, (int) Math.round(hp.x - tw * 0.5), by - 4);
    }

    /**
     * Vẽ Hải Âu săn mồi Map 2 (OceanStage) bằng sprite sheet SeagullAnimations (Zero-GC),
     * kèm bóng mờ trên mặt biển, vệt gió bổ nhào, gợn sóng khi chạm nước và fallback đa giác nếu thiếu ảnh.
     */
    public static void drawSeagull(Graphics2D g, Camera camera, Eagle seagull, double animTime) {
        if (seagull == null || !seagull.isAlive() || camera == null) return;

        // 1. Bóng mờ trên mặt biển co giãn theo độ cao
        Point2D.Double groundScr = camera.worldToScreen(seagull.getGroundX(), seagull.getGroundY());
        double altNorm = Math.max(0.0, Math.min(1.0, seagull.getAltitude() / 360.0));
        int shW = (int) Math.round(36 + (1.0 - altNorm) * 44);
        int shH = (int) Math.round(14 + (1.0 - altNorm) * 18);
        g.setColor(SEAGULL_SHADOW);
        g.fillOval((int) Math.round(groundScr.x - shW * 0.5), (int) Math.round(groundScr.y - shH * 0.5), shW, shH);

        // Hiệu ứng gợn sóng nước khi Hải Âu chạm mặt biển
        if ((seagull.getState() == Eagle.State.SWOOP || seagull.getState() == Eagle.State.ASCEND)
                && seagull.getAltitude() < 42.0) {
            Stroke oldS = g.getStroke();
            g.setStroke(SEAGULL_RIPPLE_STROKE);
            g.setColor(SEAGULL_RIPPLE);
            int ripR = (int) Math.round(30 + (42.0 - seagull.getAltitude()) * 0.9);
            g.drawOval((int) Math.round(groundScr.x - ripR), (int) Math.round(groundScr.y - ripR * 0.45),
                    ripR * 2, (int) Math.round(ripR * 0.9));
            g.setStroke(oldS);
        }

        Point2D.Double screen = camera.worldToScreen(seagull.getX(), seagull.getY());
        boolean facingRight = seagull.isFacingRight();

        BufferedImage frame = null;
        if (SeagullAnimations.isAvailable()) {
            switch (seagull.getState()) {
                case TELEGRAPH -> {
                    if (seagull.isLocked()) {
                        frame = SeagullAnimations.getHoverLockFrame(facingRight);
                    } else if (Math.abs(seagull.getVx()) < 28.0 && Math.sin(seagull.getWingTimer() * 2.0) > 0.35) {
                        frame = SeagullAnimations.getGlideFrame(facingRight);
                    } else {
                        int fIdx = (int) (seagull.getWingTimer() * 8.0);
                        frame = SeagullAnimations.getFlapFrame(fIdx, facingRight);
                    }
                }
                case SWOOP -> {
                    frame = (seagull.getAltitude() > 35.0)
                            ? SeagullAnimations.getDiveFrame(facingRight)
                            : SeagullAnimations.getStrikeFrame(facingRight);
                }
                case ASCEND -> frame = SeagullAnimations.getAscendFrame(facingRight);
            }
        }

        AffineTransform old = g.getTransform();
        g.translate(screen.x, screen.y);
        double altFactor = Math.max(0.0, Math.min(1.0, 1.0 - (seagull.getAltitude() / 360.0)));
        double scale = Config.Ecosystem.EAGLE_SKY_SCALE
                + altFactor * (Config.Ecosystem.EAGLE_STRIKE_SCALE - Config.Ecosystem.EAGLE_SKY_SCALE);
        g.rotate(seagull.getBankAngle());
        g.scale(scale, scale);

        if (frame != null) {
            if (seagull.getState() == Eagle.State.SWOOP) {
                g.setColor(SEAGULL_SWOOP_LINE);
                int sx = facingRight ? -26 : 26;
                int ex = facingRight ? -52 : 52;
                g.drawLine(sx, -16, ex, -32);
                g.drawLine(sx, 14, ex, 0);
            }
            g.drawImage(frame, -frame.getWidth() / 2, -frame.getHeight() / 2, null);
        } else {
            drawSeagullPolygonFallback(g, seagull, animTime);
        }

        g.setTransform(old);
    }

    private static void drawSeagullPolygonFallback(Graphics2D g, Eagle seagull, double animTime) {
        double wingFlap = Math.sin(animTime * 8.0) * 8.0;
        if (seagull.getState() == Eagle.State.SWOOP) {
            g.setColor(SEAGULL_SWOOP_LINE);
            g.drawLine(-25, -12, -45, -18);
            g.drawLine(-25, 12, -45, 18);
        }
        fbWxL[0] = -4; fbWxL[1] = -14; fbWxL[2] = -30; fbWxL[3] = -18; fbWxL[4] = 4;
        fbWyL[0] = -4; fbWyL[1] = (int) (-22 + wingFlap); fbWyL[2] = (int) (-34 + wingFlap * 1.3); fbWyL[3] = (int) (-16 + wingFlap * 0.8); fbWyL[4] = -4;
        g.setColor(FALLBACK_WING_BACK);
        g.fillPolygon(fbWxL, fbWyL, 5);
        g.setColor(FALLBACK_WING_TIP);
        g.fillOval(-31, (int) (-35 + wingFlap * 1.3), 8, 8);

        fbWxR[0] = -4; fbWxR[1] = -14; fbWxR[2] = -30; fbWxR[3] = -18; fbWxR[4] = 4;
        fbWyR[0] = 4; fbWyR[1] = (int) (22 - wingFlap); fbWyR[2] = (int) (34 - wingFlap * 1.3); fbWyR[3] = (int) (16 - wingFlap * 0.8); fbWyR[4] = 4;
        g.setColor(FALLBACK_WING_BACK);
        g.fillPolygon(fbWxR, fbWyR, 5);
        g.setColor(FALLBACK_WING_TIP);
        g.fillOval(-31, (int) (27 - wingFlap * 1.3), 8, 8);

        g.setColor(FALLBACK_WING_INNER);
        g.fillOval(-17, -7, 36, 14);
        g.setColor(FALLBACK_BEAK);
        g.fillPolygon(new int[]{18, 30, 18}, new int[]{-3, 0, 3}, 3);
    }

    /**
     * Vẽ Boss Màn 3 (VOID_DRAGON) bằng sprite sheet 16-bit VoidDragonAnimations (Zero-GC),
     * kèm bóng đổ lớn dưới thân/cánh/đuôi, nhịp đập cánh bay lơ lửng, hào quang Ulti Mưa Thiên Thạch
     * và fallback hình khối nếu thiếu ảnh.
     */
    public static void drawVoidDragon(Graphics2D g, Camera camera, Boss boss, double animTime) {
        if (boss == null || !boss.isAlive() || camera == null) return;

        boolean enraged = boss.getHealth() <= boss.getMaxHealth() * 0.5;
        Boss.SnakeBossState sState = boss.getSnakeState();
        boolean recovering = boss.isRecovering() && boss.getStunTimer() <= 0.0;
        double wingBeat = (!recovering && boss.getStunTimer() <= 0.0)
                ? Math.sin(animTime * 7.5) * 6.0
                : Math.sin(animTime * 4.0) * 1.5;
        double shadowOffY = 16.0 + Math.max(0.0, wingBeat * 0.7);

        // 1. Bóng đổ lớn dưới các đốt đuôi & cánh trên mặt đất núi lửa
        List<SnakeSegment> segments = boss.getSegments();
        g.setColor(VOID_SHADOW);
        if (segments != null && !segments.isEmpty()) {
            for (int i = segments.size() - 1; i >= 1; i--) {
                SnakeSegment seg = segments.get(i);
                Point2D.Double sp = camera.worldToScreen(seg.x, seg.y);
                double taper = Math.max(0.42, 1.0 - (i / (double) segments.size()) * 0.58);
                int sw = (int) Math.round(28.0 * taper);
                int sh = (int) Math.round(16.0 * taper);
                g.fillOval((int) Math.round(sp.x - sw * 0.5), (int) Math.round(sp.y + shadowOffY - sh * 0.5), sw, sh);
            }
        }
        Point2D.Double hScreen = camera.worldToScreen(boss.getX(), boss.getY());
        g.fillOval((int) Math.round(hScreen.x - 64), (int) Math.round(hScreen.y + shadowOffY - 22), 128, 44);

        // 2. Đuôi & thân Rồng uốn lượn với gai lưng phát sáng
        if (segments != null && segments.size() >= 2) {
            for (int i = segments.size() - 1; i >= 1; i--) {
                SnakeSegment seg = segments.get(i);
                Point2D.Double sp = camera.worldToScreen(seg.x, seg.y);
                double taper = Math.max(0.45, 1.0 - (i / (double) segments.size()) * 0.55);
                int r = (int) Math.round(13.0 * taper);
                double sy = sp.y - wingBeat * 0.35 * taper;
                g.setColor(VOID_TAIL_OUTLINE);
                g.fillOval((int) Math.round(sp.x - r - 2), (int) Math.round(sy - r - 2), (r + 2) * 2, (r + 2) * 2);
                g.setColor(enraged ? VOID_TAIL_ENRAGED : VOID_TAIL_BODY);
                g.fillOval((int) Math.round(sp.x - r), (int) Math.round(sy - r), r * 2, r * 2);
                if (i % 2 == 0) {
                    g.setColor(VOID_SPINE_EMBER);
                    int er = Math.max(2, r / 2);
                    g.fillOval((int) Math.round(sp.x - er), (int) Math.round(sy - er), er * 2, er * 2);
                }
            }
        }

        // 3. Hào quang Ulti khổng lồ khi triệu hồi Mưa Thiên Thạch hoặc nổi điên
        double drawY = hScreen.y - wingBeat;
        if (sState == Boss.SnakeBossState.ROAR_WINDUP && boss.getSnakeSkillType() == Boss.SnakeSkillType.METEOR_RAIN) {
            double pulse = 0.5 + 0.5 * Math.sin(animTime * 14.0);
            int auraR = (int) Math.round(68 + pulse * 22);
            g.setColor(VOID_ULT_HALO);
            g.fillOval((int) Math.round(hScreen.x - auraR), (int) Math.round(drawY - auraR), auraR * 2, auraR * 2);
            Stroke oldS = g.getStroke();
            g.setStroke(VOID_ULT_STROKE);
            g.setColor(VOID_ULT_RING);
            g.drawOval((int) Math.round(hScreen.x - auraR), (int) Math.round(drawY - auraR), auraR * 2, auraR * 2);
            g.setStroke(oldS);
        } else if (enraged) {
            g.setColor(VOID_ULT_HALO);
            g.fillOval((int) Math.round(hScreen.x - 54), (int) Math.round(drawY - 54), 108, 108);
        }

        // 4. Chọn khung hình sprite 16-bit theo trạng thái
        BufferedImage sprite = VoidDragonAnimations.getCurrentFrame(boss);
        if (sprite != null) {
            boolean facingRight = Math.cos(boss.getAngle()) >= 0.0;
            if (!recovering && boss.getStunTimer() <= 0.0 && sState == Boss.SnakeBossState.CHASE) {
                int fIdx = (int) (animTime * 8.0);
                sprite = boss.isCharging()
                        ? VoidDragonAnimations.getCrawlFrame(fIdx, facingRight)
                        : VoidDragonAnimations.getFlyingFrame(fIdx, facingRight);
            }
            AffineTransform old = g.getTransform();
            g.translate(hScreen.x, drawY);
            double tilt = Math.max(-0.22, Math.min(0.22, Math.sin(boss.getAngle()) * 0.16));
            g.rotate(tilt);
            g.drawImage(sprite, -sprite.getWidth() / 2, -sprite.getHeight() / 2, null);
            g.setTransform(old);
        } else {
            // Fallback hình khối nếu thiếu void_dragon_sheet.png
            AffineTransform old = g.getTransform();
            g.translate(hScreen.x, drawY);
            g.rotate(boss.getAngle());
            g.setColor(VOID_TAIL_OUTLINE);
            g.fillOval(-26, -20, 52, 40);
            g.setColor(VOID_TAIL_BODY);
            g.fillOval(-24, -18, 48, 36);
            g.setColor(VOID_SPINE_EMBER);
            g.fillOval(8, -12, 8, 7);
            g.fillOval(8, 5, 8, 7);
            g.setTransform(old);
        }
    }
}
