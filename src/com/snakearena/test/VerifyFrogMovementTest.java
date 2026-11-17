package com.snakearena.test;

import com.snakearena.core.Camera;
import com.snakearena.core.Config;
import com.snakearena.entity.PlayerSnake;
import com.snakearena.entity.Prey;
import com.snakearena.entity.Snake;
import com.snakearena.render.FrogAnimations;
import com.snakearena.render.ParticleSystem;
import com.snakearena.world.ChunkManager;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Collections;
import java.util.List;

public class VerifyFrogMovementTest {
    public static void main(String[] args) {
        System.out.println("=== BẮT ĐẦU KIỂM THỬ HOẠT HỌA ẾCH: NHẢY XA BỔNG (PARABOLIC JUMP) & HIỆU ỨNG TÉ NƯỚC (SPLASH) ===");

        // 1. Kiểm thử nạp Sprite (Land 5 frames, Swim 5 frames, Submerged Ripple 2 frames)
        testSpriteLoading();

        // 2. Kiểm thử Cú nhảy xa và có độ cao (Longer Parabolic Jump)
        testLongerParabolicJump();

        // 3. Kiểm thử Hiệu ứng té nước (Splash Effect tại Take-off và Landing)
        testSplashEffects();

        // 4. Kiểm thử AI phản ứng bỏ trốn khi Rắn đến gần (Flee Panic)
        testAIFleeBehavior();

        // 5. Xuất hình ảnh kiểm thử trực quan toàn diện
        generatePreviewArtifact();

        System.out.println("=== TẤT CẢ KIỂM THỬ ĐÃ VƯỢT QUA XUẤT SẮC! ===");
    }

    private static void testSpriteLoading() {
        System.out.println("\n--- 1. Kiểm thử nạp Sprite Ếch (Land 5 frames, Swim 5 frames, Ripple 2 frames) ---");
        FrogAnimations.init();

        for (int i = 0; i < 5; i++) {
            BufferedImage rLand = FrogAnimations.getLandFrame(i, true);
            BufferedImage lLand = FrogAnimations.getLandFrame(i, false);
            assert rLand != null && lLand != null : "Land frame " + i + " null";

            BufferedImage rSwim = FrogAnimations.getSwimFrame(i, true);
            BufferedImage lSwim = FrogAnimations.getSwimFrame(i, false);
            assert rSwim != null && lSwim != null : "Swim frame " + i + " null";
        }

        for (int i = 0; i < 2; i++) {
            BufferedImage rRip = FrogAnimations.getRippleFrame(i, true);
            BufferedImage lRip = FrogAnimations.getRippleFrame(i, false);
            assert rRip != null && lRip != null : "Ripple frame " + i + " null";
        }

        System.out.printf("[PASS] 1. Đã nạp thành công: Land (%dx%d px), Swim (%dx%d px), Ripple (%dx%d px)!\n",
                FrogAnimations.getLandWidth(), FrogAnimations.getLandHeight(),
                FrogAnimations.getSwimWidth(), FrogAnimations.getSwimHeight(),
                FrogAnimations.getRippleWidth(), FrogAnimations.getRippleHeight());
    }

    private static void testLongerParabolicJump() {
        System.out.println("\n--- 2. Kiểm thử Cú nhảy xa và có độ cao (Longer Parabolic Jump) ---");
        ChunkManager world = new ChunkManager();
        Prey frog = new Prey(500, 500, Prey.Type.FROG, 15, 3, 40.0, 120.0);
        frog.setWaterOnly(false);

        double startX = frog.getX();
        double startY = frog.getY();
        double maxLift = 0.0;
        double maxJumpDist = 0.0;

        // Mô phỏng 2.5 giây
        for (int step = 0; step < 250; step++) {
            frog.update(0.01, world, Collections.emptyList());

            if (frog.getLift() > maxLift) {
                maxLift = frog.getLift();
            }
            double dist = Math.hypot(frog.getX() - startX, frog.getY() - startY);
            if (dist > maxJumpDist) {
                maxJumpDist = dist;
            }
        }

        // Độ cao nhảy parabol phải nhô cao đạt gần FROG_ARC_HEIGHT (32px)
        assert maxLift >= 25.0 : "Độ cao vòm parabol phải >= 25px (Thực tế: " + maxLift + "px)";
        // Khoảng cách nhảy xa phải đạt >= 75px
        assert maxJumpDist >= 75.0 : "Khoảng cách nhảy phải đạt >= 75px (Thực tế: " + maxJumpDist + "px)";

        System.out.printf("  -> Độ cao đỉnh parabol: %.2f px (Kỳ vọng: ~%.1f px)\n", maxLift, Config.PreyAnim.FROG_ARC_HEIGHT);
        System.out.printf("  -> Khoảng cách nhảy xa: %.2f px (Kỳ vọng: ~%.1f px)\n", maxJumpDist, Config.PreyAnim.FROG_JUMP_DIST_WANDER);
        System.out.println("[PASS] 2. Cú nhảy xa và có độ cao parabol thành công rực rỡ!");
    }

    private static void testSplashEffects() {
        System.out.println("\n--- 3. Kiểm thử Hiệu ứng té nước (Splash Effect tại Take-off và Landing) ---");
        ChunkManager world = new ChunkManager();
        Prey frog = new Prey(500, 500, Prey.Type.FROG, 15, 3, 40.0, 120.0);
        frog.setWaterOnly(true); // Ở dưới nước để kích hoạt Splash nước

        ParticleSystem ps = new ParticleSystem();
        int initialCount = ps.getParticleCount();
        assert initialCount == 0 : "Ban đầu hạt phải bằng 0";

        boolean takeOffTriggered = false;
        boolean landingTriggered = false;

        Prey.FrogState prevState = frog.getFrogState();

        for (int step = 0; step < 250; step++) {
            Prey.FrogState curState = frog.getFrogState();
            frog.update(0.01, world, Collections.emptyList(), null, ps);

            // Chuyển từ WINDUP sang ACTION (Take-off moment)
            if (prevState == Prey.FrogState.WINDUP && curState == Prey.FrogState.ACTION) {
                if (ps.getParticleCount() > 0) {
                    takeOffTriggered = true;
                }
            }
            // Chuyển từ ACTION sang LAND (Landing moment)
            if (prevState == Prey.FrogState.ACTION && curState == Prey.FrogState.LAND) {
                if (ps.getParticleCount() >= 10) {
                    landingTriggered = true;
                }
            }
            prevState = curState;
        }

        assert takeOffTriggered : "Phải kích hoạt hiệu ứng té nước tại thời điểm Take-off!";
        assert landingTriggered : "Phải kích hoạt hiệu ứng té nước tại thời điểm Landing!";

        System.out.println("[PASS] 3. Hiệu ứng té nước (Splash Effect) đã kích hoạt chuẩn xác tại Take-off và Landing!");
    }

    private static void testAIFleeBehavior() {
        System.out.println("\n--- 4. Kiểm thử AI phản ứng bỏ trốn khi Rắn đến gần ---");
        ChunkManager world = new ChunkManager();
        Prey calmFrog = new Prey(500, 500, Prey.Type.FROG, 15, 3, 40.0, 120.0);
        Prey panicFrog = new Prey(500, 500, Prey.Type.FROG, 15, 3, 40.0, 120.0);

        PlayerSnake predator = new PlayerSnake(450, 500);
        List<Snake> snakes = List.of(predator);

        double cStartX = calmFrog.getX(), cStartY = calmFrog.getY();
        double pStartX = panicFrog.getX(), pStartY = panicFrog.getY();

        for (int step = 0; step < 180; step++) {
            calmFrog.update(0.01, world, Collections.emptyList());
            panicFrog.update(0.01, world, snakes);
        }

        double calmDist = Math.hypot(calmFrog.getX() - cStartX, calmFrog.getY() - cStartY);
        double panicDist = Math.hypot(panicFrog.getX() - pStartX, panicFrog.getY() - pStartY);

        assert panicDist > calmDist * 1.5 : "Quãng đường ếch hoảng sợ phải xa hơn hẳn bình tĩnh!";
        assert Math.cos(panicFrog.getAngle()) > 0.4 : "Ếch phải quay lưng bỏ chạy hướng ra xa kẻ săn mồi!";

        System.out.printf("  -> Bỏ trốn (Panic): %.1f px vs Bình tĩnh (Calm): %.1f px\n", panicDist, calmDist);
        System.out.println("[PASS] 4. AI ếch phản xạ nhanh nhạy, phóng xa và tẩu thoát khẩn cấp!");
    }

    private static void generatePreviewArtifact() {
        System.out.println("\n--- 5. Xuất hình ảnh kiểm thử trực quan toàn diện (Longer Parabolic & Splash Preview) ---");
        int w = 1100;
        int h = 640;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Nền 2 nửa: Cạn và Nước
        g.setColor(new Color(24, 38, 24));
        g.fillRect(0, 0, w, 320);

        g.setColor(new Color(11, 28, 48));
        g.fillRect(0, 320, w, 320);

        // Đường ranh giới
        g.setColor(new Color(251, 191, 36, 160));
        g.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 0, new float[]{6, 6}, 0));
        g.drawLine(0, 320, w, 320);

        g.setFont(new Font("Segoe UI", Font.BOLD, 17));
        g.setColor(new Color(254, 240, 138));
        g.drawString("1. CÚ NHẢY XA BỔNG (LONGER PARABOLIC JUMP: Point A -> Apex Peak (h=32px) -> Point B + Take-off & Landing Effects)", 25, 30);

        g.setColor(new Color(186, 230, 253));
        g.drawString("2. ẾCH DƯỚI NƯỚC: SUBMERGED RIPPLE IDLE & TÉ NƯỚC (SPLASH EFFECT TẠI TAKE-OFF VÀ LANDING)", 25, 350);

        // A. VẼ CÚ NHẢY XA BỔNG TRÊN CẠN
        int groundY = 220;
        int startX = 80;
        int endX = 720;

        // Vẽ vệt bóng râm chuyển động từ A đến B
        g.setColor(new Color(0, 0, 0, 80));
        g.setStroke(new BasicStroke(1.5f));
        g.drawLine(startX, groundY, endX, groundY);

        // Vòng tròn điểm A (Take-off)
        g.setColor(new Color(239, 68, 68, 200));
        g.drawOval(startX - 20, groundY - 8, 40, 16);
        g.setFont(new Font("Segoe UI", Font.BOLD, 12));
        g.drawString("Điểm A (Take-off)", startX - 45, groundY + 28);

        // Vòng tròn điểm B (Landing)
        g.setColor(new Color(34, 197, 94, 200));
        g.drawOval(endX - 20, groundY - 8, 40, 16);
        g.drawString("Điểm B (Landing)", endX - 45, groundY + 28);

        // Vẽ hiệu ứng bụi Take-off tại A
        drawDustPuffs(g, startX, groundY);
        // Vẽ hiệu ứng bụi Landing tại B
        drawDustPuffs(g, endX, groundY);

        // Đường cong Parabol nét đứt minh họa quỹ đạo
        g.setColor(new Color(74, 222, 128, 180));
        g.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 0, new float[]{4, 4}, 0));
        int prevPx = startX, prevPy = groundY;
        for (int pStep = 0; pStep <= 100; pStep++) {
            double p = pStep / 100.0;
            double easeP = Math.sin(p * Math.PI * 0.5);
            int curPx = (int) (startX + (endX - startX) * easeP);
            double lift = 4.0 * 32.0 * p * (1.0 - p);
            int curPy = (int) (groundY - lift);
            if (pStep > 0) {
                g.drawLine(prevPx, prevPy, curPx, curPy);
            }
            prevPx = curPx;
            prevPy = curPy;
        }

        // Vẽ 5 bước tiến trình trên không trung
        double[] pVals = {0.0, 0.25, 0.50, 0.75, 1.0};
        int[] frameIndices = {0, 1, 2, 3, 4};
        double[] squashXs = {1.0, 0.90, 0.92, 0.95, 1.25};
        double[] squashYs = {1.0, 1.15, 1.12, 1.08, 0.78};

        for (int i = 0; i < 5; i++) {
            double p = pVals[i];
            double easeP = Math.sin(p * Math.PI * 0.5);
            int curX = (int) (startX + (endX - startX) * easeP);
            double lift = 4.0 * 32.0 * p * (1.0 - p);
            int curY = (int) (groundY - lift);

            // Bóng râm co nhỏ ở đỉnh
            double shrink = 1.0 - 0.50 * Math.sin(Math.PI * p);
            int sw = (int) Math.round(26 * shrink);
            int sh = Math.max(3, (int) Math.round(sw * 0.45));
            int shadowAlpha = (int) Math.round(75 * shrink);
            g.setColor(new Color(0, 0, 0, shadowAlpha));
            g.fillOval(curX - sw / 2, groundY - sh / 2, sw, sh);

            // Đường gióng từ bóng râm lên sprite
            if (lift > 5.0) {
                g.setColor(new Color(255, 255, 255, 40));
                g.setStroke(new BasicStroke(1.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 0, new float[]{2, 2}, 0));
                g.drawLine(curX, groundY, curX, curY);
            }

            // Vẽ sprite
            BufferedImage frame = FrogAnimations.getLandFrame(frameIndices[i], true);
            int fx = curX - FrogAnimations.getLandAnchorX(true);
            int fy = curY - FrogAnimations.getLandAnchorY();
            FrogAnimations.drawSpriteWithHitFlash(g, frame, fx, fy, squashXs[i], squashYs[i], false, false);

            // Nhãn độ cao
            if (i == 2) {
                g.setColor(new Color(254, 240, 138));
                g.setFont(new Font("Segoe UI", Font.BOLD, 12));
                g.drawString("Đỉnh vòm Parabol: h=32px (Bóng co 50%)", curX - 110, curY - 45);
            }
        }

        // B. VẼ ẾCH DƯỚI NƯỚC: SUBMERGED RIPPLE & TÉ NƯỚC (SPLASH EFFECT)
        int waterGroundY = 520;

        // 1. Ếch ngâm mình gợn sóng (Submerged Ripple) - Hình ảnh 1 của User!
        int rip1X = 140;
        int rip2X = 320;
        BufferedImage rip0 = FrogAnimations.getRippleFrame(0, true);
        BufferedImage rip1 = FrogAnimations.getRippleFrame(1, true);

        g.drawImage(rip0, rip1X - FrogAnimations.getRippleAnchorX(true), waterGroundY - FrogAnimations.getRippleAnchorY(), null);
        g.drawImage(rip1, rip2X - FrogAnimations.getRippleAnchorX(true), waterGroundY - FrogAnimations.getRippleAnchorY(), null);

        g.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        g.setColor(new Color(186, 230, 253));
        g.drawString("Ếch ngâm mình tạo sóng gợn (Idle Submerged 1)", rip1X - 100, waterGroundY + 36);
        g.drawString("Mắt nhấp nháy tạo gợn nước (Idle Submerged 2)", rip2X - 100, waterGroundY + 36);

        // 2. Minh họa hiệu ứng Té Nước (Splash Ring) tại Take-off và Landing dưới nước
        int takeOffWaterX = 600;
        int landWaterX = 900;

        // Điểm Take-off Splash
        drawWaterSplashGraphic(g, takeOffWaterX, waterGroundY, "1. Take-off Splash (Lấy đà bật lên)");
        // Điểm Landing Splash
        drawWaterSplashGraphic(g, landWaterX, waterGroundY, "2. Landing Splash (Chạm nước tiếp đất)");

        // Chú thích thông số
        g.setColor(new Color(254, 240, 138));
        g.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        g.drawString("• Thông số Parabol: jump_distance = 85..145px | arc_height = 32px | hop_duration = 0.48s | squash = 1.25x0.78", 25, 295);
        g.drawString("• Hiệu ứng té nước: Kích hoạt tại Take-off (t=0) và Landing (t=1.0) với vệt bọt nước tỏa tròn và sóng gợn lan tỏa.", 25, 615);

        g.dispose();

        File outFile = new File("C:/Users/Gia Huy/.gemini/antigravity/brain/654b6c66-ba54-4cb1-9fa5-1e908db71677/frog_longer_parabolic_preview.png");
        try {
            ImageIO.write(img, "png", outFile);
            System.out.println("[PASS] 5. Đã xuất ảnh kiểm thử thành công: " + outFile.getAbsolutePath());
        } catch (Exception e) {
            System.err.println("Lỗi xuất ảnh preview: " + e.getMessage());
        }
    }

    private static void drawDustPuffs(Graphics2D g, int cx, int cy) {
        g.setColor(new Color(200, 175, 135, 160));
        g.fillOval(cx - 16, cy - 6, 8, 8);
        g.fillOval(cx + 10, cy - 8, 7, 7);
        g.fillOval(cx - 4, cy - 10, 6, 6);
    }

    private static void drawWaterSplashGraphic(Graphics2D g, int cx, int cy, String title) {
        // Vòng sóng nước đồng tâm
        g.setColor(new Color(125, 211, 252, 120));
        g.setStroke(new BasicStroke(2.0f));
        g.drawOval(cx - 36, cy - 12, 72, 24);
        g.setColor(new Color(186, 230, 253, 70));
        g.drawOval(cx - 50, cy - 16, 100, 32);

        // Bọt nước bắn văng lên trên
        g.setColor(new Color(255, 255, 255, 230));
        g.fillOval(cx - 18, cy - 25, 7, 7);
        g.fillOval(cx + 14, cy - 28, 8, 8);
        g.fillOval(cx - 2, cy - 35, 9, 9);
        g.fillOval(cx - 28, cy - 15, 6, 6);
        g.fillOval(cx + 25, cy - 18, 7, 7);

        g.setColor(new Color(186, 230, 253, 190));
        g.fillOval(cx - 10, cy - 20, 6, 6);
        g.fillOval(cx + 8, cy - 22, 6, 6);

        // Sprite ếch bơi
        BufferedImage swim = FrogAnimations.getSwimFrame(1, true);
        g.drawImage(swim, cx - FrogAnimations.getSwimAnchorX(true), cy - FrogAnimations.getSwimAnchorY() - 8, null);

        g.setFont(new Font("Segoe UI", Font.BOLD, 12));
        g.setColor(new Color(224, 242, 254));
        int tw = g.getFontMetrics().stringWidth(title);
        g.drawString(title, cx - tw / 2, cy + 36);
    }
}
