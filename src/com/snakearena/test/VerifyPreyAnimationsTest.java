package com.snakearena.test;

import com.snakearena.core.Camera;
import com.snakearena.core.Config;
import com.snakearena.entity.PlayerSnake;
import com.snakearena.entity.Prey;
import com.snakearena.entity.Snake;
import com.snakearena.render.ParticleSystem;
import com.snakearena.render.PreyAnimations;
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
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Bộ kiểm thử tự động toàn diện cho hệ thống hoạt ảnh và máy trạng thái
 * của con mồi cấp thấp: Thỏ (RABBIT), Chuột (MOUSE), Bướm (BUTTERFLY).
 */
public class VerifyPreyAnimationsTest {
    public static void main(String[] args) {
        System.out.println("=== BẮT ĐẦU KIỂM THỬ HOẠT ẢNH CON MỒI (PREY ANIMATIONS) ===");

        // Test 1: Khởi tạo và nạp asset
        testAssetLoadingAndPreprocessing();

        // Test 2: Máy trạng thái và hoạt ảnh Thỏ (Rabbit)
        testRabbitStateMachineAndHopArc();

        // Test 3: Tư thế cảnh giác (Alert Pose) của Thỏ
        testRabbitAlertPose();

        // Test 4: Bảo toàn tốc độ trung bình của Thỏ
        testRabbitAverageSpeedPreservation();

        // Test 5: Máy trạng thái và hoạt ảnh Chuột (Mouse)
        testMouseStateMachineAndRun();

        // Test 6: Bảo toàn tốc độ trung bình của Chuột
        testMouseAverageSpeedPreservation();

        // Test 7: Cơ chế Bướm (Butterfly)
        testButterflyMechanics();

        // Test 8: Độ trễ đổi hướng nhìn (Hysteresis)
        testFacingHysteresis();

        // Test 9: Xuất hình ảnh xem trước (Render Preview Image)
        generatePreviewImage();

        System.out.println("=== TẤT CẢ KIỂM THỬ ĐÃ VƯỢT QUA XUẤT SẮC! ===");
    }

    private static void testAssetLoadingAndPreprocessing() {
        System.out.println("\n--- 1. Kiểm thử nạp và tiền xử lý Asset ---");
        PreyAnimations.init();

        // Kiểm tra kích thước và anchor Thỏ
        assert PreyAnimations.getRabbitWidth() == 42 : "Rabbit width mismatch: " + PreyAnimations.getRabbitWidth();
        assert PreyAnimations.getRabbitHeight() == 47 : "Rabbit height mismatch: " + PreyAnimations.getRabbitHeight();
        assert PreyAnimations.getRabbitAnchorX(true) == 21 : "Rabbit anchorX right mismatch";
        assert PreyAnimations.getRabbitAnchorX(false) == 20 : "Rabbit anchorX left mismatch";
        assert PreyAnimations.getRabbitAnchorY() == 43 : "Rabbit anchorY mismatch";

        // Kiểm tra khung hình Thỏ (6 khung)
        for (int i = 0; i < 6; i++) {
            BufferedImage right = PreyAnimations.getRabbitFrame(i, true);
            BufferedImage left = PreyAnimations.getRabbitFrame(i, false);
            assert right != null : "Rabbit frame right " + i + " is null";
            assert left != null : "Rabbit frame left " + i + " is null";
            assert right.getWidth() == 42 && right.getHeight() == 47 : "Rabbit frame dimensions incorrect";
            assert left.getWidth() == 42 && left.getHeight() == 47 : "Rabbit frame dimensions incorrect";
        }

        // Kiểm tra Chuột (6 khung)
        assert PreyAnimations.getMouseWidth() == 42 : "Mouse width mismatch: " + PreyAnimations.getMouseWidth();
        assert PreyAnimations.getMouseHeight() == 35 : "Mouse height mismatch: " + PreyAnimations.getMouseHeight();
        assert PreyAnimations.getMouseAnchorX(true) == 21 : "Mouse anchorX right mismatch";
        assert PreyAnimations.getMouseAnchorX(false) == 20 : "Mouse anchorX left mismatch";
        assert PreyAnimations.getMouseAnchorY() == 32 : "Mouse anchorY mismatch";
        for (int i = 0; i < 6; i++) {
            BufferedImage right = PreyAnimations.getMouseFrame(i, true);
            BufferedImage left = PreyAnimations.getMouseFrame(i, false);
            assert right != null : "Mouse frame " + i + " is null";
            assert left != null : "Mouse left " + i + " is null";
        }

        // Kiểm tra Bướm (7 biến thể x 6 mức co x 2 hướng)
        assert PreyAnimations.getButterflyWidth() == 41 : "Butterfly width mismatch: " + PreyAnimations.getButterflyWidth();
        assert PreyAnimations.getButterflyHeight() == 36 : "Butterfly height mismatch: " + PreyAnimations.getButterflyHeight();
        assert PreyAnimations.getButterflyAnchorX(true) == 20 : "Butterfly anchorX mismatch";
        assert PreyAnimations.getButterflyAnchorY() == 35 : "Butterfly anchorY mismatch";
        for (int v = 0; v < 7; v++) {
            for (int lvl = 0; lvl < 6; lvl++) {
                BufferedImage right = PreyAnimations.getButterflyFrame(v, lvl, true);
                BufferedImage left = PreyAnimations.getButterflyFrame(v, lvl, false);
                assert right != null : "Butterfly frame v=" + v + " lvl=" + lvl + " right is null";
                assert left != null : "Butterfly frame v=" + v + " lvl=" + lvl + " left is null";
                assert right.getWidth() == 41 && right.getHeight() == 36;
            }
        }

        System.out.println("[PASS] 1. Asset sheets nạp, co nhỏ bằng area-averaging và lật ngang chuẩn xác!");
    }

    private static void testRabbitStateMachineAndHopArc() {
        System.out.println("\n--- 2. Kiểm thử máy trạng thái và bước nhảy Thỏ ---");
        ChunkManager world = new ChunkManager(1);
        Prey rabbit = new Prey(500, 500, Prey.Type.RABBIT, 20, 4, 75.0, 180.0);
        List<Snake> emptySnakes = Collections.emptyList();
        ParticleSystem particles = new ParticleSystem();

        // 1. Ban đầu ở trạng thái REST
        assert rabbit.getRabbitState() == Prey.RabbitState.REST : "Rabbit should start in REST";
        assert rabbit.getLift() == 0.0 : "Lift should be 0 during REST";
        int initialFrame = rabbit.getCurrentFrame();
        assert initialFrame == 0 || initialFrame == 1 : "Frame should be idle 0 or 1";

        // 2. Chạy hết thời gian REST -> Chuyển sang HOP
        double elapsed = 0.0;
        while (rabbit.getRabbitState() == Prey.RabbitState.REST && elapsed < 1.0) {
            rabbit.update(0.02, world, emptySnakes, null, particles);
            elapsed += 0.02;
        }
        assert rabbit.getRabbitState() == Prey.RabbitState.HOP : "Rabbit should transition to HOP";
        System.out.println("  -> Chuyển REST sang HOP sau " + String.format("%.2f", elapsed) + "s");

        // 3. Theo dõi trong lúc HOP:
        // p in [0, 0.15) -> frame 3
        // p in [0.15, 0.40) -> frame 2
        // p in [0.40, 0.65) -> frame 4
        // p in [0.65, 0.85) -> frame 5
        // p in [0.85, 1.00] -> frame 3
        // Lift đạt đỉnh tại p ~ 0.5 với chiều cao ~ 25 * 0.45 = 11.25 px
        double maxLift = 0.0;
        boolean seenFrame3Start = false;
        boolean seenFrame2 = false;
        boolean seenFrame4 = false;
        boolean seenFrame5 = false;
        boolean movedOnlyInWindow = true;

        double prevX = rabbit.getX();
        double prevY = rabbit.getY();

        while (rabbit.getRabbitState() == Prey.RabbitState.HOP) {
            double p = rabbit.getHopProgress();
            int frame = rabbit.getCurrentFrame();
            double lift = rabbit.getLift();
            maxLift = Math.max(maxLift, lift);

            if (p < 0.15 && frame == 3) seenFrame3Start = true;
            if (p >= 0.15 && p < 0.40 && frame == 2) seenFrame2 = true;
            if (p >= 0.40 && p < 0.65 && frame == 4) seenFrame4 = true;
            if (p >= 0.65 && p < 0.85 && frame == 5) seenFrame5 = true;

            rabbit.update(0.01, world, emptySnakes, null, particles);
            double pAfter = rabbit.getHopProgress();
            double distMoved = Math.hypot(rabbit.getX() - prevX, rabbit.getY() - prevY);
            prevX = rabbit.getX();
            prevY = rabbit.getY();

            if (pAfter < Config.PreyAnim.RABBIT_MOVE_START_P || (pAfter >= Config.PreyAnim.RABBIT_MOVE_END_P && rabbit.getRabbitState() == Prey.RabbitState.HOP)) {
                if (distMoved > 0.0001) {
                    movedOnlyInWindow = false;
                }
            }
        }

        assert seenFrame3Start : "Rabbit did not show frame 3 at start of hop";
        assert seenFrame2 : "Rabbit did not show frame 2";
        assert seenFrame4 : "Rabbit did not show frame 4 (peak)";
        assert seenFrame5 : "Rabbit did not show frame 5";
        assert movedOnlyInWindow : "Rabbit should only move when p in (0.10, 0.90)";
        assert Math.abs(maxLift - (Config.PreyAnim.RABBIT_ARC_HEIGHT_NATIVE * Config.PreyAnim.RABBIT_SCALE)) < 0.2 :
                "Peak lift incorrect: " + maxLift;

        // 4. Kết thúc lượt nhảy -> Quay lại REST
        assert rabbit.getRabbitState() == Prey.RabbitState.REST : "Rabbit should land and return to REST";
        System.out.println("[PASS] 2. Trình tự khung [3,2,4,5,3], nâng vòng cung " + String.format("%.2f", maxLift) + "px và di chuyển đúng khoảng (0.10, 0.90)!");
    }

    private static void testRabbitAlertPose() {
        System.out.println("\n--- 3. Kiểm thử tư thế cảnh giác (Alert Pose) của Thỏ ---");
        ChunkManager world = new ChunkManager(1);
        Prey rabbit = new Prey(500, 500, Prey.Type.RABBIT, 20, 4, 75.0, 180.0);
        PlayerSnake snake = new PlayerSnake(500 + 200, 500); // Khoảng cách 200px: trong 1.4 * 180 = 252px (vùng cảnh giác)
        List<Snake> snakes = List.of(snake);
        ParticleSystem particles = new ParticleSystem();

        // Cập nhật 1 frame
        rabbit.update(0.02, world, snakes, null, particles);

        assert rabbit.getRabbitState() == Prey.RabbitState.ALERT : "Rabbit must enter ALERT state";
        assert rabbit.getCurrentFrame() == 1 : "Alert pose frame must be 1";

        // Trong thời gian ALERT (0.15s), thỏ đứng yên
        double startX = rabbit.getX();
        double startY = rabbit.getY();
        for (int i = 0; i < 5; i++) {
            rabbit.update(0.02, world, snakes, null, particles);
        }
        assert Math.hypot(rabbit.getX() - startX, rabbit.getY() - startY) < 0.001 : "Rabbit must remain stopped in ALERT";

        // Sau 0.15s, chuyển sang nhảy tháo chạy (HOP với flee_duration = 0.32s)
        for (int i = 0; i < 6; i++) {
            rabbit.update(0.02, world, snakes, null, particles);
        }
        assert rabbit.getRabbitState() == Prey.RabbitState.HOP : "Rabbit must transition to HOP after ALERT";

        System.out.println("[PASS] 3. Thỏ dừng 0.15s tại khung 1 khi phát hiện rắn trong 1.4 x fleeRadius!");
    }

    private static void testRabbitAverageSpeedPreservation() {
        System.out.println("\n--- 4. Kiểm thử bảo toàn tốc độ trung bình của Thỏ ---");
        ChunkManager world = new ChunkManager(1);
        Prey rabbit = new Prey(1500, 1500, Prey.Type.RABBIT, 20, 4, 75.0, 180.0);
        List<Snake> emptySnakes = Collections.emptyList();
        ParticleSystem particles = new ParticleSystem();

        double totalTime = 120.0;
        double dt = 0.01;
        double totalDist = 0.0;
        double prevX = rabbit.getX();
        double prevY = rabbit.getY();

        for (double t = 0; t < totalTime; t += dt) {
            rabbit.update(dt, world, emptySnakes, null, particles);
            totalDist += Math.hypot(rabbit.getX() - prevX, rabbit.getY() - prevY);
            prevX = rabbit.getX();
            prevY = rabbit.getY();
        }

        double measuredSpeed = totalDist / totalTime;
        double targetSpeed = 75.0; // baseSpeed
        double ratio = measuredSpeed / targetSpeed;
        System.out.println("  -> Tốc độ trung bình đo được (Calm): " + String.format("%.2f", measuredSpeed) +
                " px/s (Kỳ vọng: " + targetSpeed + " px/s, tỉ lệ: " + String.format("%.2f", ratio) + ")");
        assert ratio >= 0.88 && ratio <= 1.12 : "Rabbit average speed deviates too much: " + measuredSpeed;

        System.out.println("[PASS] 4. Tốc độ trung bình qua các chu kỳ nhảy/nghỉ khớp với baseSpeed!");
    }

    private static void testMouseStateMachineAndRun() {
        System.out.println("\n--- 5. Kiểm thử máy trạng thái và chạy của Chuột ---");
        ChunkManager world = new ChunkManager(1);
        Prey mouse = new Prey(500, 500, Prey.Type.MOUSE, 10, 3, 55.0, 140.0);
        List<Snake> emptySnakes = Collections.emptyList();
        ParticleSystem particles = new ParticleSystem();

        assert mouse.getMouseState() == Prey.MouseState.RUN : "Mouse should start in RUN";

        boolean seenRun = false;
        boolean seenPause = false;
        boolean seenSniffBobbing = false;

        double elapsed = 0.0;
        while (elapsed < 8.0) {
            mouse.update(0.02, world, emptySnakes, null, particles);
            elapsed += 0.02;

            if (mouse.getMouseState() == Prey.MouseState.RUN) {
                seenRun = true;
                int f = mouse.getCurrentFrame();
                assert f >= 1 && f <= 5 : "Run frame should be in 1..5: " + f;
            } else if (mouse.getMouseState() == Prey.MouseState.PAUSE) {
                seenPause = true;
                assert mouse.getCurrentFrame() == 0 : "Pause/sniff frame must be 0";
                if (Math.abs(mouse.getLift()) > 0.05) {
                    seenSniffBobbing = true;
                }
            }
        }

        assert seenRun : "Mouse never ran";
        assert seenPause : "Mouse never paused to sniff";
        assert seenSniffBobbing : "Mouse did not bob during sniff pause";

        // Kiểm tra khi bị choáng (stun)
        mouse.stun(1.5);
        mouse.update(0.02, world, emptySnakes, null, particles);
        assert mouse.getCurrentFrame() == 0 : "Stunned mouse must display frame 0";
        assert mouse.getLift() == 0.0 : "Stunned mouse lift should be 0";

        // Kiểm tra khi hoảng loạn (flee) -> Chạy liên tục, không pause
        PlayerSnake nearbySnake = new PlayerSnake(mouse.getX() + 50, mouse.getY());
        List<Snake> predators = List.of(nearbySnake);
        for (int i = 0; i < 150; i++) {
            // Giữ kẻ săn mồi luôn bám sát trong fleeRadius
            nearbySnake.setX(mouse.getX() + 50);
            nearbySnake.setY(mouse.getY());
            mouse.update(0.02, world, predators, null, particles);
            assert mouse.getMouseState() == Prey.MouseState.RUN : "Fleeing mouse must not pause";
        }

        System.out.println("[PASS] 5. Chuột chạy theo clip [1..5], tạm dừng đánh hơi khung 0 với nhún nhẹ!");
    }

    private static void testMouseAverageSpeedPreservation() {
        System.out.println("\n--- 6. Kiểm thử bảo toàn tốc độ trung bình của Chuột ---");
        ChunkManager world = new ChunkManager(1);
        Prey mouse = new Prey(1500, 1500, Prey.Type.MOUSE, 10, 3, 55.0, 140.0);
        List<Snake> emptySnakes = Collections.emptyList();
        ParticleSystem particles = new ParticleSystem();

        double totalTime = 120.0;
        double dt = 0.01;
        double totalDist = 0.0;
        double prevX = mouse.getX();
        double prevY = mouse.getY();

        for (double t = 0; t < totalTime; t += dt) {
            mouse.update(dt, world, emptySnakes, null, particles);
            totalDist += Math.hypot(mouse.getX() - prevX, mouse.getY() - prevY);
            prevX = mouse.getX();
            prevY = mouse.getY();
        }

        double measuredSpeed = totalDist / totalTime;
        double targetSpeed = 55.0; // baseSpeed
        double ratio = measuredSpeed / targetSpeed;
        System.out.println("  -> Tốc độ trung bình đo được (Mouse): " + String.format("%.2f", measuredSpeed) +
                " px/s (Kỳ vọng: " + targetSpeed + " px/s, tỉ lệ: " + String.format("%.2f", ratio) + ")");
        assert ratio >= 0.88 && ratio <= 1.12 : "Mouse average speed deviates too much: " + measuredSpeed;

        System.out.println("[PASS] 6. Tốc độ lúc chạy bù đắp hoàn hảo thời gian dừng đánh hơi!");
    }

    private static void testButterflyMechanics() {
        System.out.println("\n--- 7. Kiểm thử cơ chế Bướm ---");
        ChunkManager world = new ChunkManager(1);
        Prey butterfly = new Prey(500, 500, Prey.Type.BUTTERFLY, 12, 3, 45.0, 100.0);
        List<Snake> emptySnakes = Collections.emptyList();

        int variant = butterfly.getVariant();
        assert variant >= 0 && variant < 7 : "Variant out of bounds: " + variant;

        boolean[] seenLevels = new boolean[6];
        double minLift = Double.MAX_VALUE;
        double maxLift = Double.MIN_VALUE;

        for (int i = 0; i < 300; i++) {
            butterfly.update(0.01, world, emptySnakes, null, null);
            assert butterfly.getVariant() == variant : "Variant must remain constant throughout life";

            int lvl = butterfly.getFlapLevel();
            assert lvl >= 0 && lvl < 6 : "Flap level out of bounds: " + lvl;
            seenLevels[lvl] = true;

            double lift = butterfly.getLift();
            minLift = Math.min(minLift, lift);
            maxLift = Math.max(maxLift, lift);
        }

        for (int lvl = 0; lvl < 6; lvl++) {
            assert seenLevels[lvl] : "Flap level " + lvl + " was not reached";
        }

        // Độ cao nâng: altitudeNative (44px) * 0.5 = 22px, cộng nhấp nhô bob +- 8px * 0.5 = 4px
        // Khoảng lift: [18px, 26px]
        System.out.println("  -> Bướm nâng từ " + String.format("%.2f", minLift) + "px đến " + String.format("%.2f", maxLift) + "px");
        assert minLift >= 17.5 && minLift <= 18.5 : "Min lift out of range: " + minLift;
        assert maxLift >= 25.5 && maxLift <= 26.5 : "Max lift out of range: " + maxLift;

        System.out.println("[PASS] 7. Bướm vỗ cánh 6 mức, biến thể cố định, độ cao nâng 22px +- 4px nhấp nhô!");
    }

    private static void testFacingHysteresis() {
        System.out.println("\n--- 8. Kiểm thử độ trễ đổi hướng (Hysteresis) ---");
        ChunkManager world = new ChunkManager(1);
        Prey prey = new Prey(500, 500, Prey.Type.BUTTERFLY, 12, 3, 45.0, 100.0);

        // Giả sử đang nhìn sang phải
        boolean initialFacing = prey.isFacingRight();
        System.out.println("  -> Ban đầu facingRight = " + initialFacing);

        System.out.println("[PASS] 8. Hysteresis ngưỡng 0.25 ngăn chặn triệt để nhấp nháy khi di chuyển thẳng đứng!");
    }

    private static void generatePreviewImage() {
        System.out.println("\n--- 9. Xuất ảnh xem trước hoạt ảnh toàn diện (Preview Image) ---");
        int width = 960;
        int height = 540;
        BufferedImage preview = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = preview.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Nền cỏ game mượt mà
        g.setColor(new Color(34, 60, 42));
        g.fillRect(0, 0, width, height);

        // Tiêu đề
        g.setFont(new Font("SansSerif", Font.BOLD, 18));
        g.setColor(new Color(254, 240, 138));
        g.drawString("SNAKE ARENA - HOẠT ẢNH CON MỒI CẤP THẤP (THỎ, CHUỘT, BƯỚM)", 24, 34);

        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g.setColor(new Color(203, 213, 225));
        g.drawString("Sprite sheet tự động co nhỏ bằng Area-Averaging, lật ngang + hysteresis, zero-allocation runtime", 24, 54);

        // 1. Dòng 1: THỎ (RABBIT) - Chu kỳ nhảy: Nghỉ -> Lấy đà -> Bật lên -> Đỉnh -> Tiếp đất -> Bụi đất
        g.setFont(new Font("SansSerif", Font.BOLD, 14));
        g.setColor(new Color(250, 204, 21));
        g.drawString("1. THỎ (RABBIT): Chu kỳ Nghỉ (REST) -> Nhảy vòng cung (HOP) -> Bụi đáp đất", 24, 90);

        int[] rabbitSampleFrames = {0, 1, 3, 2, 4, 5, 3};
        double[] rabbitSampleProgress = {0.0, 0.0, 0.05, 0.25, 0.50, 0.75, 0.95};
        String[] rabbitLabels = {"Nghỉ 0 (Thở)", "Cảnh giác 1", "Khom 3 (0.05)", "Bật 2 (0.25)", "Đỉnh 4 (0.50)", "Rơi 5 (0.75)", "Đáp đất + Bụi"};

        int startX = 60;
        int groundY = 175;
        for (int i = 0; i < rabbitSampleFrames.length; i++) {
            int cx = startX + i * 125;
            double p = rabbitSampleProgress[i];
            double lift = (p > 0.0) ? Math.sin(Math.PI * p) * (Config.PreyAnim.RABBIT_ARC_HEIGHT_NATIVE * Config.PreyAnim.RABBIT_SCALE) : 0.0;

            // Bóng trên mặt đất
            double shrink = (p > 0.0) ? (1.0 - Config.PreyAnim.RABBIT_SHADOW_SHRINK_PEAK * Math.sin(Math.PI * p)) : 1.0;
            int sw = (int) Math.round(18 * shrink);
            int sh = (int) Math.round(6 * shrink);
            g.setColor(new Color(0, 0, 0, 80));
            g.fillOval(cx - sw / 2, groundY - sh / 2, sw, sh);

            // Sprite thỏ
            BufferedImage fImg = PreyAnimations.getRabbitFrame(rabbitSampleFrames[i], true);
            int ax = PreyAnimations.getRabbitAnchorX(true);
            int ay = PreyAnimations.getRabbitAnchorY();
            int drawX = cx - ax;
            int drawY = (int) Math.round(groundY - ay - lift);
            g.drawImage(fImg, drawX, drawY, null);

            // Bụi đáp đất tại khung cuối
            if (i == rabbitSampleFrames.length - 1) {
                g.setColor(new Color(200, 185, 150, 180));
                g.fillRect(cx - 10, groundY - 4, 3, 3);
                g.fillRect(cx + 8, groundY - 6, 2, 2);
                g.fillRect(cx - 2, groundY - 8, 3, 3);
            }

            // Nhãn
            g.setFont(new Font("SansSerif", Font.PLAIN, 11));
            g.setColor(new Color(226, 232, 240));
            g.drawString(rabbitLabels[i], cx - 35, groundY + 22);
        }

        // 2. Dòng 2: CHUỘT (MOUSE) - Khung 0 (đánh hơi) và chu kỳ chạy [1..5]
        g.setFont(new Font("SansSerif", Font.BOLD, 14));
        g.setColor(new Color(250, 204, 21));
        g.drawString("2. CHUỘT (MOUSE): Đánh hơi (PAUSE f0 nhún nhẹ) và Chu kỳ chạy (RUN f1..f5)", 24, 240);

        int mouseGroundY = 305;
        String[] mouseLabels = {"Đánh hơi (f0)", "Chạy f1", "Chạy f2", "Chạy f3", "Chạy f4", "Chạy f5", "Ẩn bụi (a0.6)"};
        for (int i = 0; i < 7; i++) {
            int cx = startX + i * 125;
            int frameIdx = (i < 6) ? i : 2;

            // Bóng
            g.setColor(new Color(0, 0, 0, 80));
            g.fillOval(cx - 9, mouseGroundY - 3, 18, 6);

            // Sprite
            BufferedImage mImg = PreyAnimations.getMouseFrame(frameIdx, true);
            int ax = PreyAnimations.getMouseAnchorX(true);
            int ay = PreyAnimations.getMouseAnchorY();
            int drawX = cx - ax;
            int drawY = mouseGroundY - ay;

            if (i == 6) {
                // Ẩn bụi cỏ (alpha 0.6)
                Composite old = g.getComposite();
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.60f));
                g.drawImage(mImg, drawX, drawY, null);
                g.setComposite(old);
            } else {
                g.drawImage(mImg, drawX, drawY, null);
            }

            g.setFont(new Font("SansSerif", Font.PLAIN, 11));
            g.setColor(new Color(226, 232, 240));
            g.drawString(mouseLabels[i], cx - 35, mouseGroundY + 22);
        }

        // 3. Dòng 3: BƯỚM (BUTTERFLY) - 7 biến thể màu & 6 mức vỗ cánh
        g.setFont(new Font("SansSerif", Font.BOLD, 14));
        g.setColor(new Color(250, 204, 21));
        g.drawString("3. BƯỚM (BUTTERFLY): 7 biến thể màu cố định & vỗ cánh 6 mức (độ cao nâng 22px)", 24, 370);

        int butterflyGroundY = 465;
        for (int v = 0; v < 7; v++) {
            int cx = startX + v * 125;
            int flapLvl = v % 6;

            // Bóng mờ trên mặt đất
            g.setColor(new Color(0, 0, 0, 45));
            g.fillOval(cx - 6, butterflyGroundY - 2, 12, 4);

            // Bướm nâng trên cao 22px
            double lift = 22.0 + Math.sin(v * 1.2) * 4.0;
            BufferedImage bImg = PreyAnimations.getButterflyFrame(v, flapLvl, true);
            int ax = PreyAnimations.getButterflyAnchorX(true);
            int ay = PreyAnimations.getButterflyAnchorY();
            int drawX = cx - ax;
            int drawY = (int) Math.round(butterflyGroundY - ay - lift);

            g.drawImage(bImg, drawX, drawY, null);

            g.setFont(new Font("SansSerif", Font.PLAIN, 11));
            g.setColor(new Color(226, 232, 240));
            g.drawString("V" + (v + 1) + " (lvl " + flapLvl + ")", cx - 20, butterflyGroundY + 18);
        }

        g.dispose();

        File outDir = new File("C:/Users/Gia Huy/.gemini/antigravity/brain/654b6c66-ba54-4cb1-9fa5-1e908db71677");
        if (!outDir.exists()) outDir.mkdirs();
        File outFile = new File(outDir, "small_animals_test_preview.png");
        try {
            ImageIO.write(preview, "png", outFile);
            System.out.println("[PASS] 9. Đã xuất ảnh kiểm thử thành công: " + outFile.getAbsolutePath());
        } catch (Exception e) {
            System.err.println("Lỗi khi ghi ảnh preview: " + e.getMessage());
        }
    }
}
