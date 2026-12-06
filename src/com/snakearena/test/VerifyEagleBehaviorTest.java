package com.snakearena.test;

import com.snakearena.core.Camera;
import com.snakearena.core.Config;
import com.snakearena.entity.Eagle;
import com.snakearena.entity.PlayerSnake;
import com.snakearena.entity.Snake;
import com.snakearena.render.CreatureEffectsRenderer;
import com.snakearena.render.EagleAnimations;
import com.snakearena.render.FloatingTextManager;
import com.snakearena.render.ParticleSystem;
import com.snakearena.render.SeagullAnimations;
import com.snakearena.world.ChunkManager;

import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Collections;
import java.util.List;

/**
 * Bộ kiểm thử toàn diện hành vi và cơ chế của Đại bàng săn mồi:
 * 1. Nạp sprite sheet và tiền xử lý hoạt ảnh (Flap, Dive, Strike, Ascend).
 * 2. Máy trạng thái: TELEGRAPH -> SWOOP -> ASCEND -> DEAD.
 * 3. Hitbox va chạm chính xác (Đầu rắn và các đốt thân).
 * 4. Gây sát thương (takeDamage) và TUYỆT ĐỐI KHÔNG QUẮP hay nhấc Player lên.
 * 5. Cơ chế né đòn khi ẩn nấp trong bụi rậm.
 * 6. Xuất ảnh preview trực quan toàn bộ chuỗi hành vi.
 */
public class VerifyEagleBehaviorTest {
    public static void main(String[] args) {
        System.out.println("=== BẮT ĐẦU KIỂM THỬ ĐẠI BÀNG SĂN MỒI (EAGLE BEHAVIOR & ANIMATIONS) ===");

        // Test 1: Nạp Asset hoạt ảnh
        testAssetLoading();

        // Test 2: Máy trạng thái FSM
        testEagleStateMachine();

        // Test 3: Xử lý Hitbox và Trừ HP (KHÔNG QUẮP)
        testHitboxAndDamageNoGrab();

        // Test 4: Cơ chế né đòn khi ẩn nấp trong bụi rậm
        testHiddenCamouflageEvasion();

        // Test 5: Xuất hình ảnh xem trước chuỗi tấn công
        generateEaglePreviewImage();

        // Test 6: Kiểm thử Hải Âu (stageId = 2) & SeagullAnimations + CreatureEffectsRenderer
        testSeagullAnimationsAndStage2();

        System.out.println("=== TẤT CẢ KIỂM THỬ ĐẠI BÀNG ĐÃ VƯỢT QUA XUẤT SẮC! ===");
    }

    private static void testAssetLoading() {
        System.out.println("\n--- 1. Kiểm thử nạp và tiền xử lý Sprite Đại bàng ---");
        EagleAnimations.init();

        for (int i = 0; i < 6; i++) {
            BufferedImage right = EagleAnimations.getFlapFrame(i, true);
            BufferedImage left = EagleAnimations.getFlapFrame(i, false);
            assert right != null : "Eagle flap right frame " + i + " is null";
            assert left != null : "Eagle flap left frame " + i + " is null";
        }

        BufferedImage diveR = EagleAnimations.getDiveFrame(true);
        BufferedImage diveL = EagleAnimations.getDiveFrame(false);
        assert diveR != null && diveL != null : "Dive frames are null";

        BufferedImage strikeR = EagleAnimations.getStrikeFrame(true);
        BufferedImage strikeL = EagleAnimations.getStrikeFrame(false);
        assert strikeR != null && strikeL != null : "Strike frames are null";

        BufferedImage ascendR = EagleAnimations.getAscendFrame(true);
        BufferedImage ascendL = EagleAnimations.getAscendFrame(false);
        assert ascendR != null && ascendL != null : "Ascend frames are null";

        System.out.println("[PASS] 1. Sprite sheets đại bàng (Vỗ cánh, Bổ nhào, Vồ mồi, Bay lên) nạp hoàn hảo!");
    }

    private static void testEagleStateMachine() {
        System.out.println("\n--- 2. Kiểm thử máy trạng thái FSM (TELEGRAPH -> SWOOP -> ASCEND -> DEAD) ---");
        PlayerSnake player = new PlayerSnake(500, 500);
        List<Snake> snakes = List.of(player);
        Eagle eagle = new Eagle(500, 500, 1);
        ParticleSystem ps = new ParticleSystem();
        FloatingTextManager texts = new FloatingTextManager();

        assert eagle.getState() == Eagle.State.TELEGRAPH : "Eagle must start in TELEGRAPH";
        assert !eagle.isLocked() : "Eagle should not be locked initially";

        // Cập nhật qua giai đoạn rình rập đến khi khóa tọa độ
        while (!eagle.isLocked() && eagle.getState() == Eagle.State.TELEGRAPH) {
            eagle.update(0.05, snakes, Collections.emptyList(), player, null, ps, texts);
        }
        assert eagle.isLocked() : "Eagle must lock coordinates before dive";
        double lockedX = eagle.getGroundX();
        double lockedY = eagle.getGroundY();

        // Chạy tiếp đến khi chuyển sang SWOOP
        while (eagle.getState() == Eagle.State.TELEGRAPH) {
            eagle.update(0.05, snakes, Collections.emptyList(), player, null, ps, texts);
            assert eagle.getGroundX() == lockedX && eagle.getGroundY() == lockedY : "Target position must remain fixed after lock";
        }
        assert eagle.getState() == Eagle.State.SWOOP : "Eagle must transition to SWOOP";

        // Trong SWOOP: độ cao giảm dần về 0
        while (eagle.getState() == Eagle.State.SWOOP) {
            eagle.update(0.02, snakes, Collections.emptyList(), player, null, ps, texts);
        }
        assert eagle.getState() == Eagle.State.ASCEND : "Eagle must transition to ASCEND after strike";
        assert eagle.isImpactDone() : "Impact must be marked as done";

        // Trong ASCEND: bay vút lên và biến mất
        while (eagle.isAlive()) {
            eagle.update(0.05, snakes, Collections.emptyList(), player, null, ps, texts);
        }
        assert !eagle.isAlive() : "Eagle must despawn after ascend completes";

        System.out.println("[PASS] 2. Luồng trạng thái TELEGRAPH -> SWOOP -> ASCEND -> DESPAWN hoạt động chính xác!");
    }

    private static void testHitboxAndDamageNoGrab() {
        System.out.println("\n--- 3. Kiểm thử Hitbox, Trừ HP và TUYỆT ĐỐI KHÔNG QUẮP PLAYER ---");
        PlayerSnake player = new PlayerSnake(500, 500);
        int initialHp = player.getHealth();
        double initialX = player.getX();
        double initialY = player.getY();

        Eagle eagle = new Eagle(500, 500, 1);
        List<Snake> snakes = List.of(player);
        ParticleSystem ps = new ParticleSystem();
        FloatingTextManager texts = new FloatingTextManager();

        // Chạy cho đến khi đại bàng hoàn tất cú vồ
        while (eagle.getState() != Eagle.State.ASCEND) {
            eagle.update(0.02, snakes, Collections.emptyList(), player, null, ps, texts);
        }

        // 1. Kiểm tra sát thương bị trừ đúng
        int expectedHp = initialHp - Config.Ecosystem.EAGLE_DAMAGE;
        assert player.getHealth() == expectedHp : "Player HP mismatch: " + player.getHealth() + " (Expected: " + expectedHp + ")";
        System.out.println("  -> Máu Player bị trừ chính xác -" + Config.Ecosystem.EAGLE_DAMAGE + " HP (" + initialHp + " -> " + player.getHealth() + ")");

        // 2. KIỂM TRA QUAN TRỌNG: Tọa độ Player tuyệt đối KHÔNG bị nhấc lên khỏi mặt đất
        assert player.getX() == initialX && player.getY() == initialY : "Player position changed! Grabbing detected!";
        System.out.println("  -> Tọa độ Player vẫn ở nguyên vị trí (X=" + player.getX() + ", Y=" + player.getY() + "), KHÔNG BỊ QUẮP!");

        System.out.println("[PASS] 3. Đại bàng vồ trúng CHỈ gây sát thương rồi bay vút lên, tuyệt đối không quắp player!");
    }

    private static void testHiddenCamouflageEvasion() {
        System.out.println("\n--- 4. Kiểm thử né đòn khi ẩn nấp trong bụi rậm ---");
        PlayerSnake player = new PlayerSnake(500, 500);
        player.setHidden(true); // Player trốn trong bụi cỏ
        int initialHp = player.getHealth();

        Eagle eagle = new Eagle(500, 500, 1);
        List<Snake> snakes = List.of(player);
        ParticleSystem ps = new ParticleSystem();
        FloatingTextManager texts = new FloatingTextManager();

        while (eagle.getState() != Eagle.State.ASCEND) {
            eagle.update(0.02, snakes, Collections.emptyList(), player, null, ps, texts);
        }

        assert player.getHealth() == initialHp : "Hidden player should take 0 damage from eagle!";
        System.out.println("[PASS] 4. Người chơi ẩn nấp trong bụi cỏ né đòn thành công (mất dấu, 0 damage)!");
    }

    private static void generateEaglePreviewImage() {
        System.out.println("\n--- 5. Xuất ảnh kiểm thử trực quan toàn diện (Eagle Preview) ---");
        int width = 960;
        int height = 540;
        BufferedImage preview = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = preview.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Nền cỏ rừng ngút ngàn
        g.setColor(new Color(30, 55, 38));
        g.fillRect(0, 0, width, height);

        // Header
        g.setFont(new Font("SansSerif", Font.BOLD, 18));
        g.setColor(new Color(254, 240, 138));
        g.drawString("SNAKE ARENA - CƠ CHẾ ĐẠI BÀNG SĂN MỒI (APEX PREDATOR)", 24, 34);

        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g.setColor(new Color(203, 213, 225));
        g.drawString("Chuỗi trạng thái: Lượn ngắm -> Khóa mục tiêu -> Bổ nhào (Swoop) -> Gây sát thương (-40 HP) -> Bay vút lên (Ascend)", 24, 54);

        // 4 Giai đoạn diễn giải trực quan
        String[] stageTitles = {
                "1. RÌNH RẬP (TELEGRAPH)",
                "2. KHÓA TỌA ĐỘ (LOCKED)",
                "3. BỔ NHÀO (SWOOP DIVE)",
                "4. CHẠM ĐẤT (-40 HP)",
                "5. BAY VÚT LÊN (ASCEND)"
        };

        int[] stageX = {100, 290, 480, 670, 850};
        int groundY = 400;

        for (int i = 0; i < 5; i++) {
            int cx = stageX[i];

            // Tiêu đề cột
            g.setFont(new Font("SansSerif", Font.BOLD, 12));
            g.setColor(new Color(250, 204, 21));
            g.drawString(stageTitles[i], cx - 75, 95);

            // Bóng trên mặt đất
            if (i == 0) {
                // Bóng mờ bay lượn
                g.setColor(new Color(0, 0, 0, 70));
                g.fillOval(cx - 20, groundY - 6, 40, 12);
            } else if (i == 1) {
                // Vòng cảnh báo đỏ khóa mục tiêu
                g.setColor(new Color(239, 68, 68, 120));
                g.fillOval(cx - 36, groundY - 22, 72, 44);
                g.setColor(new Color(239, 68, 68));
                g.drawOval(cx - 36, groundY - 22, 72, 44);
                g.drawLine(cx - 15, groundY, cx + 15, groundY);
                g.drawLine(cx, groundY - 12, cx, groundY + 12);

                g.setFont(new Font("SansSerif", Font.BOLD, 10));
                g.drawString("KHÓA MỤC TIÊU", cx - 40, groundY - 30);
            } else if (i == 2) {
                // Điểm rơi bổ nhào
                g.setColor(new Color(220, 38, 38, 180));
                g.drawOval(cx - 40, groundY - 24, 80, 48);
            } else if (i == 3) {
                // Vòng sóng xung kích va chạm (Impact Shockwave)
                g.setColor(new Color(254, 240, 138, 220));
                g.drawOval(cx - 50, groundY - 28, 100, 56);
                g.setColor(new Color(239, 68, 68, 180));
                g.drawOval(cx - 30, groundY - 18, 60, 36);

                // Bụi đất văng ra
                g.setColor(new Color(200, 185, 150, 220));
                g.fillRect(cx - 25, groundY - 15, 4, 4);
                g.fillRect(cx + 22, groundY - 12, 3, 3);
                g.fillRect(cx - 12, groundY + 8, 4, 4);
            } else {
                // Bóng xa dần
                g.setColor(new Color(0, 0, 0, 40));
                g.fillOval(cx - 15, groundY - 5, 30, 10);
            }

            // Vẽ Player (Con Rắn) trên mặt đất
            g.setColor(new Color(34, 197, 94)); // Thân xanh
            g.fillOval(cx - 16, groundY - 8, 32, 16);
            g.setColor(new Color(22, 101, 52));
            g.fillOval(cx - 24, groundY - 6, 16, 12);
            g.fillOval(cx - 32, groundY - 5, 12, 10);

            // Sprite Đại bàng ở các độ cao tương ứng
            BufferedImage eagleImg;
            int eagleY;
            double scale;

            if (i == 0) {
                eagleImg = EagleAnimations.getFlapFrame(1, true);
                eagleY = 170;
                scale = 0.95;
            } else if (i == 1) {
                eagleImg = EagleAnimations.getFlapFrame(3, true);
                eagleY = 170;
                scale = 1.0;
            } else if (i == 2) {
                // Bổ nhào
                eagleImg = EagleAnimations.getDiveFrame(true);
                eagleY = 270;
                scale = 1.25;

                // Vệt gió
                g.setColor(new Color(254, 240, 138, 180));
                g.drawLine(cx - 20, eagleY - 45, cx - 12, eagleY - 15);
                g.drawLine(cx + 20, eagleY - 45, cx + 12, eagleY - 15);
            } else if (i == 3) {
                // Chạm đất vồ mồi
                eagleImg = EagleAnimations.getStrikeFrame(true);
                eagleY = groundY - 30;
                scale = 1.35;

                // Floating text sát thương
                g.setFont(new Font("SansSerif", Font.BOLD, 13));
                g.setColor(new Color(239, 68, 68));
                g.drawString("-40 HP!", cx - 22, eagleY - 25);
            } else {
                // Vút lên trời
                eagleImg = EagleAnimations.getAscendFrame(true);
                eagleY = 150;
                scale = 0.90;
            }

            int ew = (int) Math.round(EagleAnimations.getBaseWidth() * scale);
            int eh = (int) Math.round(EagleAnimations.getBaseHeight() * scale);
            g.drawImage(eagleImg, cx - ew / 2, eagleY - eh / 2, ew, eh, null);

            // Chú thích dưới chân
            g.setFont(new Font("SansSerif", Font.PLAIN, 11));
            g.setColor(new Color(203, 213, 225));
            if (i == 3) {
                g.setColor(new Color(248, 113, 113));
                g.drawString("Trừ 40 HP (Không quắp)", cx - 60, groundY + 36);
            } else if (i == 4) {
                g.drawString("Thoát màn hình & Cooldown", cx - 70, groundY + 36);
            } else {
                g.drawString("Alt: " + (groundY - eagleY) + "px", cx - 30, groundY + 36);
            }
        }

        g.dispose();

        File outDir = new File("C:/Users/Gia Huy/.gemini/antigravity/brain/654b6c66-ba54-4cb1-9fa5-1e908db71677");
        if (!outDir.exists()) outDir.mkdirs();
        File outFile = new File(outDir, "eagle_swoop_preview.png");
        try {
            ImageIO.write(preview, "png", outFile);
            System.out.println("[PASS] 5. Đã xuất ảnh kiểm thử thành công: " + outFile.getAbsolutePath());
        } catch (Exception e) {
            System.err.println("Lỗi khi ghi ảnh preview: " + e.getMessage());
        }
    }

    private static void testSeagullAnimationsAndStage2() {
        System.out.println("\n--- 6. Kiểm thử Hải Âu Map 2 (SeagullAnimations & Stage 2 FSM) ---");
        SeagullAnimations.init();
        assert SeagullAnimations.isAvailable() : "SeagullAnimations phai nap duoc seagull_sheet.png";
        for (int i = 0; i < 5; i++) {
            assert SeagullAnimations.getFlapFrame(i, true) != null : "Seagull flap right " + i + " null";
            assert SeagullAnimations.getFlapFrame(i, false) != null : "Seagull flap left " + i + " null";
        }
        assert SeagullAnimations.getHoverLockFrame(true) != null && SeagullAnimations.getHoverLockFrame(false) != null;
        assert SeagullAnimations.getDiveFrame(true) != null && SeagullAnimations.getDiveFrame(false) != null;
        assert SeagullAnimations.getStrikeFrame(true) != null && SeagullAnimations.getStrikeFrame(false) != null;
        assert SeagullAnimations.getAscendFrame(true) != null && SeagullAnimations.getAscendFrame(false) != null;
        assert SeagullAnimations.getGlideFrame(true) != null && SeagullAnimations.getGlideFrame(false) != null;

        PlayerSnake player = new PlayerSnake(500, 500);
        List<Snake> snakes = List.of(player);
        Eagle seagull = new Eagle(500, 500, 2);
        ParticleSystem ps = new ParticleSystem();
        FloatingTextManager texts = new FloatingTextManager();
        Camera cam = new Camera(800, 600);
        cam.follow(player.getX(), player.getY(), player.getAngle(), 1.0);

        BufferedImage canvas = new BufferedImage(800, 600, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = canvas.createGraphics();

        while (seagull.getState() == Eagle.State.TELEGRAPH) {
            seagull.update(0.05, snakes, Collections.emptyList(), player, cam, ps, texts);
            CreatureEffectsRenderer.drawSeagull(g, cam, seagull, seagull.getWingTimer());
        }
        assert seagull.getState() == Eagle.State.SWOOP : "Seagull must transition to SWOOP";
        while (seagull.getState() == Eagle.State.SWOOP) {
            seagull.update(0.02, snakes, Collections.emptyList(), player, cam, ps, texts);
            CreatureEffectsRenderer.drawSeagull(g, cam, seagull, seagull.getWingTimer());
        }
        assert seagull.getState() == Eagle.State.ASCEND && seagull.isImpactDone() : "Seagull must complete SWOOP impact";
        while (seagull.isAlive()) {
            seagull.update(0.05, snakes, Collections.emptyList(), player, cam, ps, texts);
            CreatureEffectsRenderer.drawSeagull(g, cam, seagull, seagull.getWingTimer());
        }
        g.dispose();
        System.out.println("[PASS] 6. Hải Âu Map 2 (SeagullAnimations, Smooth Orbit/Swoop/Ascend, drawSeagull) đạt 100%!");
    }
}
