package com.snakearena.render.atmosphere;

import com.snakearena.core.Camera;
import com.snakearena.render.ParticleSystem;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;

/**
 * PHẦN 3 - Map 2 (Biển): CỘT BONG BÓNG + ÁNH SÁNG NƯỚC LUNG LINH.
 *
 * Map 2 đã có sẵn (trong LayeredRenderer.renderAirLayer) tia nắng, bong bóng và phù du bám theo MÀN HÌNH.
 * Lớp này BỔ SUNG chứ không làm trùng:
 * - Khe bong bóng gắn vào BẢN ĐỒ: bong bóng sủi theo từng đợt, lớn dần khi nổi lên rồi vỡ thành vòng nhỏ.
 * - Ánh sáng nước: các đốm sáng lớn trôi chậm, nhấp nháy như nắng xuyên qua sóng,
 *   và dải sáng phía trên màn hình chập chờn theo nhịp sóng.
 */
public class OceanAtmosphere extends AtmosphereEffect {

    private static final int VENT_COUNT = 8;
    private static final int BUBBLE_POOL = 120;
    private static final int LIGHT_COUNT = 6;
    private static final double VENT_MARGIN = 120;
    private static final double POP_TIME = 0.18;

    private static final Color POP_COLOR = new Color(224, 242, 254);
    private static final BasicStroke POP_STROKE = new BasicStroke(1.2f);

    /** Khe đáy biển sủi bong bóng (tọa độ thế giới). */
    private static class Vent {
        double x, y, timer, burstLeft;
    }

    private static class Bubble {
        double x, y, vy, phase, life, maxLife, popTimer;
        boolean active;
    }

    private static class LightPatch {
        double x, y, size, phase, speed;
    }

    private final Vent[] vents = new Vent[VENT_COUNT];
    private final Bubble[] bubbles = new Bubble[BUBBLE_POOL];
    private final LightPatch[] lights = new LightPatch[LIGHT_COUNT];
    private final BufferedImage[] bubbleSprites = new BufferedImage[5];
    private BufferedImage lightSprite;
    private GradientPaint topLight;
    private int topLightH = -1;
    private boolean initialized;

    @Override
    protected void onUpdate(double dt, Camera camera, int viewW, int viewH, ParticleSystem particles) {
        double camX = camera.getX(), camY = camera.getY();
        if (!initialized) init(camX, camY, viewW, viewH);

        // 1. Khe bong bóng: giữ quanh camera, đến giờ thì phun một đợt 3-7 bong bóng
        double spanW = viewW + VENT_MARGIN * 2, spanH = viewH + VENT_MARGIN * 2;
        for (Vent v : vents) {
            v.x = wrap(v.x, camX - spanW / 2, spanW);
            v.y = wrap(v.y, camY - spanH / 2, spanH);
            v.timer -= dt;
            if (v.timer <= 0) {
                if (v.burstLeft <= 0) v.burstLeft = 3 + (int) (Math.random() * 5);
                spawnBubble(v.x + random(-6, 6), v.y);
                v.burstLeft--;
                v.timer = (v.burstLeft > 0) ? random(0.08, 0.18) : random(1.2, 3.0);   // nghỉ giữa các đợt
            }
        }

        // 2. Bong bóng nổi lên, lắc nhẹ, rồi vỡ
        for (Bubble b : bubbles) {
            if (!b.active) continue;
            if (b.life > 0) {
                b.life -= dt;
                b.y += b.vy * dt;
                b.x += Math.sin(time * 4.0 + b.phase) * 14 * dt;
                if (b.life <= 0) b.popTimer = POP_TIME;
            } else {
                b.popTimer -= dt;
                if (b.popTimer <= 0) b.active = false;
            }
        }

        // 3. Đốm sáng trôi chậm theo màn hình (cảm giác nắng trên mặt nước)
        for (LightPatch p : lights) {
            p.x += p.speed * dt;
            if (p.x - p.size > viewW) p.x = -p.size;
        }
    }

    private void init(double camX, double camY, int viewW, int viewH) {
        for (int i = 0; i < 5; i++) bubbleSprites[i] = makeBubbleSprite(3 + i * 2);
        lightSprite = makeRadialSprite(256, new Color(186, 230, 253, 150), new Color(186, 230, 253, 0));
        for (int i = 0; i < VENT_COUNT; i++) {
            Vent v = new Vent();
            v.x = camX + random(-viewW / 2.0, viewW / 2.0);
            v.y = camY + random(-viewH / 2.0, viewH / 2.0);
            v.timer = random(0, 2);
            vents[i] = v;
        }
        for (int i = 0; i < BUBBLE_POOL; i++) bubbles[i] = new Bubble();
        for (int i = 0; i < LIGHT_COUNT; i++) {
            LightPatch p = new LightPatch();
            p.x = random(0, viewW);
            p.y = random(0, viewH);
            p.size = random(220, 380);
            p.phase = random(0, Math.PI * 2);
            p.speed = random(6, 16);
            lights[i] = p;
        }
        initialized = true;
    }

    private void spawnBubble(double x, double y) {
        for (Bubble b : bubbles) {
            if (!b.active) {
                b.active = true;
                b.x = x;
                b.y = y;
                b.vy = -random(35, 70);
                b.phase = random(0, Math.PI * 2);
                b.maxLife = random(1.6, 2.8);
                b.life = b.maxLife;
                b.popTimer = 0;
                return;
            }
        }
        // Hết chỗ trong pool thì bỏ qua (không tạo object mới)
    }

    @Override
    public void renderWorld(Graphics2D g, Camera camera, int viewW, int viewH) {
        if (!initialized) return;

        // 1. Ánh sáng nước: đốm sáng lớn nhấp nháy
        for (LightPatch p : lights) {
            double flicker = 0.5 + 0.3 * Math.sin(time * 1.1 + p.phase) + 0.2 * Math.sin(time * 2.7 + p.phase * 2);
            g.setComposite(alpha(0.20 * flicker));
            double sy = p.y + Math.sin(time * 0.4 + p.phase) * 30;
            g.drawImage(lightSprite, (int) (p.x - p.size / 2), (int) (sy - p.size / 2), (int) p.size, (int) p.size, null);
        }

        // 2. Dải sáng phía trên: nắng xuyên mặt nước, chập chờn theo nhịp sóng
        int bandH = viewH / 3;
        if (topLight == null || topLightH != bandH) {
            topLight = new GradientPaint(0, 0, new Color(224, 242, 254, 120), 0, bandH, new Color(224, 242, 254, 0));
            topLightH = bandH;
        }
        double wave = 0.55 + 0.25 * Math.sin(time * 1.6) + 0.2 * Math.sin(time * 3.9 + 1.0);
        g.setComposite(alpha(0.45 * wave));
        g.setPaint(topLight);
        g.fillRect(0, 0, viewW, bandH);

        // 3. Cột bong bóng gắn với bản đồ
        Point2D.Double off = screenOffset(camera);
        g.setStroke(POP_STROKE);
        for (Bubble b : bubbles) {
            if (!b.active) continue;
            double sx = b.x + off.x, sy = b.y + off.y;
            if (sx < -12 || sx > viewW + 12 || sy < -12 || sy > viewH + 12) continue;

            if (b.life > 0) {
                double grow = 1.0 - b.life / b.maxLife;               // 0 -> 1: lớn dần khi nổi lên
                int idx = Math.min(4, (int) (grow * 5));
                BufferedImage spr = bubbleSprites[idx];
                double fadeIn = Math.min(1.0, (b.maxLife - b.life) / 0.25);
                g.setComposite(alpha(0.85 * fadeIn));
                g.drawImage(spr, (int) (sx - spr.getWidth() / 2.0), (int) (sy - spr.getHeight() / 2.0), null);
            } else {
                // Vỡ: vòng tròn nở rộng và mờ đi
                double t = 1.0 - b.popTimer / POP_TIME;
                int r = (int) (5 + t * 6);
                g.setComposite(alpha(0.8 * (1.0 - t)));
                g.setColor(POP_COLOR);
                g.drawOval((int) sx - r, (int) sy - r, r * 2, r * 2);
            }
        }
    }

    /** Bong bóng: viền xanh nhạt, ruột gần trong suốt, một chấm sáng phản chiếu. */
    private static BufferedImage makeBubbleSprite(int d) {
        BufferedImage img = new BufferedImage(d + 2, d + 2, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(186, 230, 253, 50));
        g.fillOval(1, 1, d, d);
        g.setColor(new Color(224, 242, 254, 220));
        g.drawOval(1, 1, d - 1, d - 1);
        g.setColor(Color.WHITE);
        int h = Math.max(1, d / 4);
        g.fillOval(1 + d / 4, 1 + d / 5, h, h);
        g.dispose();
        return img;
    }
}
