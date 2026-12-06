package com.snakearena.render;

import com.snakearena.core.Camera;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * ParticleSystem quản lý các hạt hiệu ứng thế giới thực:
 * Lấp lánh khi ăn mồi, bọt nước khi bơi, bụi khi sprint, tia lửa khi sập bẫy, hào quang tiến hóa.
 */
public class ParticleSystem {
    private static class Particle {
        double x, y;
        double vx, vy;
        Color color;
        double life;
        double maxLife;
        int size;

        Particle(double x, double y, double vx, double vy, Color color, double duration, int size) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.color = color;
            this.maxLife = duration;
            this.life = duration;
            this.size = size;
        }

        boolean update(double dt) {
            x += vx * dt;
            y += vy * dt;
            life -= dt;
            return life <= 0;
        }

        void render(Graphics2D g, Camera camera) {
            Point2D.Double screen = camera.worldToScreen(x, y);
            float alpha = (float) Math.max(0.0, Math.min(1.0, life / maxLife));
            Color c = new Color(color.getRed(), color.getGreen(), color.getBlue(), (int) (alpha * 255));
            g.setColor(c);
            g.fillRect((int) screen.x - size / 2, (int) screen.y - size / 2, size, size);
        }
    }

    private final List<Particle> particles = new ArrayList<>();
    private final List<Particle> pool = new ArrayList<>();
    private static final Color DUST_COLOR = new Color(195, 175, 140, 180);

    private void spawnPooled(double x, double y, double vx, double vy, Color color, double duration, int size) {
        Particle p;
        if (!pool.isEmpty()) {
            p = pool.remove(pool.size() - 1);
            p.x = x;
            p.y = y;
            p.vx = vx;
            p.vy = vy;
            p.color = color;
            p.maxLife = duration;
            p.life = duration;
            p.size = size;
        } else {
            p = new Particle(x, y, vx, vy, color, duration, size);
        }
        particles.add(p);
    }

    public void spawnRabbitLandingDust(double wx, double wy) {
        for (int i = 0; i < 3; i++) {
            double angle = Math.random() * Math.PI * 2.0;
            double speed = 10.0 + Math.random() * 15.0;
            double vx = Math.cos(angle) * speed;
            double vy = Math.sin(angle) * speed - 6.0;
            double duration = 0.22 + Math.random() * 0.12;
            int size = (i == 0) ? 3 : 2;
            spawnPooled(wx, wy, vx, vy, DUST_COLOR, duration, size);
        }
    }

    public void spawnFrogWaterSplash(double wx, double wy, double angle) {
        // Sinh bọt nước và gợn nước phía sau chân ếch khi đạp nước
        double rearAngle = angle + Math.PI;
        for (int i = 0; i < 5; i++) {
            double a = rearAngle + (Math.random() - 0.5) * 0.8;
            double spd = 20.0 + Math.random() * 30.0;
            double vx = Math.cos(a) * spd;
            double vy = Math.sin(a) * spd;
            Color col = (Math.random() < 0.5) ? new Color(186, 230, 253, 200) : new Color(255, 255, 255, 220);
            spawnPooled(wx, wy, vx, vy, col, 0.35 + Math.random() * 0.25, 2 + (int)(Math.random() * 3));
        }
    }

    public void spawnWaterSplashRing(double wx, double wy) {
        // Hiệu ứng té nước (Splash Effect) tại Take-off và Landing của ếch
        for (int i = 0; i < 10; i++) {
            double angle = (i * (Math.PI * 2.0 / 10.0)) + (Math.random() - 0.5) * 0.3;
            double speed = 25.0 + Math.random() * 35.0;
            double vx = Math.cos(angle) * speed;
            double vy = Math.sin(angle) * speed * 0.6 - 15.0;
            double duration = 0.35 + Math.random() * 0.20;
            int size = (i % 2 == 0) ? 3 : 2;
            Color col = (Math.random() < 0.6) ? new Color(186, 230, 253, 220) : new Color(255, 255, 255, 240);
            spawnPooled(wx, wy, vx, vy, col, duration, size);
        }
    }

    public void update(double dt) {
        Iterator<Particle> it = particles.iterator();
        while (it.hasNext()) {
            Particle p = it.next();
            if (p.update(dt)) {
                it.remove();
                if (pool.size() < 128) {
                    pool.add(p);
                }
            }
        }
    }

    public void render(Graphics2D g, Camera camera) {
        int size = particles.size();
        for (int i = 0; i < size; i++) {
            if (i >= particles.size()) break;
            Particle p = particles.get(i);
            if (p != null && camera.isVisible(p.x, p.y, 32)) {
                p.render(g, camera);
            }
        }
    }

    public int getParticleCount() {
        return particles.size();
    }

    public void spawnEat(double wx, double wy, Color color) {
        for (int i = 0; i < 14; i++) {
            double angle = Math.random() * Math.PI * 2;
            double speed = 30.0 + Math.random() * 60.0;
            double vx = Math.cos(angle) * speed;
            double vy = Math.sin(angle) * speed;
            double life = 0.4 + Math.random() * 0.4;
            particles.add(new Particle(wx, wy, vx, vy, color, life, 3));
        }
    }

    public void spawnSprintTrail(double wx, double wy, boolean inWater) {
        Color col = inWater ? new Color(186, 230, 253, 180) : new Color(250, 204, 21, 180);
        double vx = (Math.random() - 0.5) * 20.0;
        double vy = (Math.random() - 0.5) * 20.0;
        particles.add(new Particle(wx, wy, vx, vy, col, 0.4, 3));
    }

    public void spawnDashTrail(double wx, double wy) {
        for (int i = 0; i < 6; i++) {
            double vx = (Math.random() - 0.5) * 40.0;
            double vy = (Math.random() - 0.5) * 40.0;
            particles.add(new Particle(wx, wy, vx, vy, new Color(34, 211, 238), 0.5, 4));
        }
    }

    public void spawnWaterBubble(double wx, double wy) {
        double vx = (Math.random() - 0.5) * 10.0;
        double vy = (Math.random() - 0.5) * 10.0;
        particles.add(new Particle(wx, wy, vx, vy, new Color(147, 197, 253, 160), 0.6, 2));
    }

    public void spawnTrapSparks(double wx, double wy) {
        for (int i = 0; i < 16; i++) {
            double angle = Math.random() * Math.PI * 2;
            double speed = 40.0 + Math.random() * 80.0;
            particles.add(new Particle(wx, wy, Math.cos(angle) * speed, Math.sin(angle) * speed, new Color(248, 113, 113), 0.5, 3));
        }
    }

    public void spawnEvolutionAura(double wx, double wy, Color color) {
        for (int i = 0; i < 24; i++) {
            double angle = Math.random() * Math.PI * 2;
            double speed = 20.0 + Math.random() * 60.0;
            particles.add(new Particle(wx, wy, Math.cos(angle) * speed, Math.sin(angle) * speed, color, 0.8, 4));
        }
    }

    public void spawnPoisonBubble(double wx, double wy) {
        double vx = (Math.random() - 0.5) * 16.0;
        double vy = (Math.random() - 0.5) * 16.0;
        particles.add(new Particle(wx, wy, vx, vy, new Color(74, 222, 128, 200), 0.45, 3));
    }

    public void spawnPoisonSplash(double wx, double wy) {
        for (int i = 0; i < 18; i++) {
            double angle = Math.random() * Math.PI * 2;
            double speed = 35.0 + Math.random() * 85.0;
            particles.add(new Particle(wx, wy, Math.cos(angle) * speed, Math.sin(angle) * speed,
                    new Color(34, 197, 94), 0.6, 4));
        }
    }

    public void spawnShockwaveRing(double wx, double wy) {
        for (int i = 0; i < 32; i++) {
            double angle = i * (Math.PI * 2.0 / 32.0);
            double speed = 140.0 + Math.random() * 50.0;
            particles.add(new Particle(wx, wy, Math.cos(angle) * speed, Math.sin(angle) * speed,
                    new Color(250, 204, 21), 0.5, 4));
        }
    }

    /**
     * Sinh hiệu ứng đất đá chấn động khi Boss Gấu dậm đất (Ground Slam)
     */
    public void spawnGroundSlamDebris(double wx, double wy) {
        Color[] debrisColors = {
            new Color(139, 90, 43),   // Nâu đất
            new Color(180, 130, 70),  // Cát vàng đất
            new Color(80, 50, 25),    // Đá vụn sẫm
            new Color(251, 191, 36),  // Tia chấn động vàng
            new Color(245, 158, 11)   // Bụi đất nóng
        };
        for (int i = 0; i < 42; i++) {
            double angle = Math.random() * Math.PI * 2;
            double speed = 75.0 + Math.random() * 220.0;
            Color col = debrisColors[(int) (Math.random() * debrisColors.length)];
            int size = 3 + (int) (Math.random() * 6);
            double life = 0.55 + Math.random() * 0.45;
            particles.add(new Particle(wx, wy, Math.cos(angle) * speed, Math.sin(angle) * speed, col, life, size));
        }
    }

    /**
     * Sinh chùm hạt lửa và tro tàn khi thiên thạch va chạm mặt đất.
     */
    public void spawnMeteorExplosion(double wx, double wy) {
        Color[] fireColors = {
            new Color(254, 240, 138), // #fef08a
            new Color(251, 146, 60),  // #fb923c
            new Color(249, 115, 22),  // #f97316
            new Color(239, 68, 68),   // #ef4444
            new Color(63, 63, 70)     // #3f3f46
        };
        for (int i = 0; i < 32; i++) {
            double angle = Math.random() * Math.PI * 2.0;
            double speed = 55.0 + Math.random() * 195.0;
            Color col = fireColors[(int) (Math.random() * fireColors.length)];
            int size = 3 + (int) (Math.random() * 4);
            double life = 0.35 + Math.random() * 0.40;
            spawnPooled(wx, wy, Math.cos(angle) * speed, Math.sin(angle) * speed, col, life, size);
        }
    }

    /**
     * Sinh 1-2 tàn lửa nhỏ bay lên từ hố cháy thiên thạch hoặc tinh linh lửa.
     */
    public void spawnMeteorEmber(double wx, double wy) {
        int count = 1 + (int) (Math.random() * 2);
        for (int i = 0; i < count; i++) {
            double vx = (Math.random() - 0.5) * 26.0;
            double vy = -18.0 - Math.random() * 26.0;
            Color col = (Math.random() < 0.5) ? new Color(251, 146, 60) : new Color(250, 204, 21);
            int size = 2 + (int) (Math.random() * 2);
            double life = 0.30 + Math.random() * 0.25;
            spawnPooled(wx, wy, vx, vy, col, life, size);
        }
    }
    // === PHAN 3: HIEU UNG ===
    private static final Color[] METEOR_COLORS = {
            new Color(254, 240, 138), new Color(251, 146, 60), new Color(234, 88, 12),
            new Color(185, 28, 28), new Color(68, 64, 60), new Color(41, 37, 36)
    };

    /** Vụ nổ thiên thạch (Map 3): lửa văng tròn + đá vụn tối màu. */
    public void spawnMeteorImpact(double wx, double wy) {
        for (int i = 0; i < 40; i++) {
            double angle = Math.random() * Math.PI * 2;
            double speed = 60.0 + Math.random() * 200.0;
            Color col = METEOR_COLORS[(int) (Math.random() * METEOR_COLORS.length)];
            int size = 3 + (int) (Math.random() * 5);
            spawnPooled(wx, wy, Math.cos(angle) * speed, Math.sin(angle) * speed * 0.6,
                    col, 0.45 + Math.random() * 0.5, size);
        }
    }
    public void clear() {
        particles.clear();
    }
}
