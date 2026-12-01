package com.snakearena.core;

import java.awt.Color;

/**
 * Bảng hằng số cấu hình toàn cục cho Snake Arena (Java Edition).
 * Hỗ trợ hệ thống Điểm Máu (HP Points), Boss Khổng Lồ, Bụi Rậm & Hang Đá mở rộng,
 * giảm mạnh mật độ bẫy và nâng độ khó Đại Bàng săn mồi.
 */
public class Config {
    // 1. Cấu hình Thế giới & Chunk
    public static class World {
        public static final int CHUNK_SIZE = 512;          // Kích thước mỗi chunk (pixel)
        public static final int BUFFER_CHUNKS = 1;         // Số chunk đệm ngoài tầm nhìn
        public static final int MAX_CACHED_CHUNKS = 40;    // Số chunk tối đa trong RAM
        public static final int SEED = 133742;             // Seed thế giới thủ tục
        public static final double TREE_DENSITY = 0.024;   // Mật độ cây cối (có thể đi xuyên qua)
        public static final double ROCK_DENSITY = 0.014;   // Mật độ đá tảng
        public static final double WALL_DENSITY = 0.018;   // Mật độ Bức Tường Đá (vật cản duy nhất cản đường rắn)
        public static final double MOUNTAIN_DENSITY = 0.0; // Đã loại bỏ núi đá
        public static final double BUSH_DENSITY = 0.040;   // Mật độ bụi cỏ lau mở rộng
        public static final double CAVE_DENSITY = 0.004;   // Giảm mật độ hang đá ẩn nấp (hiếm và đặc sắc hơn)
        public static final double TRAP_DENSITY = 0.0025;  // Mật độ bẫy thú
        public static final double WATER_THRESHOLD = 0.62; // Ngưỡng hồ nước

        public static final double PROP_TREE_RADIUS = 24;
        public static final double PROP_ROCK_RADIUS = 16;
        public static final double PROP_WALL_RADIUS = 22;  // Bán kính cản trở của Bức Tường
        public static final double PROP_BUSH_RADIUS = 88;  // Bụi cỏ mở rộng to lớn thêm vài block (rộng rãi ẩn mình)
        public static final double PROP_CAVE_RADIUS = 46;  // Hang đá rộng lớn
        public static final double PROP_TRAP_RADIUS = 16;
    }

    // 2. Cấu hình Camera mượt mà (Lerp)
    public static class CameraConfig {
        public static final double LERP_SPEED = 0.10;
        public static final double LEAD_DISTANCE = 40.0;
        public static final double SHAKE_DECAY = 0.90;
    }

    // 3. Cấu hình Rắn & Điểm Máu (HP Points), Mana & 5 Cấp Độ Tiến Hóa
    public static class SnakeConfig {
        public static final double BASE_SPEED = 135.0;     // Tốc độ di chuyển cơ bản (px/s)
        public static final double SPRINT_SPEED = 225.0;   // Tốc độ chạy nhanh
        public static final double DASH_SPEED = 240.0;     // Tốc độ lướt (Space)
        public static final double SEGMENT_DIST = 16.0;    // Khoảng cách đốt thân
        public static final double TURN_SPEED = 3.8;       // Tốc độ quay đầu (rad/s)
        public static final int INITIAL_LENGTH = 6;
        public static final int MAX_SNAKE_LENGTH = 30;     // Trần chiều dài tối đa phù hợp của thân rắn
        public static final double DASH_DURATION = 1.2;
        public static final double DASH_COOLDOWN = 5.5;
        public static final double WAVE_AMPLITUDE = 4.0;
        public static final double WAVE_FREQUENCY = 6.0;

        // Điểm Máu Số Học (Numerical HP Points) 5 Cấp Độ
        public static final int HP_LV1 = 100;              // Cấp 1: Emerald Garter
        public static final int HP_LV2 = 175;              // Cấp 2: Shadow Viper
        public static final int HP_LV3 = 260;              // Cấp 3: Apex Titan Boa
        public static final int HP_LV4 = 360;              // Cấp 4: Crimson Fire Drake (+100 HP)
        public static final int HP_LV5 = 480;              // Cấp 5: Celestial Leviathan (+120 HP)
        
        // Cơ chế Hồi máu liên tục (HP Regen per second)
        public static final double BASE_HEAL_PER_SEC = 1.0;    // Hồi máu tự nhiên ngoài trời
        public static final double HIDING_HEAL_PER_SEC = 2.5;  // Hồi máu trong bụi rậm/rạn san hô/hang đá
        public static final double HEAL_DELAY_AFTER_HIT = 2.0; // Số giây tạm ngưng hồi sau khi nhận damage
        public static final int HIDING_MIN_HEAL_PER_SEC = 2;
        public static final int HIDING_MAX_HEAL_PER_SEC = 3;

        // Hồi máu khi tiêu diệt mục tiêu (Heal On Kill)
        public static final int KILL_HEAL_PREY_NORMAL_FIXED = 3;
        public static final double KILL_HEAL_PREY_NORMAL_RATIO = 0.0;
        public static final int KILL_HEAL_PREY_BUTTERFLY_FIXED = 2;
        public static final double KILL_HEAL_PREY_BUTTERFLY_RATIO = 0.0;

        public static final int KILL_HEAL_AI_SNAKE_FIXED = 12;
        public static final double KILL_HEAL_AI_SNAKE_RATIO = 0.06;

        public static final int KILL_HEAL_CROCODILE_FIXED = 15;
        public static final double KILL_HEAL_CROCODILE_RATIO = 0.07;

        public static final int KILL_HEAL_BOSS_FIXED = 25;
        public static final double KILL_HEAL_BOSS_RATIO = 0.10;

        public static int calcKillHeal(int fixedAmt, double ratio, int maxHp) {
            int fromRatio = (ratio > 0.0) ? (int) Math.round(ratio * maxHp) : 0;
            return Math.max(fixedAmt, fromRatio);
        }

        // Máu cơ bản của rắn AI đối thủ (tăng từ 60 lên 85 HP)
        public static final int AI_SNAKE_MAX_HP = 85;

        // Thanh Mana & Năng Lượng Tối Đa 5 Cấp Độ
        public static final double MANA_LV1 = 100.0;       // Mana Cấp 1
        public static final double MANA_LV2 = 160.0;       // Mana Cấp 2
        public static final double MANA_LV3 = 240.0;       // Mana Cấp 3
        public static final double MANA_LV4 = 320.0;       // Mana Cấp 4
        public static final double MANA_LV5 = 420.0;       // Mana Cấp 5
        public static final double MAX_MANA = MANA_LV1;
        public static final double HIDING_MANA_RECOVERY = 12.0; // Hồi Mana trong bụi/hang
        public static final double BASE_MANA_RECOVERY = 3.0;   // Hồi Mana tự nhiên ngoài trời

        // Mốc Điểm Kinh Nghiệm (EXP) để lên 5 cấp độ
        public static final int EXP_TO_LV2 = 35;           // Mốc lên Cấp 2 (Mở khóa Boss Gấu)
        public static final int EXP_TO_LV3 = 110;          // Mốc lên Cấp 3 (Mở khóa Boss Cự Trăn)
        public static final int EXP_TO_LV4 = 180;          // Mốc lên Cấp 4
        public static final int EXP_TO_LV5 = 280;          // Mốc lên Cấp 5 (Mở khóa Boss Thần Long)

        // Chiêu thức theo cấp độ
        public static final int VENOM_SPIT_MANA = 35;          // [Lv.1] Phun độc tốn 35 Mana
        public static final double VENOM_SPIT_SPEED = 440.0;   // Vận tốc tia độc
        public static final int VENOM_IMPACT_DMG = 20;         // Sát thương va chạm đạn độc
        public static final int VENOM_DOT_DMG = 6;             // Rút 6 HP mỗi 0.5s
        public static final double VENOM_DOT_DURATION = 3.5;   // Kéo dài 3.5s (tổng cộng 42 DoT)

        public static final int RATTLE_TAIL_MANA = 35;         // [Lv.2] Rung đuôi tốn 35 Mana
        public static final double RATTLE_TAIL_RADIUS = 180.0; // Bán kính sóng xung kích
        public static final double RATTLE_TAIL_COOLDOWN = 4.0; // Hồi chiêu 4.0s
        public static final double RATTLE_TAIL_STUN = 1.5;     // Gây choáng 1.5 giây
        public static final double RATTLE_TAIL_PUSH = 90.0;    // Đẩy lùi 90px

        public static final double THICK_SKIN_REDUCTION = 0.20;// [Lv.3+] Da dày giảm 20% sát thương nhận vào
        public static final double FIRE_DRAKE_BURN_DMG = 12.0; // [Lv.4] Đòn cắn/lướt gây thiêu đốt
        public static final double LEVIATHAN_DMG_BONUS = 0.30; // [Lv.5] Tăng 30% toàn bộ sát thương chiêu

        public static final double MAX_STAMINA = 100.0;
        public static final double STAMINA_DRAIN = 35.0;
        public static final double STAMINA_RECOVERY = 22.0;

        // Sát thương cơ bản
        public static final int TRAP_DAMAGE = 15;
        public static final int AI_BITE_DAMAGE = 20;
    }

    // 4. Cấu hình Hệ Sinh Thái & Kẻ Săn Mồi Trên Không & Đầm Nước
    public static class Ecosystem {
        public static final int TARGET_PREY = 14;
        public static final int TARGET_AI = 3;
        public static final double SPAWN_MIN_DIST = 550.0;
        public static final double SPAWN_MAX_DIST = 1050.0;
        public static final double DESPAWN_DIST = 1500.0;

        // Cá sấu đầm nước (Rình rập và cắn khi người chơi xuống nước / ven bờ)
        public static final int TARGET_CROCODILES = 6;
        public static final int CROCODILE_MAX_HP = 105;
        public static final int CROCODILE_DAMAGE = 21;
        public static final double CROCODILE_AGGRO_RADIUS = 420.0;
        public static final double CROCODILE_SPEED = 96.0;
        public static final double CROCODILE_LUNGE_SPEED = 215.0;

        // Đại Bàng Săn Mồi: Lao nhanh hơn & Phạm vi rộng hơn
        public static final double EAGLE_INTERVAL = 24.0;
        public static final double EAGLE_TELEGRAPH_TIME = 2.6;
        public static final double EAGLE_LOCK_TIME = 0.8;
        public static final double EAGLE_DIVE_TIME = 0.28;     // Lao xuống cực nhanh
        // FIX: giảm radius để bù cho body length rắn dài ở late-game
        public static final double EAGLE_STRIKE_RADIUS = 80.0; // Phạm vi tấn công diện rộng
        public static final int EAGLE_DAMAGE = 40;             // Sát thương 40 HP
        public static final double EAGLE_ASCEND_TIME = 1.4;
        public static final double EAGLE_SKY_SCALE = 1.05;      // Tỉ lệ sải cánh khi ở trên trời (bay lượn & bay vút lên ~140-160px)
        public static final double EAGLE_STRIKE_SCALE = 1.35;   // Tỉ lệ phóng to khi bổ nhào vồ sát đất (~190-215px)

        public static final double AI_HUNTER_AGGRO_RADIUS = 460.0;
        public static final double AI_HUNTER_SPEED = 150.0;
        public static final double AI_RESPAWN_COOLDOWN = 9.0;
    }

    // 5. Cấu hình Boss Khổng Lồ (Chỉ xuất hiện khi lên cấp, mỗi cấp càng cao càng mạnh)
    public static class BossConfig {
        // Khoảng nghỉ hồi phục chung cho tất cả Boss sau mỗi đòn đánh / kỹ năng (2000ms = 2.0s)
        public static final long   BOSS_REST_DURATION_MS = 2000L;
        public static final double BOSS_RECOVERY_DURATION = BOSS_REST_DURATION_MS / 1000.0; // 2.0 giây đứng yên hồi Mana
        public static final double BOSS_MAX_MANA = 100.0;
        public static final double BOSS_MANA_REGEN_ACTIVE = 6.0;    // Hồi thụ động khi đang di chuyển
        public static final double BOSS_MANA_REGEN_RECOVERY = 35.0; // Hồi nhanh trong 2s nghỉ (+70 MP)

        // Cấp 2 Boss (Màn 1): Bạch Mao Hùng
        public static final int BEAR_MAX_HP = 650;
        public static final double BEAR_BASE_SPEED = 105.0;
        public static final double BEAR_CHARGE_SPEED = 185.0;
        public static final int BEAR_DAMAGE = 35;
        public static final double BEAR_LUNGE_MANA_COST = 40.0;

        // Máy trạng thái đòn lao - táp - lùi của Boss Gấu
        public static final double BEAR_DETECT_RADIUS = 400.0;
        public static final double BEAR_TRIGGER_DIST = 230.0;
        public static final double BEAR_LOST_SIGHT_MAX_DIST = 1200.0;
        public static final double BEAR_WINDUP_TIME = 0.55;
        public static final double BEAR_LUNGE_SPEED = 520.0;
        public static final double BEAR_LUNGE_MAX_DIST = 280.0;
        public static final double BEAR_BITE_RADIUS = 58.0;
        public static final double BEAR_BITE_ARC_DEG = 70.0;
        public static final double BEAR_BITE_TIME = 0.25;
        public static final double BEAR_RETREAT_TIME = 0.9;
        public static final double BEAR_RETREAT_SPEED = 170.0;
        public static final double BEAR_RETREAT_DAMAGE_MULT = 1.25;
        public static final double BEAR_RECOVER_TIME = BOSS_RECOVERY_DURATION; // 2.0 giây đứng yên hồi mana
        public static final double BEAR_ATTACK_COOLDOWN = 0.8;
        public static final double BEAR_STUN_RECOVERY_COOLDOWN = 1.0;
        public static final double BEAR_HIT_STOP_TIME = 0.06;

        // Hệ số nổi điên Boss Gấu (máu <= 40% maxHP)
        public static final double BEAR_ENRAGE_HP_RATIO = 0.4;
        public static final double BEAR_ENRAGE_WINDUP_MULT = 0.65;
        public static final double BEAR_ENRAGE_LUNGE_SPEED_MULT = 1.2;
        public static final double BEAR_ENRAGE_RETREAT_MULT = 0.7;
        public static final double BEAR_ENRAGE_DOUBLE_LUNGE_CHANCE = 0.35;

        // Kỹ năng đặc biệt của Boss Gấu: "Lao lại đập đất" (Ground Slam)
        public static final double BEAR_SLAM_COOLDOWN = 10.0;            // Thời gian hồi chiêu Ground Slam (10.0s)
        public static final double BEAR_SLAM_ROAR_TIME = 0.85;           // Bước 1: Gầm khóa mục tiêu (Target Lock)
        public static final double BEAR_SLAM_CHARGE_SPEED = 340.0;       // Bước 2: Tốc độ phi nước đại cực nhanh
        public static final double BEAR_SLAM_CHARGE_MAX_DIST = 380.0;    // Tầm lao tối đa
        public static final double BEAR_SLAM_LEAP_TIME = 0.45;           // Bước 3: Nhảy lên lấy đà (The Slam Prep)
        public static final double BEAR_SLAM_LEAP_HEIGHT = 38.0;         // Độ cao nhảy parabol
        public static final double BEAR_SLAM_IMPACT_TIME = 0.35;         // Bước 4: Đập đất chấn động (Ground Impact)
        public static final double BEAR_SLAM_AOE_RADIUS = 115.0;         // Bán kính vùng đập AoE OverlapCircle
        public static final int    BEAR_SLAM_DAMAGE = 55;                // Sát thương diện rộng nặng nề
        public static final double BEAR_SLAM_KNOCKBACK_FORCE = 160.0;    // Lực hất văng (Knockback) rắn
        public static final double BEAR_SLAM_SHAKE_INTENSITY = 22.0;     // Độ rung camera
        public static final double BEAR_SLAM_RECOVERY_TIME = 1.5;        // Bước 5: Khựng lại mệt mỏi hồi sức (1.5s)

        // Cấp 3 Boss (Màn 1): Thái Cổ Cự Trăn & Kỹ năng Boss Rắn
        public static final int PYTHON_MAX_HP = 950;
        public static final double PYTHON_SPEED = 152.0;
        public static final int PYTHON_DAMAGE = 40;
        public static final int PYTHON_SEGMENTS = 20;
        public static final double PYTHON_SKILL_RANGE = 420.0;
        public static final double PYTHON_ROAR_TIME = 0.65;
        public static final double PYTHON_VENOM_RECOIL_TIME = 0.35;
        public static final double PYTHON_VENOM_MANA_COST = 35.0;
        public static final int PYTHON_VENOM_DAMAGE = 22;
        public static final int PYTHON_VENOM_DOT_DAMAGE = 4;
        public static final double PYTHON_VENOM_SPEED = 360.0;
        public static final double PYTHON_DASH_MANA_COST = 45.0;
        public static final double PYTHON_DASH_TIME = 0.45;
        public static final double PYTHON_DASH_SPEED = 380.0;
        public static final double PYTHON_TAIL_WHIP_RADIUS = 145.0;
        public static final int PYTHON_TAIL_WHIP_DAMAGE = 26;
        public static final double PYTHON_SKILL_COOLDOWN = 2.4;

        // Boss 1 Màn 2 (Đại Dương): Bạch Tuộc Cự Đại (Giant Octopus / Kraken)
        public static final int OCTOPUS_MAX_HP = 750;
        public static final double OCTOPUS_SPEED = 145.0;
        public static final int OCTOPUS_DAMAGE = 38;
        public static final double OCTOPUS_INK_MANA_COST = 40.0;
        public static final int OCTOPUS_INK_DAMAGE = 28;
        public static final double OCTOPUS_SKILL_COOLDOWN = 4.0;

        // Boss 2 Màn 2 (Đại Dương): Hải Long Cự Thần (Thần Thú Đại Dương Sâu)
        public static final int SWAMP_KING_MAX_HP = 1000;
        public static final double SWAMP_KING_SPEED = 145.0;
        public static final int SWAMP_KING_DAMAGE = 48;
        public static final double SWAMP_KING_WAVE_MANA_COST = 40.0;
        public static final int SWAMP_KING_WAVE_DAMAGE = 32;
        public static final double SWAMP_KING_SKILL_COOLDOWN = 4.2;

        // Boss Kết Màn / Đặc Biệt: Hư Không Thần Long (Rồng Thần Tối Thượng)
        public static final int VOID_DRAGON_MAX_HP = 1850;
        public static final double VOID_DRAGON_SPEED = 170.0;
        public static final int VOID_DRAGON_DAMAGE = 75;
    }

    // 6. Môi trường & Chu kỳ
    public static class Environment {
        public static final double DAY_NIGHT_DURATION = 200.0;
        public static final int CLOUD_COUNT = 7;
        public static final double CLOUD_SPEED = 22.0;
        public static final double PARALLAX_FACTOR = 0.15;
    }

    // 7. Đồ họa
    public static class Render {
        public static final int SHADOW_OFFSET_X = 5;
        public static final int SHADOW_OFFSET_Y = 7;
        public static final float SHADOW_ALPHA = 0.32f;
        public static final float TREE_OCCLUSION_ALPHA = 0.55f;
        public static final Color WATER_COLOR = new Color(29, 66, 75);
    }

    // 8. Hoạt ảnh & Trạng thái con mồi cấp thấp (Thỏ, Chuột, Bướm)
    public static class PreyAnim {
        // Tỉ lệ thu nhỏ tiền xử lý lúc nạp (Pre-scale)
        public static final double RABBIT_SCALE = 0.45;
        public static final double MOUSE_SCALE = 0.42;
        public static final double BUTTERFLY_SCALE = 0.50;

        // Thỏ (Rabbit)
        public static final double RABBIT_REST_MIN = 0.25;
        public static final double RABBIT_REST_MAX = 0.60;
        public static final double RABBIT_IDLE_FRAME_TIME = 0.60;
        public static final double RABBIT_HOP_DURATION = 0.50;
        public static final double RABBIT_HOP_FLEE_DURATION = 0.32;
        public static final double RABBIT_ARC_HEIGHT_NATIVE = 25.0;
        public static final double RABBIT_MOVE_START_P = 0.10;
        public static final double RABBIT_MOVE_END_P = 0.90;
        public static final double RABBIT_ALERT_RADIUS_MULT = 1.4;
        public static final double RABBIT_ALERT_DURATION = 0.15;
        public static final double RABBIT_SHADOW_SHRINK_PEAK = 0.25;

        // Chuột (Mouse)
        public static final double MOUSE_RUN_FRAME_TIME = 0.07;
        public static final double MOUSE_FLEE_FRAME_TIME = 0.05;
        public static final double MOUSE_PAUSE_MIN = 0.30;
        public static final double MOUSE_PAUSE_MAX = 0.80;
        public static final double MOUSE_PAUSE_INTERVAL_MIN = 2.0;
        public static final double MOUSE_PAUSE_INTERVAL_MAX = 5.0;
        public static final double MOUSE_SNIFF_BOB_AMP = 1.0;

        // Bướm (Butterfly)
        public static final int BUTTERFLY_VARIANTS = 7;
        public static final double BUTTERFLY_FREQ = 3.5;
        public static final double BUTTERFLY_FLEE_FREQ = 6.0;
        public static final int BUTTERFLY_FLAP_LEVELS = 6;
        public static final double BUTTERFLY_MIN_SCALE_X = 0.45;
        public static final double BUTTERFLY_MAX_SCALE_X = 1.0;
        public static final double BUTTERFLY_ALTITUDE_NATIVE = 44.0;
        public static final double BUTTERFLY_BOB_AMP_NATIVE = 8.0;
        public static final double BUTTERFLY_SPEED_OSC_AMP = 0.20;
        public static final double BUTTERFLY_HYSTERESIS_THRESHOLD = 0.25;

        // Ếch (Frog - Longer Parabolic Jump & Splash Effects)
        public static final double FROG_SCALE = 0.28;
        public static final double FROG_JUMP_DIST_WANDER = 85.0;
        public static final double FROG_JUMP_DIST_FLEE = 145.0;
        public static final double FROG_ARC_HEIGHT = 32.0;
        public static final double FROG_HOP_DURATION = 0.48;
        public static final double FROG_HOP_FLEE_DURATION = 0.36;
        public static final double FROG_REST_MIN = 0.70;
        public static final double FROG_REST_MAX = 1.30;
        public static final double FROG_FLEE_REST_MIN = 0.10;
        public static final double FROG_FLEE_REST_MAX = 0.20;
        public static final double FROG_SHADOW_SHRINK_PEAK = 0.50;
        public static final double FROG_SQUASH_LAND_X = 1.25;
        public static final double FROG_SQUASH_LAND_Y = 0.78;
        public static final double FROG_SWIM_KICK_DURATION = 0.36;
        public static final double FROG_SWIM_FLEE_DURATION = 0.24;
        public static final double FROG_SWIM_REST_MIN = 0.50;
        public static final double FROG_SWIM_REST_MAX = 1.00;
        public static final double FROG_WATER_BOB_AMP = 2.2;
        public static final double FROG_WATER_BOB_FREQ = 2.8;

        // Chung
        public static final double PREY_ANIM_VIEWPORT_PADDING = 100.0;
        public static final float PREY_HIDDEN_ALPHA = 0.60f;
    }

    // === PHAN 2: DIA HINH ===
    public static class Terrain {
        public static final double SPAWN_X = 0.0;
        public static final double SPAWN_Y = 0.0;

        // Map 1: Bụi rậm che tầm nhìn & bùn ven hồ
        public static final double PROP_COVER_BUSH_RADIUS = 85.0;
        public static final double BUSH_CLOSE_DETECT_RADIUS = 105.0;
        public static final double MUD_SPEED_MULTIPLIER = 0.85;

        // Map 2: Dòng chảy biển (CurrentField / CurrentZone), Xoáy nước, Tảo bẹ, Bong bóng & Sinh vật biển
        public static final double CURRENT_FAST_THRESHOLD = 0.56;
        public static final double CURRENT_SLOW_THRESHOLD = 0.34;
        public static final double WHIRLPOOL_THRESHOLD = 0.22;
        public static final float CURRENT_FAST_MULTIPLIER = 1.4f;
        public static final float CURRENT_SLOW_MULTIPLIER = 0.6f;
        public static final double CURRENT_FAST_PUSH_SPEED = 45.0;
        public static final double CURRENT_SLOW_PUSH_SPEED = 25.0;
        public static final double KELP_SPEED_MULTIPLIER = 0.90;
        public static final double PROP_KELP_RADIUS = 62.0;
        public static final double BUBBLE_VENT_RADIUS = 32.0;
        public static final double BUBBLE_VENT_STAMINA_REGEN = 18.0;
        public static final double BUBBLE_VENT_SPEED_BOOST = 1.18;
        public static final int JELLYFISH_TARGET_COUNT = 5;
        public static final int JELLYFISH_DAMAGE = 10;
        public static final double JELLYFISH_STUN_DURATION = 0.40;
        public static final int JELLYFISH_EXP = 8;

        // Map 3: Núi lửa (VolcanoStage / LavaField / ThermalVent)
        public static final double LAVA_THRESHOLD = 0.62;
        public static final double LAVA_SPAWN_SAFE_RADIUS = 320.0;
        public static final double LAVA_SAFE_FADE_RADIUS = 80.0;
        public static final double VOLCANIC_ROCK_DENSITY = 0.022;
        public static final double PROP_VOLCANIC_ROCK_RADIUS = 26.0;
        public static final int LAVA_DAMAGE = 7;
        public static final double LAVA_TICK_INTERVAL = 0.70;
        public static final double LAVA_BURN_FLASH_DURATION = 0.45;
        public static final double THERMAL_VENT_RADIUS = 34.0;
        public static final int THERMAL_VENT_DAMAGE = 6;
        public static final double THERMAL_VENT_TICK_INTERVAL = 0.55;
    }
}
