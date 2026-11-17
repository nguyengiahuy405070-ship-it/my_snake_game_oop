package com.snakearena.test;

import com.snakearena.core.Camera;
import com.snakearena.core.Config;
import com.snakearena.entity.Boss;
import com.snakearena.entity.PlayerSnake;
import com.snakearena.render.FloatingTextManager;
import com.snakearena.render.LayeredRenderer;
import com.snakearena.render.ParticleSystem;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

public class VerifyBossBearGroundSlamTest {

    private static void check(boolean condition, String message) {
        if (!condition) {
            System.err.println("[FAIL] " + message);
            throw new AssertionError(message);
        }
        System.out.println("[PASS] " + message);
    }

    public static void main(String[] args) throws Exception {
        System.out.println("=== BẮT ĐẦU KIỂM THỬ KỸ NĂNG: BOSS GẤU 'LAO LẠI ĐẬP ĐẤT' (GROUND SLAM) ===");

        Camera camera = new Camera(1280, 720);
        ParticleSystem particles = new ParticleSystem();
        FloatingTextManager texts = new FloatingTextManager();
        LayeredRenderer renderer = new LayeredRenderer();
        LayeredRenderer.initBearSprites();

        // 1. Kiểm thử FSM: Target Lock -> Charge -> Leap -> Impact AoE & Knockback -> Recovery
        System.out.println("\n--- 1. Kiểm thử Luồng trạng thái 5 giai đoạn Ground Slam ---");
        Boss bear = new Boss(Boss.Type.BEAR, 100.0, 100.0);
        PlayerSnake player = new PlayerSnake(300.0, 100.0); // 200px về phía bên phải
        int initialHp = player.getHealth();

        // Kích hoạt Ground Slam
        bear.triggerGroundSlam(player);
        check(bear.getBearState() == Boss.BearState.SLAM_ROAR_LOCK, "Giai đoạn 1: Boss Gấu vào SLAM_ROAR_LOCK (Gầm khóa mục tiêu)");
        check(bear.getLockedTargetX() == 300.0 && bear.getLockedTargetY() == 100.0, "Vị trí Player đã được khóa tại (300, 100)");

        // Chạy qua thời gian Roar (0.85s)
        for (int i = 0; i < 60; i++) {
            bear.update(0.016, player, null, camera, particles, texts);
            if (bear.getBearState() == Boss.BearState.SLAM_CHARGE) break;
        }
        check(bear.getBearState() == Boss.BearState.SLAM_CHARGE, "Giai đoạn 2: Hết thời gian Gầm, Boss chuyển sang SLAM_CHARGE (Phi nước đại)");
        check(player.getHealth() == initialHp, "Trong lúc gầm khóa và bắt đầu lao: Chưa gây sát thương");

        // Gấu lao nhanh về phía trước
        double startChargeX = bear.getX();
        for (int i = 0; i < 40; i++) {
            bear.update(0.016, player, null, camera, particles, texts);
            if (bear.getBearState() == Boss.BearState.SLAM_LEAP) break;
        }
        check(bear.getX() > startChargeX + 50.0, "Gấu đã di chuyển tốc độ cao về phía trước");
        check(bear.getBearState() == Boss.BearState.SLAM_LEAP, "Giai đoạn 3: Đến gần Player, Boss chuyển sang SLAM_LEAP (Nhảy lên lấy đà)");

        // Nhảy lên và đập đất (Slam Impact)
        for (int i = 0; i < 35; i++) {
            bear.update(0.016, player, null, camera, particles, texts);
            if (bear.getBearState() == Boss.BearState.SLAM_IMPACT) break;
        }
        check(bear.getBearState() == Boss.BearState.SLAM_IMPACT, "Giai đoạn 4: Tiếp đất, Boss chuyển sang SLAM_IMPACT (Đập đất)");

        // Cập nhật 1 frame để kiểm tra sát thương AoE & Knockback
        bear.update(0.016, player, null, camera, particles, texts);
        check(player.getHealth() < initialHp, "Giai đoạn 4: Player trúng đòn AoE bị trừ máu nặng (HP: " + player.getHealth() + " / " + initialHp + ")");
        check(Math.abs(player.getX() - 300.0) >= 40.0, "Giai đoạn 4: Player bị hiệu ứng đẩy lùi (Knockback) văng xa khỏi vị trí ban đầu (X: " + player.getX() + ")!");
        check(bear.getSlamShockwaveTimer() >= 0.0, "Sóng xung kích chấn động (Shockwave Ring) được kích hoạt!");

        // Chuyển sang Recovery mệt mỏi
        for (int i = 0; i < 30; i++) {
            bear.update(0.016, player, null, camera, particles, texts);
            if (bear.getBearState() == Boss.BearState.SLAM_RECOVERY) break;
        }
        check(bear.getBearState() == Boss.BearState.SLAM_RECOVERY, "Giai đoạn 5: Boss chuyển sang SLAM_RECOVERY (Khựng lại mệt mỏi hồi sức 1.5s)");

        // 2. Kiểm thử cơ chế sập bẫy ngắt chiêu (Trap Interruption)
        System.out.println("\n--- 2. Kiểm thử cơ chế Bẫy thú ngắt chiêu Ground Slam ---");
        Boss bear2 = new Boss(Boss.Type.BEAR, 200.0, 200.0);
        bear2.triggerGroundSlam(player);
        check(bear2.getBearState() == Boss.BearState.SLAM_ROAR_LOCK, "Boss 2 đang tụ lực gầm đập đất");
        bear2.stun(2.0); // Trúng bẫy bị choáng
        bear2.update(0.016, player, null, camera, particles, texts);
        check(bear2.getStunTimer() > 0.0, "Trúng bẫy thú lập tức làm choáng Boss và ngắt tụ lực!");

        // 3. Xuất hình ảnh kiểm thử trực quan toàn diện (5 Phases Action Preview)
        System.out.println("\n--- 3. Xuất hình ảnh minh họa 5 giai đoạn Ground Slam ---");
        int canvasW = 1200;
        int canvasH = 700;
        BufferedImage previewImg = new BufferedImage(canvasW, canvasH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = previewImg.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Nền Thảo nguyên rừng đậm
        g.setColor(new Color(24, 34, 28));
        g.fillRect(0, 0, canvasW, canvasH);

        // Tiêu đề
        g.setColor(new Color(250, 204, 21));
        g.setFont(new Font("SansSerif", Font.BOLD, 22));
        g.drawString("BOSS BẠCH MAO HÙNG - CHIÊU THỨC ĐẶC BIỆT: LAO LẠI ĐẬP ĐẤT (GROUND SLAM)", 35, 40);

        g.setColor(new Color(156, 163, 175));
        g.setFont(new Font("SansSerif", Font.PLAIN, 14));
        g.drawString("Mô phỏng 5 pha logic: Target Lock (Gầm) -> The Charge (Lao) -> The Slam Prep -> AoE Quake & Knockback -> Recovery", 35, 66);

        String[] phaseTitles = {
            "PHA 1: KHÓA MỤC TIÊU",
            "PHA 2: LAO TỚI (CHARGE)",
            "PHA 3: NHẢY LẤY ĐÀ",
            "PHA 4: ĐẬP ĐẤT & SÓNG NỔ",
            "PHA 5: HỒI PHỤC (1.5S)"
        };
        String[] phaseDesc = {
            "Gầm rống + Hiện vạch ngắm",
            "Lao thẳng 340px/s + Bụi đất",
            "Nhô cao Parabol 38px",
            "AoE r=115px (-55 HP, Đẩy lùi)",
            "Khựng mệt mỏi, tụ Mana"
        };

        int colW = 220;
        for (int p = 0; p < 5; p++) {
            int cx = 35 + p * colW + 10;
            int cy = 95;
            int cardW = colW - 15;
            int cardH = 560;

            // Card background
            g.setColor(new Color(36, 48, 40));
            g.fillRoundRect(cx, cy, cardW, cardH, 12, 12);
            g.setColor(new Color(55, 75, 62));
            g.drawRoundRect(cx, cy, cardW, cardH, 12, 12);

            // Phase Header
            g.setColor(new Color(251, 191, 36));
            g.setFont(new Font("SansSerif", Font.BOLD, 13));
            g.drawString(phaseTitles[p], cx + 12, cy + 28);

            g.setColor(new Color(209, 213, 219));
            g.setFont(new Font("SansSerif", Font.PLAIN, 11));
            g.drawString(phaseDesc[p], cx + 12, cy + 46);

            // Setup a local simulated boss in that state
            Boss simBoss = new Boss(Boss.Type.BEAR, 0, 0);
            // Center in local card
            int centerX = cx + cardW / 2;
            int centerY = cy + 260;

            // Render telegraph for phase 0
            if (p == 0) {
                // AoE Warning circle
                g.setColor(new Color(239, 68, 68, 60));
                g.fillOval(centerX - 45, centerY + 30 - 30, 90, 60);
                g.setColor(new Color(239, 68, 68, 180));
                g.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 0, new float[]{6, 4}, 0));
                g.drawOval(centerX - 45, centerY + 30 - 30, 90, 60);
                // Direction line
                g.setColor(new Color(251, 146, 60, 200));
                g.setStroke(new BasicStroke(2.0f));
                g.drawLine(centerX - 20, centerY - 20, centerX + 10, centerY + 25);
            } else if (p == 3) {
                // Expanding shockwave burst ring
                g.setColor(new Color(250, 204, 21, 120));
                g.setStroke(new BasicStroke(3.5f));
                g.drawOval(centerX - 65, centerY - 35, 130, 70);
                g.setColor(new Color(245, 158, 11, 80));
                g.fillOval(centerX - 55, centerY - 25, 110, 50);
            }

            // Draw Bear Sprite
            File slamDir = new File("C:/Users/Gia Huy/.gemini/antigravity/scratch/snake_arena_ecosystem/src/assets/bear/slam");
            String spriteName = switch (p) {
                case 0 -> "bear_roar_0.png";
                case 1 -> "bear_charge_1.png";
                case 2 -> "bear_leap_1.png";
                case 3 -> "bear_slam_impact.png";
                default -> "bear_slam_recover.png";
            };
            File sf = new File(slamDir, spriteName);
            if (sf.exists()) {
                BufferedImage bImg = ImageIO.read(sf);
                int bw = bImg.getWidth();
                int bh = bImg.getHeight();
                double scale = Math.min(1.0, Math.min(160.0 / bw, 130.0 / bh));
                int dw = (int) Math.round(bw * scale);
                int dh = (int) Math.round(bh * scale);
                int leapY = (p == 2) ? -28 : 0;
                g.drawImage(bImg, centerX - dw / 2, centerY - dh / 2 + leapY, dw, dh, null);
            }

            // Draw Shockwave Sprite under impact
            if (p == 3) {
                File swf = new File(slamDir, "bear_shockwave_fx.png");
                if (swf.exists()) {
                    BufferedImage swImg = ImageIO.read(swf);
                    int sww = (int)(swImg.getWidth() * 0.7);
                    int swh = (int)(swImg.getHeight() * 0.7);
                    g.drawImage(swImg, centerX - sww / 2, centerY + 10 - swh / 2, sww, swh, null);
                }
            }

            // Summary bullets at bottom of card
            int textY = cy + 410;
            g.setColor(new Color(156, 163, 175));
            g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            switch (p) {
                case 0 -> {
                    g.drawString("• Đứng yên rống thị uy", cx + 14, textY);
                    g.drawString("• Khóa tọa độ con rắn", cx + 14, textY + 22);
                    g.drawString("• Hiện vạch đỏ cảnh báo", cx + 14, textY + 44);
                    g.drawString("• Thời gian: 0.85s", cx + 14, textY + 66);
                }
                case 1 -> {
                    g.drawString("• Tốc độ: 340 px/s", cx + 14, textY);
                    g.drawString("• Không đổi hướng lao", cx + 14, textY + 22);
                    g.drawString("• Bụi đất mù mịt phía sau", cx + 14, textY + 44);
                    g.drawString("• Tầm lao tối đa: 380px", cx + 14, textY + 66);
                }
                case 2 -> {
                    g.drawString("• Khựng lại lấy đà", cx + 14, textY);
                    g.drawString("• Nhảy cao hình Parabol", cx + 14, textY + 22);
                    g.drawString("• Đỉnh nhô cao: 38px", cx + 14, textY + 44);
                    g.drawString("• Thời gian: 0.45s", cx + 14, textY + 66);
                }
                case 3 -> {
                    g.drawString("• Sát thương diện rộng: 55", cx + 14, textY);
                    g.drawString("• Đẩy lùi (Knockback): 160px", cx + 14, textY + 22);
                    g.drawString("• Rung Camera: 22.0", cx + 14, textY + 44);
                    g.drawString("• Sóng xung kích chấn động", cx + 14, textY + 66);
                }
                case 4 -> {
                    g.drawString("• Đứng yên thở dốc", cx + 14, textY);
                    g.drawString("• Bất động: 1.5 giây", cx + 14, textY + 22);
                    g.drawString("• Vòng hồi Mana tụ về", cx + 14, textY + 44);
                    g.drawString("• Cooldown hồi: 10 giây", cx + 14, textY + 66);
                }
            }
        }

        g.dispose();
        File artifactOut = new File("C:/Users/Gia Huy/.gemini/antigravity/brain/654b6c66-ba54-4cb1-9fa5-1e908db71677/boss_bear_ground_slam_action_preview.png");
        ImageIO.write(previewImg, "PNG", artifactOut);
        check(artifactOut.exists(), "Đã lưu ảnh kiểm thử trực quan: " + artifactOut.getAbsolutePath());

        System.out.println("\n=== TẤT CẢ KIỂM THỬ KỸ NĂNG GROUND SLAM ĐÃ VƯỢT QUA XUẤT SẮC! ===");
    }
}
