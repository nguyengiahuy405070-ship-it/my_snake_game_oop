package com.snakearena.render.atmosphere;

import com.snakearena.core.Camera;
import com.snakearena.render.ParticleSystem;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;

/**
 * PHẦN 3 - Map 3 (Núi Lửa): TRO TÀN BAY + ÁNH SÁNG ĐỎ RỰC.
 *
 * - Tro xám rơi chậm (renderWorld) và tàn lửa phát sáng bốc lên (renderOverlay, luôn sáng kể cả ban đêm).
 * - Ánh sáng đỏ: viền màn hình đỏ cam "thở" theo nhịp nóng, kèm lớp tông cam mỏng.
 */
public class VolcanoAtmosphere extends AtmosphereEffect {

    // ===== Thông số chỉnh nhanh =====
    private static final int EMBER_COUNT = 70;
    private static final int ASH_COUNT = 35;
    private static final double MARGIN = 60;

    private static final Color ASH = new Color(120, 113, 108);
    private static final Color EMBER_CORE = new Color(254, 240, 138);
    private static final Color HEAT_TINT = new Color(255, 90, 20);

    private static class Ember {
        double x, y, vy, phase, flickerSpeed, life, maxLife, size;
    }

    private static class Ash {
        double x, y, vy, phase;
    }

    private final Ember[] embers = new Ember[EMBER_COUNT];
    private final Ash[] ashes = new Ash[ASH_COUNT];
    private BufferedImage emberGlow;
    private BufferedImage edgeGlow;
    private int edgeW = -1, edgeH = -1;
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
