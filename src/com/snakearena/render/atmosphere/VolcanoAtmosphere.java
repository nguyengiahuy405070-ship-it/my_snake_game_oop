package com.snakearena.render.atmosphere;

import com.snakearena.core.Camera;
import com.snakearena.render.ParticleSystem;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;

/**
 * PHẦN 3 - Map 3 (Núi Lửa): TRO TÀN BAY + ÁNH SÁNG ĐỎ RỰC + CẢNH BÁO THIÊN THẠCH RƠI.
 *
 * - Tro xám rơi chậm (renderWorld) và tàn lửa phát sáng bốc lên (renderOverlay, luôn sáng kể cả ban đêm).
 * - Ánh sáng đỏ: viền màn hình đỏ cam "thở" theo nhịp nóng, kèm lớp tông cam mỏng.
 * - Thiên thạch: mỗi 5-9 giây chọn một điểm gần người chơi, vẽ vòng cảnh báo nhấp nháy nhanh dần
 *   trong WARN_TIME giây, thiên thạch lao xuống, nổ: rung màn hình + hạt lửa.
 *
 * LƯU Ý: thiên thạch hiện CHỈ LÀ HIỆU ỨNG HÌNH ẢNH (chưa gây sát thương).
 * Muốn gây sát thương: bàn với Người 2 (EnvironmentHazards) đọc vị trí qua getMeteorX/Y/isMeteorImpacting.
 */
public class VolcanoAtmosphere extends AtmosphereEffect {

    // ===== Thông số chỉnh nhanh =====
    private static final int EMBER_COUNT = 70;
    private static final int ASH_COUNT = 35;
    private static final double MARGIN = 60;
    private static final int MAX_METEORS = 2;
    public static final double WARN_TIME = 2.2;      // giây từ lúc hiện cảnh báo đến lúc va chạm
    private static final double FALL_TIME = 0.75;    // thiên thạch xuất hiện trong 0.75 giây cuối
    private static final double IMPACT_TIME = 0.6;   // thời gian vệt nổ
    public static final double METEOR_RADIUS = 70;   // bán kính vùng cảnh báo (px thế giới)

    private static final Color ASH = new Color(120, 113, 108);
    private static final Color EMBER_CORE = new Color(254, 240, 138);
    private static final Color HEAT_TINT = new Color(255, 90, 20);
    private static final Color WARN_RED = new Color(239, 68, 68);
    private static final Color WARN_FILL = new Color(220, 38, 38);
    private static final Color ROCK = new Color(41, 37, 36);
    private static final Color ROCK_RIM = new Color(251, 146, 60);
    private static final Color FLASH = new Color(253, 186, 116);
    private static final Color SHADOW = new Color(0, 0, 0);
    private static final Color[] TAIL = {
        new Color(254, 240, 138), new Color(253, 186, 116), new Color(249, 115, 22), new Color(220, 38, 38)
    };
    private static final BasicStroke RING_STROKE = new BasicStroke(3f);
    private static final BasicStroke THIN_STROKE = new BasicStroke(1.5f);
    private static final Font WARN_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 22);

    private static class Ember {
        double x, y, vy, phase, flickerSpeed, life, maxLife, size;
    }

    private static class Ash {
        double x, y, vy, phase;
    }

    private static class Meteor {
        double x, y, t;
        boolean active, exploded;
    }

    private final Ember[] embers = new Ember[EMBER_COUNT];
    private final Ash[] ashes = new Ash[ASH_COUNT];
    private final Meteor[] meteors = new Meteor[MAX_METEORS];
    private BufferedImage emberGlow;
    private BufferedImage edgeGlow;
    private int edgeW = -1, edgeH = -1;
    private double meteorTimer = 4.0;   // thiên thạch đầu tiên sau 4 giây
    private boolean initialized;

    @Override
    protected void onUpdate(double dt, Camera camera, int viewW, int viewH, ParticleSystem particles) {
        double camX = camera.getX(), camY = camera.getY();
        if (!initialized) init(camX, camY, viewW, viewH);

        double spanW = viewW + MARGIN * 2, spanH = viewH + MARGIN * 2;

        // 1. Tàn lửa bốc lên theo khí nóng
        for (Ember e : embers) {
            e.life -= dt;
            if (e.life <= 0) {
                respawnEmber(e, camX, camY, viewW, viewH);
                continue;
            }
            e.y += e.vy * dt;
            e.x += Math.sin(time * 1.8 + e.phase) * 22 * dt + 8 * dt;
            e.x = wrap(e.x, camX - spanW / 2, spanW);
            e.y = wrap(e.y, camY - spanH / 2, spanH);
        }

        // 2. Tro xám rơi lững lờ
        for (Ash a : ashes) {
            a.y += a.vy * dt;
            a.x += Math.sin(time * 0.9 + a.phase) * 12 * dt;
            a.x = wrap(a.x, camX - spanW / 2, spanW);
            a.y = wrap(a.y, camY - spanH / 2, spanH);
        }

        // 3. Hẹn giờ thiên thạch
        meteorTimer -= dt;
        if (meteorTimer <= 0) {
            spawnMeteor(camX, camY, viewW, viewH);
            meteorTimer = random(5, 9);
        }
        for (Meteor m : meteors) {
            if (!m.active) continue;
            m.t += dt;
            if (!m.exploded && m.t >= WARN_TIME) {
                m.exploded = true;
                camera.shake(14);
                if (particles != null) particles.spawnMeteorImpact(m.x, m.y);
            }
            if (m.t >= WARN_TIME + IMPACT_TIME) m.active = false;
        }
    }

    private void init(double camX, double camY, int viewW, int viewH) {
        emberGlow = makeRadialSprite(16, new Color(251, 146, 60, 200), new Color(234, 88, 12, 0));
        for (int i = 0; i < EMBER_COUNT; i++) {
            embers[i] = new Ember();
            respawnEmber(embers[i], camX, camY, viewW, viewH);
            embers[i].life = Math.random() * embers[i].maxLife;
        }
        for (int i = 0; i < ASH_COUNT; i++) {
            Ash a = new Ash();
            a.x = camX + random(-viewW / 2.0, viewW / 2.0);
            a.y = camY + random(-viewH / 2.0, viewH / 2.0);
            a.vy = random(10, 24);
            a.phase = random(0, Math.PI * 2);
            ashes[i] = a;
        }
        for (int i = 0; i < MAX_METEORS; i++) meteors[i] = new Meteor();
        initialized = true;
    }

    private void respawnEmber(Ember e, double camX, double camY, int viewW, int viewH) {
        e.x = camX + random(-viewW / 2.0 - MARGIN, viewW / 2.0 + MARGIN);
        e.y = camY + random(-viewH / 2.0 - MARGIN, viewH / 2.0 + MARGIN);
        e.vy = -random(25, 65);
        e.phase = random(0, Math.PI * 2);
        e.flickerSpeed = random(6, 14);
        e.maxLife = random(2.5, 5.0);
        e.life = e.maxLife;
        e.size = random(1.5, 3.2);
    }

    private void spawnMeteor(double camX, double camY, int viewW, int viewH) {
        for (Meteor m : meteors) {
            if (!m.active) {
                m.active = true;
                m.exploded = false;
                m.t = 0;
                // Rơi gần người chơi để luôn nhìn thấy cảnh báo
                m.x = camX + random(-viewW * 0.32, viewW * 0.32);
                m.y = camY + random(-viewH * 0.28, viewH * 0.28);
                return;
            }
        }
    }

    // ===== Truy vấn cho Người 2 / Người 4 nếu muốn thiên thạch gây sát thương =====

    public int getMeteorSlotCount() { return MAX_METEORS; }
    public double getMeteorX(int i) { return meteors[i].x; }
    public double getMeteorY(int i) { return meteors[i].y; }
    /** true đúng trong khoảng thời gian vụ nổ đang diễn ra ở ô i. */
    public boolean isMeteorImpacting(int i) {
        Meteor m = meteors[i];
        return m != null && m.active && m.exploded;
    }

    // ===== Vẽ =====

    @Override
    public void renderWorld(Graphics2D g, Camera camera, int viewW, int viewH) {
        if (!initialized) return;
        Point2D.Double off = screenOffset(camera);
        g.setColor(ASH);
        g.setComposite(alpha(0.55));
        for (Ash a : ashes) {
            int sx = (int) (a.x + off.x), sy = (int) (a.y + off.y);
            if (sx < -4 || sx > viewW + 4 || sy < -4 || sy > viewH + 4) continue;
            g.fillRect(sx, sy, 2, 2);
        }
    }

    @Override
    public void renderOverlay(Graphics2D g, Camera camera, int viewW, int viewH) {
        if (!initialized) return;
        Point2D.Double off = screenOffset(camera);

        // 1. Ánh sáng đỏ rực: tông cam mỏng + viền đỏ "thở"
        double heat = 0.6 + 0.25 * Math.sin(time * 1.4) + 0.15 * Math.sin(time * 5.3);
        g.setComposite(alpha(0.07 + 0.03 * heat));
        g.setColor(HEAT_TINT);
        g.fillRect(0, 0, viewW, viewH);
        ensureEdgeGlow(viewW, viewH);
        g.setComposite(alpha(0.55 + 0.35 * heat));
        g.drawImage(edgeGlow, 0, 0, null);

        // 2. Tàn lửa phát sáng
        for (Ember e : embers) {
            double sx = e.x + off.x, sy = e.y + off.y;
            if (sx < -10 || sx > viewW + 10 || sy < -10 || sy > viewH + 10) continue;
            double lifeFade = Math.min(1.0, Math.min(e.life / 0.8, (e.maxLife - e.life) / 0.4));
            double flicker = 0.65 + 0.35 * Math.sin(time * e.flickerSpeed + e.phase);
            double a = lifeFade * flicker;
            g.setComposite(alpha(a * 0.8));
            g.drawImage(emberGlow, (int) sx - 8, (int) sy - 8, null);
            g.setComposite(alpha(a));
            g.setColor(EMBER_CORE);
            int s = (int) Math.round(e.size);
            g.fillRect((int) sx - s / 2, (int) sy - s / 2, s, s);
        }

        // 3. Thiên thạch
        Object oldAA = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        for (Meteor m : meteors) {
            if (!m.active) continue;
            double sx = m.x + off.x, sy = m.y + off.y;
            if (!m.exploded) {
                drawWarning(g, sx, sy, m.t / WARN_TIME);
                if (m.t > WARN_TIME - FALL_TIME) {
                    drawFallingMeteor(g, sx, sy, (m.t - (WARN_TIME - FALL_TIME)) / FALL_TIME);
                }
            } else {
                drawImpact(g, sx, sy, (m.t - WARN_TIME) / IMPACT_TIME);
            }
        }
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, oldAA);
    }

    /** Vòng cảnh báo trên mặt đất: nhấp nháy nhanh dần, phần ruột đỏ lớn dần đến lúc va chạm. */
    private void drawWarning(Graphics2D g, double sx, double sy, double p) {
        int rx = (int) METEOR_RADIUS, ry = (int) (METEOR_RADIUS * 0.6);   // elip dẹt: trông như nằm trên đất
        double blinkSpeed = 6 + p * 18;                                     // càng gần va chạm càng nháy nhanh
        double blink = 0.5 + 0.5 * Math.sin(time * blinkSpeed);

        // Ruột đỏ nở dần từ tâm
        g.setComposite(alpha(0.18 + 0.22 * p));
        g.setColor(WARN_FILL);
        int fx = (int) (rx * p), fy = (int) (ry * p);
        g.fillOval((int) sx - fx, (int) sy - fy, fx * 2, fy * 2);

        // Viền ngoài nhấp nháy
        g.setComposite(alpha(0.45 + 0.5 * blink));
        g.setColor(WARN_RED);
        g.setStroke(RING_STROKE);
        g.drawOval((int) sx - rx, (int) sy - ry, rx * 2, ry * 2);
        g.setStroke(THIN_STROKE);
        g.drawLine((int) sx - rx / 3, (int) sy, (int) sx + rx / 3, (int) sy);
        g.drawLine((int) sx, (int) sy - ry / 3, (int) sx, (int) sy + ry / 3);

        // Dấu "!" phía trên
        g.setFont(WARN_FONT);
        g.drawString("!", (int) sx - 3, (int) sy - ry - 8);
    }

    /** Thiên thạch lao chéo từ trên phải xuống tâm vòng cảnh báo, kéo theo đuôi lửa. */
    private void drawFallingMeteor(Graphics2D g, double tx, double ty, double f) {
        double startDX = 260, startDY = -420;
        double hx = tx + startDX * (1 - f), hy = ty + startDY * (1 - f);

        // Bóng trên đất lớn dần khi thiên thạch đến gần
        g.setComposite(alpha(0.25 + 0.3 * f));
        g.setColor(SHADOW);
        int shw = (int) (14 + 26 * f), shh = (int) (shw * 0.5);
        g.fillOval((int) tx - shw, (int) ty - shh, shw * 2, shh * 2);

        // Đuôi lửa: các chấm nhỏ dần về phía sau
        for (int i = 10; i >= 1; i--) {
            double k = i / 10.0;
            double bx = hx + startDX * 0.18 * k, by = hy + startDY * 0.18 * k;
            int r = (int) (11 * (1 - k) + 2);
            g.setComposite(alpha(0.85 * (1 - k)));
            g.setColor(TAIL[Math.min(TAIL.length - 1, (int) (k * TAIL.length))]);
            g.fillOval((int) bx - r, (int) by - r, r * 2, r * 2);
        }

        // Đầu thiên thạch
        g.setComposite(alpha(1.0));
        g.setColor(ROCK_RIM);
        g.fillOval((int) hx - 11, (int) hy - 11, 22, 22);
        g.setColor(ROCK);
        g.fillOval((int) hx - 8, (int) hy - 8, 16, 16);
    }

    /** Vụ nổ: chớp sáng + sóng xung kích lan ra. */
    private void drawImpact(Graphics2D g, double sx, double sy, double t) {
        int rx = (int) (METEOR_RADIUS * (0.5 + t * 0.9)), ry = (int) (rx * 0.6);
        g.setComposite(alpha(0.7 * (1 - t)));
        g.setColor(FLASH);
        g.fillOval((int) sx - rx, (int) sy - ry, rx * 2, ry * 2);
        g.setComposite(alpha(0.9 * (1 - t)));
        g.setColor(TAIL[2]);
        g.setStroke(RING_STROKE);
        int rx2 = (int) (rx * 1.25), ry2 = (int) (ry * 1.25);
        g.drawOval((int) sx - rx2, (int) sy - ry2, rx2 * 2, ry2 * 2);
    }

    /** Ảnh viền đỏ: trong suốt ở giữa, đỏ cam đậm dần ra mép. Chỉ tạo lại khi đổi kích thước cửa sổ. */
    private void ensureEdgeGlow(int w, int h) {
        if (edgeGlow != null && edgeW == w && edgeH == h) return;
        edgeGlow = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = edgeGlow.createGraphics();
        float radius = (float) Math.hypot(w / 2.0, h / 2.0);
        g.setPaint(new RadialGradientPaint(w / 2f, h / 2f, radius,
                new float[]{0f, 0.55f, 0.85f, 1f},
                new Color[]{
                    new Color(255, 80, 0, 0),
                    new Color(255, 80, 0, 10),
                    new Color(234, 60, 12, 70),
                    new Color(185, 28, 28, 140)
                }));
        g.fillRect(0, 0, w, h);
        g.dispose();
        edgeW = w;
        edgeH = h;
    }
}
