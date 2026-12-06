package com.snakearena.render;

import com.snakearena.core.Config;
import com.snakearena.core.FastNoise;
import com.snakearena.entity.AISnake;
import com.snakearena.entity.Boss;
import com.snakearena.entity.Crocodile;
import com.snakearena.entity.PlayerSnake;
import com.snakearena.entity.Prey;
import com.snakearena.stage.Stage;
import com.snakearena.stage.StageRegistry;
import com.snakearena.world.Chunk;
import com.snakearena.world.CoralReef;
import com.snakearena.world.CurrentZone;
import com.snakearena.world.GrassPatch;
import com.snakearena.world.LavaField;
import com.snakearena.world.WorldProp;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.Collections;
import java.util.List;

/**
 * Minimap pixel-art sinh thái có chiều sâu 3D và bộ đệm địa hình tối ưu 60 FPS.
 * - Khung vát góc 3D đổ bóng ngoài, đinh tán pixel và viền nhấn tự đổi theo Stage.
 * - Nền địa hình thật lấy mẫu vào BufferedImage 56x56 (phóng Nearest-Neighbor),
 *   chỉ dựng lại khi người chơi di chuyển > 20px, đổi màn chơi hoặc sau mỗi 0.15s.
 * - Phân cấp biểu tượng thực thể rõ nét (Con mồi, Cá sấu, Rắn AI, Boss + mũi tên biên, Người chơi).
 */
public final class MinimapRenderer {

    // =========================================================================
    // KÍCH THƯỚC KHUNG & TỶ LỆ BẢN ĐỒ
    // =========================================================================
    public static final int FRAME_SIZE = 152;
    public static final int BEZEL = 10;
    public static final int MAP_SIZE = FRAME_SIZE - BEZEL * 2; // 132x132 viewport
    public static final int CHAMFER_OUTER = 7;
    public static final int CHAMFER_INNER = 6;
    public static final int SHADOW_PAD = 6;

    private static final int STRIP_W = 116;
    private static final int STRIP_H = 15;

    public static final int TERRAIN_BUF_SIZE = 56;
    private static final int TERRAIN_OVERSCAN_PX = 2;
    private static final int VISIBLE_SAMPLES = TERRAIN_BUF_SIZE - TERRAIN_OVERSCAN_PX * 2; // 52
    public static final double WORLD_RANGE = 1050.0;
    private static final double REBAKE_MOVE_DIST_SQ = 20.0 * 20.0;
    private static final double REBAKE_INTERVAL_SEC = 0.15;

    // =========================================================================
    // BẢNG MÀU ĐỊA HÌNH TỐI DỊU ĐỘ TƯƠNG PHẢN CAO (0xRRGGBB)
    // =========================================================================
    // Map 1: Thảo Nguyên
    private static final int COL_M1_GRASS_DEEP   = 0x243E22;
    private static final int COL_M1_GRASS_MID    = 0x2D4B28;
    private static final int COL_M1_GRASS_LIGHT  = 0x36572E;
    private static final int COL_M1_EARTH        = 0x3E4A2A;
    private static final int COL_M1_SHORE_INNER  = 0x7B7558;
    private static final int COL_M1_SHORE_OUTER  = 0x5F6E52;
    private static final int COL_M1_WATER_SHAL   = 0x236D82;
    private static final int COL_M1_WATER_MID    = 0x185468;
    private static final int COL_M1_WATER_DEEP   = 0x103D4F;
    private static final int COL_M1_BUSH_DARK    = 0x102313;
    private static final int COL_M1_BUSH_MID     = 0x17331B;
    private static final int COL_M1_BUSH_HIGH    = 0x204724;
    private static final int COL_M1_TREE         = 0x122916;
    private static final int COL_M1_STONE        = 0x464D57;
    private static final int COL_M1_CAVE_CORE    = 0x0F1218;
    private static final int COL_M1_CAVE_RIM     = 0x5B4F43;

    // Map 2: Đại Dương
    private static final int COL_M2_OCEAN_DEEP   = 0x082438;
    private static final int COL_M2_OCEAN_MID    = 0x0D344F;
    private static final int COL_M2_OCEAN_SHAL   = 0x175570;
    private static final int COL_M2_CURRENT      = 0x1A6280;
    private static final int COL_M2_SHORE_WET    = 0x8B754B;
    private static final int COL_M2_SAND         = 0xCBAF6E;
    private static final int COL_M2_ISLAND_GREEN = 0x2D6B40;
    private static final int COL_M2_REEF_EDGE    = 0x112A3B;
    private static final int COL_M2_REEF_WARM    = 0x7A3F68;
    private static final int COL_M2_REEF_TEAL    = 0x2B6E75;

    // Map 3: Núi Lửa
    private static final int COL_M3_BASALT_DARK  = 0x19161D;
    private static final int COL_M3_BASALT_MID   = 0x242029;
    private static final int COL_M3_BASALT_ASH   = 0x2F2933;
    private static final int COL_M3_SCORCHED     = 0x3D1C14;
    private static final int COL_M3_LAVA_RIM     = 0xB91C1C;
    private static final int COL_M3_LAVA_MID     = 0xEA580C;
    private static final int COL_M3_LAVA_CORE    = 0xFDBA74;
    private static final int COL_M3_ROCK_EDGE    = 0x131016;
    private static final int COL_M3_ROCK_LIGHT   = 0x4B424F;

    // =========================================================================
    // MÀU KHUNG, THỰC THỂ & LUT CẤP PHÁT SẴN (ZERO-GC)
    // =========================================================================
    private static final Color COL_OUTLINE         = new Color(9, 13, 20);
    private static final Color COL_ENTITY_OUTLINE  = new Color(26, 7, 7);
    private static final Color COL_PREY_OUTLINE    = new Color(10, 22, 24);
    private static final Color COL_PREY_FILL       = new Color(110, 231, 183);

    private static final Color COL_CROC_FILL       = new Color(251, 146, 60);
    private static final Color COL_CROC_CORE       = new Color(254, 215, 170);

    private static final Color COL_AI_FILL         = new Color(239, 68, 68);
    private static final Color COL_AI_HIGHLIGHT    = new Color(249, 115, 22);

    private static final Color COL_PLAYER_OUTLINE  = new Color(15, 23, 42);
    private static final Color COL_PLAYER_FILL     = new Color(253, 224, 71);
    private static final Color COL_PLAYER_SHADE    = new Color(234, 179, 8);

    private static final Color COL_HIDDEN_OUTLINE  = new Color(15, 41, 30);
    private static final Color COL_HIDDEN_FILL     = new Color(167, 243, 208, 200);
    private static final Color COL_HIDDEN_SHADE    = new Color(110, 231, 183, 200);

    private static final Color COL_BOSS_ARROW_FILL = new Color(239, 68, 68);
    private static final Color COL_BOSS_ARROW_HIGH = new Color(252, 165, 165);

    private static final Color COL_COMPASS_TEXT    = new Color(203, 213, 225);
    private static final Color COL_COMPASS_OUTLINE = new Color(8, 12, 18, 235);
    private static final Color COL_COORD_SHADOW    = new Color(4, 8, 14, 150);
    private static final Color COL_COORD_BG        = new Color(11, 17, 28, 235);
    private static final Color COL_COORD_TEXT      = new Color(248, 250, 252);
    private static final Color COL_COORD_HI        = new Color(255, 255, 255, 36);

    private static final BasicStroke STROKE_1 = new BasicStroke(1.0f);
    private static final BasicStroke STROKE_1_5 = new BasicStroke(1.5f);

    private static final int LUT_SIZE = 16;
    private static final Color[] BOSS_RING_LUT    = new Color[LUT_SIZE];
    private static final Color[] BOSS_GLOW_LUT    = new Color[LUT_SIZE];
    private static final Color[] STEALTH_RING_LUT = new Color[LUT_SIZE];
    private static final BufferedImage BOSS_SKULL_SPRITE = createSkullSprite();

    static {
        for (int i = 0; i < LUT_SIZE; i++) {
            float t = (float) i / (LUT_SIZE - 1);
            int ringAlpha = Math.round((1.0f - t) * 195.0f);
            int glowAlpha = Math.round((0.35f + 0.45f * (float) Math.sin(t * Math.PI)) * 120.0f);
            int stealthAlpha = Math.round((0.35f + 0.45f * (float) Math.sin(t * Math.PI)) * 165.0f);
            BOSS_RING_LUT[i]    = new Color(249, 115, 22, Math.max(0, Math.min(255, ringAlpha)));
            BOSS_GLOW_LUT[i]    = new Color(239, 68, 68, Math.max(0, Math.min(255, glowAlpha)));
            STEALTH_RING_LUT[i] = new Color(110, 231, 183, Math.max(0, Math.min(255, stealthAlpha)));
        }
    }

    // =========================================================================
    // TRẠNG THÁI CACHE ĐỊA HÌNH, KHUNG & BỘ ĐỆM VẼ ZERO-GC
    // =========================================================================
    private List<Chunk> syncedActiveChunks = Collections.emptyList();
    private List<Crocodile> syncedCrocodiles = Collections.emptyList();
    private int syncedStageId = 1;

    private final BufferedImage terrainBuffer = new BufferedImage(TERRAIN_BUF_SIZE, TERRAIN_BUF_SIZE, BufferedImage.TYPE_INT_RGB);
    private final int[] terrainPixels = ((DataBufferInt) terrainBuffer.getRaster().getDataBuffer()).getData();
    private final byte[] terrainMask = new byte[TERRAIN_BUF_SIZE * TERRAIN_BUF_SIZE];

    private boolean terrainCacheValid = false;
    private int cachedStageId = -1;
    private FastNoise cachedNoise = null;
    private double lastBakeX = Double.NaN;
    private double lastBakeY = Double.NaN;
    private double lastBakeTime = -1.0;

    private BufferedImage cachedFrameImage = null;
    private BufferedImage cachedOverlayImage = null;
    private int cachedVisualStageId = -1;
    private Color cachedAccentColor = new Color(61, 194, 120);
    private Color cachedStripBorderColor = new Color(36, 120, 74);

    // Mảng đa giác tái sử dụng cho mũi tên người chơi & mũi tên chỉ hướng Boss
    private final double[] playerBaseX = { 6.0, -4.5, -2.0, -4.5 };
    private final double[] playerBaseY = { 0.0, -4.5,  0.0,  4.5 };
    private final int[] polyX = new int[8];
    private final int[] polyY = new int[8];
    private final Polygon innerClipPoly = createOctagon(0, 0, MAP_SIZE, MAP_SIZE, CHAMFER_INNER);

    private int lastCoordX = Integer.MIN_VALUE;
    private int lastCoordY = Integer.MIN_VALUE;
    private String cachedCoordText = "X:0 Y:0";

    /**
     * Đồng bộ danh sách chunk đang hoạt động, cá sấu và stageId từ renderWorldLayers().
     */
    public void syncWorldContext(List<Chunk> activeChunks, List<Crocodile> crocodiles, int stageId) {
        this.syncedActiveChunks = (activeChunks != null) ? activeChunks : Collections.emptyList();
        this.syncedCrocodiles = (crocodiles != null) ? crocodiles : Collections.emptyList();
        this.syncedStageId = stageId;
    }

    /**
     * Vẽ toàn bộ Minimap ở góc trên bên phải màn hình.
     */
    public void render(Graphics2D g, int viewW, int viewH,
                       PlayerSnake player, List<AISnake> aiSnakes, List<Boss> bosses, List<Prey> preys,
                       double time) {
        if (player == null) return;

        Stage stage = StageRegistry.get(syncedStageId);
        int stageId = stage.getId();

        if (stageId != cachedVisualStageId || cachedFrameImage == null || cachedOverlayImage == null) {
            Color accent = resolveAccentColor(stage);
            rebuildStageVisuals(stageId, accent);
        }

        updateTerrainCacheIfNeeded(player, stage, time);

        int x = Math.max(8, viewW - FRAME_SIZE - 14);
        int y = 66;
        int mapX = x + BEZEL;
        int mapY = y + BEZEL;
        int cx = mapX + MAP_SIZE / 2;
        int cy = mapY + MAP_SIZE / 2;
        double scale = (MAP_SIZE * 0.5) / WORLD_RANGE;

        // Lưu trạng thái Graphics2D
        Shape prevClip = g.getClip();
        Stroke prevStroke = g.getStroke();
        Composite prevComp = g.getComposite();
        Font prevFont = g.getFont();
        AffineTransform prevTx = g.getTransform();
        Object prevInterp = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        Object prevAA = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        Object prevTextAA = g.getRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING);

        // 1. Khung cắt bát giác bên trong để vẽ nền địa hình + thực thể
        innerClipPoly.translate(mapX, mapY);
        g.clip(innerClipPoly);
        innerClipPoly.translate(-mapX, -mapY);

        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        // Dịch chuyển mượt phần đệm overscan giữa các lần rebake (không giật pixel)
        int overscanScreen = Math.max(2, (int) Math.round(MAP_SIZE * ((double) TERRAIN_OVERSCAN_PX / VISIBLE_SAMPLES)));
        int shiftX = (int) Math.round((lastBakeX - player.getX()) * scale);
        int shiftY = (int) Math.round((lastBakeY - player.getY()) * scale);
        int drawSpan = MAP_SIZE + overscanScreen * 2;
        g.drawImage(terrainBuffer, mapX - overscanScreen + shiftX, mapY - overscanScreen + shiftY, drawSpan, drawSpan, null);

        // 2. Lớp chiều sâu bên trong: inner shadow/vignette + lưới mảnh + vòng tầm nhìn
        g.drawImage(cachedOverlayImage, mapX, mapY, null);

        // 3. Biểu tượng thực thể (theo thứ tự từ thấp tới cao, mọi biểu tượng đều có viền tối 1px)
        drawPreyMarkers(g, cx, cy, mapX, mapY, player, preys, scale);
        drawCrocodileMarkers(g, cx, cy, mapX, mapY, player, syncedCrocodiles, scale);
        drawAISnakeMarkers(g, cx, cy, mapX, mapY, player, aiSnakes, scale);
        drawInRangeBossMarkers(g, cx, cy, mapX, mapY, player, bosses, scale, time);
        drawPlayerMarker(g, cx, cy, player, time);

        // Khôi phục clip trước khi vẽ khung 3D đè gọn lên mép vát
        g.setClip(prevClip);

        // 4. Khung viền 3D + bóng đổ ngoài + đinh tán + viền nhấn theo Map
        g.drawImage(cachedFrameImage, x, y, null);

        // 5. Ký hiệu la bàn N / E / S / W sát mép trong
        drawCompassLabels(g, mapX, mapY);

        // 6. Mũi tên đỏ ghim mép khung khi Boss đang sống nằm ngoài tầm minimap
        drawOffscreenBossArrows(g, cx, cy, mapX, mapY, player, bosses, scale, time);

        // 7. Dải nhãn tọa độ X, Y gọn ở cạnh dưới theo đúng font pixel dự án
        drawCoordinateStrip(g, x, y, player);

        // Khôi phục Graphics2D
        g.setTransform(prevTx);
        g.setFont(prevFont);
        g.setComposite(prevComp);
        g.setStroke(prevStroke);
        if (prevInterp != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, prevInterp);
        if (prevAA != null) g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, prevAA);
        if (prevTextAA != null) g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, prevTextAA);
    }

    // =========================================================================
    // DỰNG CACHE ĐỊA HÌNH THẬT (56x56 PIXEL BUFFER)
    // =========================================================================
    private void updateTerrainCacheIfNeeded(PlayerSnake player, Stage stage, double time) {
        int stageId = stage.getId();
        double px = player.getX();
        double py = player.getY();

        boolean stageChanged = (stageId != cachedStageId) || (cachedNoise == null);
        double dx = Double.isNaN(lastBakeX) ? Double.MAX_VALUE : (px - lastBakeX);
        double dy = Double.isNaN(lastBakeY) ? Double.MAX_VALUE : (py - lastBakeY);
        boolean movedEnough = (dx * dx + dy * dy) > REBAKE_MOVE_DIST_SQ;
        boolean timeElapsed = (lastBakeTime < 0.0) || (time < lastBakeTime) || ((time - lastBakeTime) >= REBAKE_INTERVAL_SEC);

        if (terrainCacheValid && !stageChanged && !movedEnough && !timeElapsed) {
            return;
        }

        if (stageChanged) {
            cachedNoise = new FastNoise(Config.World.SEED + (stageId - 1) * 7919);
            cachedStageId = stageId;
        }

        double worldPerPixel = (WORLD_RANGE * 2.0) / VISIBLE_SAMPLES;
        double halfSpan = (TERRAIN_BUF_SIZE * 0.5) * worldPerPixel;
        double originX = px - halfSpan;
        double originY = py - halfSpan;
        double worldSpan = TERRAIN_BUF_SIZE * worldPerPixel;

        boolean isWaterWorld = stage.isWaterWorld();
        boolean hasLava = stage.hasLava();

        for (int by = 0; by < TERRAIN_BUF_SIZE; by++) {
            double wy = originY + (by + 0.5) * worldPerPixel;
            int rowOffset = by * TERRAIN_BUF_SIZE;

            for (int bx = 0; bx < TERRAIN_BUF_SIZE; bx++) {
                double wx = originX + (bx + 0.5) * worldPerPixel;
                int idx = rowOffset + bx;

                if (isWaterWorld) {
                    double wp = Chunk.getWaterPotential(wx, wy, cachedNoise, stage);
                    if (wp > 0.0) {
                        terrainMask[idx] = 1;
                        double depthN = cachedNoise.noise2D(wx * 0.004, wy * 0.004);
                        if (wp < 0.065) {
                            terrainPixels[idx] = COL_M2_OCEAN_SHAL;
                        } else if (depthN < 0.38 || wp > 0.16) {
                            terrainPixels[idx] = COL_M2_OCEAN_DEEP;
                        } else {
                            terrainPixels[idx] = COL_M2_OCEAN_MID;
                        }
                    } else {
                        terrainMask[idx] = 0;
                        if (wp > -0.05) {
                            terrainPixels[idx] = COL_M2_SHORE_WET;
                        } else if (wp > -0.145) {
                            terrainPixels[idx] = COL_M2_SAND;
                        } else {
                            terrainPixels[idx] = COL_M2_ISLAND_GREEN;
                        }
                    }
                } else if (hasLava) {
                    double lp = LavaField.getLavaPotential(wx, wy, cachedNoise);
                    if (lp > 0.0) {
                        terrainMask[idx] = 2;
                        if (lp > 0.17) {
                            terrainPixels[idx] = COL_M3_LAVA_CORE;
                        } else if (lp > 0.06) {
                            terrainPixels[idx] = COL_M3_LAVA_MID;
                        } else {
                            terrainPixels[idx] = COL_M3_LAVA_RIM;
                        }
                    } else if (lp > -0.08) {
                        terrainMask[idx] = 0;
                        terrainPixels[idx] = COL_M3_SCORCHED;
                    } else {
                        terrainMask[idx] = 0;
                        double nBasalt = cachedNoise.noise2D(wx * 0.003, wy * 0.003);
                        boolean dither = ((bx + by) & 1) == 0;
                        if (nBasalt > 0.58) {
                            terrainPixels[idx] = dither ? COL_M3_BASALT_ASH : COL_M3_BASALT_MID;
                        } else if (nBasalt < 0.36) {
                            terrainPixels[idx] = COL_M3_BASALT_DARK;
                        } else {
                            terrainPixels[idx] = dither ? COL_M3_BASALT_MID : COL_M3_BASALT_DARK;
                        }
                    }
                } else {
                    // Map 1: Thảo Nguyên
                    double wp = Chunk.getWaterPotential(wx, wy, cachedNoise, stage);
                    if (wp > 0.0) {
                        terrainMask[idx] = 1;
                        if (wp > 0.14) {
                            terrainPixels[idx] = COL_M1_WATER_DEEP;
                        } else if (wp > 0.05) {
                            terrainPixels[idx] = COL_M1_WATER_MID;
                        } else {
                            terrainPixels[idx] = COL_M1_WATER_SHAL;
                        }
                    } else if (wp > -0.055) {
                        terrainMask[idx] = 0;
                        terrainPixels[idx] = COL_M1_SHORE_INNER;
                    } else if (wp > -0.095) {
                        terrainMask[idx] = 0;
                        terrainPixels[idx] = COL_M1_SHORE_OUTER;
                    } else {
                        terrainMask[idx] = 0;
                        double nBiome = cachedNoise.noise2D(wx * 0.0022, wy * 0.0022);
                        double nDetail = cachedNoise.noise2D(wx * 0.015, wy * 0.015);
                        boolean dither = ((bx + by) & 1) == 0;
                        if (nDetail > 0.62) {
                            terrainPixels[idx] = dither ? COL_M1_EARTH : COL_M1_GRASS_MID;
                        } else if (nBiome > 0.57) {
                            terrainPixels[idx] = dither ? COL_M1_GRASS_LIGHT : COL_M1_GRASS_MID;
                        } else if (nBiome < 0.38) {
                            terrainPixels[idx] = COL_M1_GRASS_DEEP;
                        } else {
                            terrainPixels[idx] = COL_M1_GRASS_MID;
                        }
                    }
                }
            }
        }

        // Phủ nhanh các cụm đặc trưng từ activeChunks (bụi cỏ ẩn nấp, rạn san hô, dòng chảy, đá núi lửa)
        stampChunkFeatures(originX, originY, worldSpan, worldPerPixel, isWaterWorld, hasLava);

        lastBakeX = px;
        lastBakeY = py;
        lastBakeTime = time;
        terrainCacheValid = true;
    }

    private void stampChunkFeatures(double originX, double originY, double worldSpan, double worldPerPixel,
                                    boolean isWaterWorld, boolean hasLava) {
        if (syncedActiveChunks == null || syncedActiveChunks.isEmpty()) return;

        double maxX = originX + worldSpan;
        double maxY = originY + worldSpan;
        double invWpp = 1.0 / worldPerPixel;

        for (int ci = 0; ci < syncedActiveChunks.size(); ci++) {
            Chunk chunk = syncedActiveChunks.get(ci);
            double cwx = chunk.getWorldX();
            double cwy = chunk.getWorldY();
            int cSize = chunk.getSize();
            if (cwx + cSize < originX - 300.0 || cwx > maxX + 300.0
                    || cwy + cSize < originY - 300.0 || cwy > maxY + 300.0) {
                continue;
            }

            if (isWaterWorld) {
                // Dòng chảy (tô nhẹ hơn mặt biển để dễ nhận biết hướng dòng)
                List<CurrentZone> zones = chunk.getCurrentZones();
                for (int zi = 0; zi < zones.size(); zi++) {
                    CurrentZone z = zones.get(zi);
                    int x0 = Math.max(0, (int) Math.floor((z.getX() - originX) * invWpp));
                    int y0 = Math.max(0, (int) Math.floor((z.getY() - originY) * invWpp));
                    int x1 = Math.min(TERRAIN_BUF_SIZE - 1, (int) Math.floor((z.getX() + z.getWidth() - originX) * invWpp));
                    int y1 = Math.min(TERRAIN_BUF_SIZE - 1, (int) Math.floor((z.getY() + z.getHeight() - originY) * invWpp));
                    for (int by = y0; by <= y1; by++) {
                        int row = by * TERRAIN_BUF_SIZE;
                        for (int bx = x0; bx <= x1; bx++) {
                            if (terrainMask[row + bx] == 1 && ((bx + by) & 1) == 0) {
                                terrainPixels[row + bx] = COL_M2_CURRENT;
                            }
                        }
                    }
                }

                // Rạn san hô Map 2
                List<CoralReef> reefs = chunk.getCoralReefs();
                for (int ri = 0; ri < reefs.size(); ri++) {
                    CoralReef reef = reefs.get(ri);
                    double rcx = reef.getCenterX();
                    double rcy = reef.getCenterY();
                    double rad = Math.max(reef.getRadiusX(), reef.getRadiusY());
                    if (rcx + rad < originX || rcx - rad > maxX || rcy + rad < originY || rcy - rad > maxY) {
                        continue;
                    }
                    int x0 = Math.max(0, (int) Math.floor((rcx - rad - originX) * invWpp));
                    int y0 = Math.max(0, (int) Math.floor((rcy - rad - originY) * invWpp));
                    int x1 = Math.min(TERRAIN_BUF_SIZE - 1, (int) Math.ceil((rcx + rad - originX) * invWpp));
                    int y1 = Math.min(TERRAIN_BUF_SIZE - 1, (int) Math.ceil((rcy + rad - originY) * invWpp));
                    for (int by = y0; by <= y1; by++) {
                        double wy = originY + (by + 0.5) * worldPerPixel;
                        int row = by * TERRAIN_BUF_SIZE;
                        for (int bx = x0; bx <= x1; bx++) {
                            if (terrainMask[row + bx] != 1) continue;
                            double wx = originX + (bx + 0.5) * worldPerPixel;
                            if (reef.contains(wx, wy)) {
                                terrainPixels[row + bx] = (((bx + by) & 1) == 0) ? COL_M2_REEF_WARM : COL_M2_REEF_TEAL;
                            }
                        }
                    }
                }
            } else if (hasLava) {
                // Đá chắn núi lửa Map 3
                List<WorldProp> props = chunk.getProps();
                for (int pi = 0; pi < props.size(); pi++) {
                    WorldProp p = props.get(pi);
                    if (p.getType() != WorldProp.Type.VOLCANIC_ROCK && p.getType() != WorldProp.Type.VOLCANO_SHELTER) continue;
                    int bx = (int) Math.floor((p.getX() - originX) * invWpp);
                    int by = (int) Math.floor((p.getY() - originY) * invWpp);
                    if (bx >= 1 && bx < TERRAIN_BUF_SIZE - 1 && by >= 1 && by < TERRAIN_BUF_SIZE - 1) {
                        int idx = by * TERRAIN_BUF_SIZE + bx;
                        if (terrainMask[idx] != 2) {
                            if (p.getType() == WorldProp.Type.VOLCANO_SHELTER) {
                                int colCore = 0xFF2DD4BF;
                                int colEdge = 0xFF115E59;
                                terrainPixels[idx] = colCore;
                                terrainPixels[idx - 1] = colEdge;
                                terrainPixels[idx + 1] = colEdge;
                                terrainPixels[idx - TERRAIN_BUF_SIZE] = colEdge;
                                terrainPixels[idx + TERRAIN_BUF_SIZE] = colEdge;
                            } else {
                                terrainPixels[idx] = COL_M3_ROCK_LIGHT;
                                terrainPixels[idx + 1] = COL_M3_ROCK_EDGE;
                                terrainPixels[idx + TERRAIN_BUF_SIZE] = COL_M3_ROCK_EDGE;
                            }
                        }
                    }
                }
            } else {
                // Map 1: Vùng cỏ ẩn nấp rộng (GrassPatch)
                List<GrassPatch> patches = chunk.getGrassPatches();
                for (int gi = 0; gi < patches.size(); gi++) {
                    GrassPatch patch = patches.get(gi);
                    double gcx = patch.getCenterX();
                    double gcy = patch.getCenterY();
                    double rad = Math.max(patch.getRadiusX(), patch.getRadiusY());
                    if (gcx + rad < originX || gcx - rad > maxX || gcy + rad < originY || gcy - rad > maxY) {
                        continue;
                    }
                    int x0 = Math.max(0, (int) Math.floor((gcx - rad - originX) * invWpp));
                    int y0 = Math.max(0, (int) Math.floor((gcy - rad - originY) * invWpp));
                    int x1 = Math.min(TERRAIN_BUF_SIZE - 1, (int) Math.ceil((gcx + rad - originX) * invWpp));
                    int y1 = Math.min(TERRAIN_BUF_SIZE - 1, (int) Math.ceil((gcy + rad - originY) * invWpp));
                    for (int by = y0; by <= y1; by++) {
                        double wy = originY + (by + 0.5) * worldPerPixel;
                        int row = by * TERRAIN_BUF_SIZE;
                        for (int bx = x0; bx <= x1; bx++) {
                            if (terrainMask[row + bx] != 0) continue;
                            double wx = originX + (bx + 0.5) * worldPerPixel;
                            if (patch.isInsideHidingZone(wx, wy)) {
                                terrainPixels[row + bx] = COL_M1_BUSH_MID;
                            } else if (patch.contains(wx, wy)) {
                                terrainPixels[row + bx] = COL_M1_BUSH_DARK;
                            }
                        }
                    }
                }

                // Map 1: Bụi rậm, cây, tường đá, hang động
                List<WorldProp> props = chunk.getProps();
                for (int pi = 0; pi < props.size(); pi++) {
                    WorldProp p = props.get(pi);
                    int bx = (int) Math.floor((p.getX() - originX) * invWpp);
                    int by = (int) Math.floor((p.getY() - originY) * invWpp);
                    if (bx < 1 || bx >= TERRAIN_BUF_SIZE - 1 || by < 1 || by >= TERRAIN_BUF_SIZE - 1) continue;
                    int idx = by * TERRAIN_BUF_SIZE + bx;

                    switch (p.getType()) {
                        case COVER_BUSH, BUSH -> {
                            if (terrainMask[idx] == 0) {
                                terrainPixels[idx] = COL_M1_BUSH_HIGH;
                                terrainPixels[idx - 1] = COL_M1_BUSH_DARK;
                                terrainPixels[idx + 1] = COL_M1_BUSH_DARK;
                                terrainPixels[idx - TERRAIN_BUF_SIZE] = COL_M1_BUSH_DARK;
                                terrainPixels[idx + TERRAIN_BUF_SIZE] = COL_M1_BUSH_DARK;
                            }
                        }
                        case TREE -> {
                            if (terrainMask[idx] == 0) {
                                terrainPixels[idx] = COL_M1_TREE;
                            }
                        }
                        case WALL, ROCK -> {
                            if (terrainMask[idx] == 0) {
                                terrainPixels[idx] = COL_M1_STONE;
                            }
                        }
                        case CAVE -> {
                            terrainPixels[idx] = COL_M1_CAVE_CORE;
                            terrainPixels[idx + 1] = COL_M1_CAVE_RIM;
                            terrainPixels[idx - TERRAIN_BUF_SIZE] = COL_M1_CAVE_RIM;
                        }
                        default -> {}
                    }
                }
            }
        }
    }

    // =========================================================================
    // VẼ KHUNG 3D & LỚP CHIỀU SÂU THEO TỪNG STAGE (PRE-BAKED)
    // =========================================================================
    private void rebuildStageVisuals(int stageId, Color accent) {
        this.cachedVisualStageId = stageId;
        this.cachedAccentColor = accent;
        this.cachedStripBorderColor = scaleColor(accent, 0.72f);

        // 1. Khung 3D vát góc có bóng đổ ngoài, viền đôi sáng/tối, 4 đinh tán & viền nhấn theo Map
        BufferedImage frame = new BufferedImage(FRAME_SIZE + SHADOW_PAD, FRAME_SIZE + SHADOW_PAD, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gf = frame.createGraphics();
        gf.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

        // Bóng đổ ngoài mềm nhiều tầng
        gf.setColor(new Color(4, 8, 14, 70));
        gf.fillPolygon(createOctagon(4, 5, FRAME_SIZE, FRAME_SIZE, CHAMFER_OUTER));
        gf.setColor(new Color(4, 8, 14, 110));
        gf.fillPolygon(createOctagon(2, 3, FRAME_SIZE, FRAME_SIZE, CHAMFER_OUTER));

        // Lớp vỏ kim loại đá tối vát góc
        gf.setColor(new Color(15, 23, 42));
        gf.fillPolygon(createOctagon(0, 0, FRAME_SIZE, FRAME_SIZE, CHAMFER_OUTER));

        // Thân khung xám thép trung tính
        gf.setColor(new Color(71, 85, 105));
        gf.fillPolygon(createOctagon(1, 1, FRAME_SIZE - 2, FRAME_SIZE - 2, CHAMFER_OUTER - 1));

        // Viền nổi khối 3D: cạnh sáng trên-trái
        gf.setColor(new Color(148, 163, 184));
        gf.drawLine(CHAMFER_OUTER, 1, FRAME_SIZE - CHAMFER_OUTER - 1, 1);
        gf.drawLine(1, CHAMFER_OUTER, 1, FRAME_SIZE - CHAMFER_OUTER - 1);
        gf.drawLine(1, CHAMFER_OUTER, CHAMFER_OUTER, 1);

        // Điểm bắt sáng specular trên-trái
        gf.setColor(new Color(203, 213, 225));
        gf.drawLine(CHAMFER_OUTER + 2, 2, FRAME_SIZE - CHAMFER_OUTER - 8, 2);
        gf.drawLine(2, CHAMFER_OUTER + 2, 2, FRAME_SIZE - CHAMFER_OUTER - 8);
        gf.fillRect(4, 18, 2, 4);

        // Viền nổi khối 3D: cạnh tối dưới-phải
        gf.setColor(new Color(30, 41, 59));
        gf.drawLine(CHAMFER_OUTER, FRAME_SIZE - 2, FRAME_SIZE - CHAMFER_OUTER - 1, FRAME_SIZE - 2);
        gf.drawLine(FRAME_SIZE - 2, CHAMFER_OUTER, FRAME_SIZE - 2, FRAME_SIZE - CHAMFER_OUTER - 1);
        gf.drawLine(FRAME_SIZE - CHAMFER_OUTER - 1, FRAME_SIZE - 2, FRAME_SIZE - 2, FRAME_SIZE - CHAMFER_OUTER - 1);

        // Bề mặt vát bên trong bezel
        gf.setColor(new Color(51, 65, 85));
        gf.fillPolygon(createOctagon(3, 3, FRAME_SIZE - 6, FRAME_SIZE - 6, CHAMFER_OUTER - 1));

        // Vạch chia nhỏ tinh tế trên khung (tạo chất bản đồ cổ điển gọn gàng)
        gf.setColor(new Color(30, 41, 59, 170));
        gf.fillRect(FRAME_SIZE / 2 - 1, 2, 2, 5);
        gf.fillRect(FRAME_SIZE / 2 - 1, FRAME_SIZE - 7, 2, 5);
        gf.fillRect(2, FRAME_SIZE / 2 - 1, 5, 2);
        gf.fillRect(FRAME_SIZE - 7, FRAME_SIZE / 2 - 1, 5, 2);

        // 4 đinh tán pixel ở 4 góc
        drawRivet(gf, 5, 5);
        drawRivet(gf, FRAME_SIZE - 9, 5);
        drawRivet(gf, 5, FRAME_SIZE - 9);
        drawRivet(gf, FRAME_SIZE - 9, FRAME_SIZE - 9);

        // Rãnh tối ôm quanh viền nhấn
        gf.setColor(scaleColor(accent, 0.35f));
        gf.fillPolygon(createOctagon(BEZEL - 4, BEZEL - 4, MAP_SIZE + 8, MAP_SIZE + 8, CHAMFER_INNER + 1));

        // Viền nhấn theo màu chủ đạo của Map
        gf.setColor(accent);
        gf.fillPolygon(createOctagon(BEZEL - 3, BEZEL - 3, MAP_SIZE + 6, MAP_SIZE + 6, CHAMFER_INNER + 1));

        // Sáng cạnh trên-trái của viền nhấn
        gf.setColor(brightenColor(accent, 0.35f));
        gf.drawLine(BEZEL - 3 + CHAMFER_INNER + 1, BEZEL - 3, BEZEL + MAP_SIZE + 3 - CHAMFER_INNER - 2, BEZEL - 3);
        gf.drawLine(BEZEL - 3, BEZEL - 3 + CHAMFER_INNER + 1, BEZEL - 3, BEZEL + MAP_SIZE + 3 - CHAMFER_INNER - 2);

        // Viền tối 1px sát mép bản đồ
        gf.setColor(new Color(8, 13, 20));
        gf.fillPolygon(createOctagon(BEZEL - 1, BEZEL - 1, MAP_SIZE + 2, MAP_SIZE + 2, CHAMFER_INNER));

        // Đục rỗng cửa sổ bản đồ bên trong
        gf.setComposite(AlphaComposite.Clear);
        gf.fillPolygon(createOctagon(BEZEL, BEZEL, MAP_SIZE, MAP_SIZE, CHAMFER_INNER));
        gf.dispose();
        this.cachedFrameImage = frame;

        // 2. Lớp chiều sâu bên trong: inner shadow/vignette + lưới mảnh + vòng tầm nhìn
        BufferedImage overlay = new BufferedImage(MAP_SIZE, MAP_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D go = overlay.createGraphics();
        go.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

        // Lưới chia tọa độ cực mảnh (4x4 ô)
        go.setColor(new Color(8, 14, 20, 42));
        int step = MAP_SIZE / 4;
        for (int i = 1; i <= 3; i++) {
            int pos = i * step;
            go.drawLine(pos, 0, pos, MAP_SIZE - 1);
            go.drawLine(0, pos, MAP_SIZE - 1, pos);
        }

        // Vòng tầm nhìn mờ đồng tâm
        Color ringCol = new Color(
                Math.min(255, accent.getRed() + 40),
                Math.min(255, accent.getGreen() + 40),
                Math.min(255, accent.getBlue() + 40),
                38
        );
        go.setColor(ringCol);
        int ocx = MAP_SIZE / 2;
        int ocy = MAP_SIZE / 2;
        int r1 = (int) Math.round(MAP_SIZE * 0.21);
        int r2 = (int) Math.round(MAP_SIZE * 0.41);
        go.drawOval(ocx - r1, ocy - r1, r1 * 2, r1 * 2);
        go.drawOval(ocx - r2, ocy - r2, r2 * 2, r2 * 2);

        // Bóng đổ trong (inner shadow / vignette) tạo chiều sâu lõm xuống
        int depth = 13;
        for (int d = 0; d < depth; d++) {
            float ratio = 1.0f - (float) d / depth;
            int alpha = Math.round(ratio * ratio * 110.0f);
            go.setColor(new Color(4, 8, 14, alpha));
            go.drawRect(d, d, MAP_SIZE - 1 - d * 2, MAP_SIZE - 1 - d * 2);
        }
        // Nhấn thêm bóng phía trên-trái để khớp hướng ánh sáng khung 3D
        for (int d = 0; d < 6; d++) {
            int alpha = (6 - d) * 14;
            go.setColor(new Color(3, 6, 12, alpha));
            go.drawLine(d, d, MAP_SIZE - 1 - d, d);
            go.drawLine(d, d, d, MAP_SIZE - 1 - d);
        }
        go.dispose();
        this.cachedOverlayImage = overlay;
    }

    private static void drawRivet(Graphics2D g, int rx, int ry) {
        g.setColor(new Color(20, 27, 38));
        g.fillRect(rx, ry, 4, 4);
        g.setColor(new Color(100, 116, 139));
        g.fillRect(rx + 1, ry + 1, 2, 2);
        g.setColor(new Color(226, 232, 240));
        g.fillRect(rx + 1, ry + 1, 1, 1);
    }

    // =========================================================================
    // VẼ BIỂU TƯỢNG THỰC THỂ THEO PHÂN CẤP (CÓ VIỀN TỐI 1PX)
    // =========================================================================
    private void drawPreyMarkers(Graphics2D g, int cx, int cy, int mapX, int mapY,
                                 PlayerSnake player, List<Prey> preys, double scale) {
        if (preys == null || preys.isEmpty()) return;
        int minX = mapX + 3, maxX = mapX + MAP_SIZE - 4;
        int minY = mapY + 3, maxY = mapY + MAP_SIZE - 4;
        double px = player.getX();
        double py = player.getY();

        for (int i = 0; i < preys.size(); i++) {
            Prey p = preys.get(i);
            if (!p.isAlive()) continue;
            int rx = (int) Math.round(cx + (p.getX() - px) * scale);
            int ry = (int) Math.round(cy + (p.getY() - py) * scale);
            if (rx < minX || rx > maxX || ry < minY || ry > maxY) continue;

            g.setColor(COL_PREY_OUTLINE);
            g.fillRect(rx - 1, ry - 1, 4, 4);
            g.setColor(COL_PREY_FILL);
            g.fillRect(rx, ry, 2, 2);
        }
    }

    private void drawCrocodileMarkers(Graphics2D g, int cx, int cy, int mapX, int mapY,
                                      PlayerSnake player, List<Crocodile> crocodiles, double scale) {
        if (crocodiles == null || crocodiles.isEmpty()) return;
        int minX = mapX + 5, maxX = mapX + MAP_SIZE - 5;
        int minY = mapY + 5, maxY = mapY + MAP_SIZE - 5;
        double px = player.getX();
        double py = player.getY();

        for (int i = 0; i < crocodiles.size(); i++) {
            Crocodile c = crocodiles.get(i);
            if (!c.isAlive()) continue;
            int rx = (int) Math.round(cx + (c.getX() - px) * scale);
            int ry = (int) Math.round(cy + (c.getY() - py) * scale);
            if (rx < minX || rx > maxX || ry < minY || ry > maxY) continue;

            // Hình thoi 7x7 viền tối 1px
            polyX[0] = rx;     polyY[0] = ry - 4;
            polyX[1] = rx + 4; polyY[1] = ry;
            polyX[2] = rx;     polyY[2] = ry + 4;
            polyX[3] = rx - 4; polyY[3] = ry;
            g.setColor(COL_ENTITY_OUTLINE);
            g.fillPolygon(polyX, polyY, 4);

            polyX[0] = rx;     polyY[0] = ry - 3;
            polyX[1] = rx + 3; polyY[1] = ry;
            polyX[2] = rx;     polyY[2] = ry + 3;
            polyX[3] = rx - 3; polyY[3] = ry;
            g.setColor(COL_CROC_FILL);
            g.fillPolygon(polyX, polyY, 4);

            g.setColor(COL_CROC_CORE);
            g.fillRect(rx, ry, 1, 1);
        }
    }

    private void drawAISnakeMarkers(Graphics2D g, int cx, int cy, int mapX, int mapY,
                                    PlayerSnake player, List<AISnake> aiSnakes, double scale) {
        if (aiSnakes == null || aiSnakes.isEmpty()) return;
        int minX = mapX + 5, maxX = mapX + MAP_SIZE - 5;
        int minY = mapY + 5, maxY = mapY + MAP_SIZE - 5;
        double px = player.getX();
        double py = player.getY();

        for (int i = 0; i < aiSnakes.size(); i++) {
            AISnake ai = aiSnakes.get(i);
            if (!ai.isAlive()) continue;
            int rx = (int) Math.round(cx + (ai.getX() - px) * scale);
            int ry = (int) Math.round(cy + (ai.getY() - py) * scale);
            if (rx < minX || rx > maxX || ry < minY || ry > maxY) continue;

            // Tam giác đỏ-cam viền tối 1px
            polyX[0] = rx;     polyY[0] = ry - 4;
            polyX[1] = rx + 4; polyY[1] = ry + 3;
            polyX[2] = rx - 4; polyY[2] = ry + 3;
            g.setColor(COL_ENTITY_OUTLINE);
            g.fillPolygon(polyX, polyY, 3);

            polyX[0] = rx;     polyY[0] = ry - 2;
            polyX[1] = rx + 2; polyY[1] = ry + 2;
            polyX[2] = rx - 2; polyY[2] = ry + 2;
            g.setColor(COL_AI_FILL);
            g.fillPolygon(polyX, polyY, 3);

            g.setColor(COL_AI_HIGHLIGHT);
            g.fillRect(rx, ry, 1, 2);
        }
    }

    private void drawInRangeBossMarkers(Graphics2D g, int cx, int cy, int mapX, int mapY,
                                        PlayerSnake player, List<Boss> bosses, double scale, double time) {
        if (bosses == null || bosses.isEmpty()) return;
        int minBoundX = mapX + 8;
        int minBoundY = mapY + 8;
        int maxBoundX = mapX + MAP_SIZE - 8;
        int maxBoundY = mapY + MAP_SIZE - 8;
        double px = player.getX();
        double py = player.getY();

        double cycle = (time * 1.1) % 1.0;
        int lutIdx = Math.max(0, Math.min(LUT_SIZE - 1, (int) (cycle * (LUT_SIZE - 1))));
        int pulseR = 8 + (int) Math.round(cycle * 7.0);

        for (int i = 0; i < bosses.size(); i++) {
            Boss boss = bosses.get(i);
            if (!boss.isAlive()) continue;
            int rx = (int) Math.round(cx + (boss.getX() - px) * scale);
            int ry = (int) Math.round(cy + (boss.getY() - py) * scale);

            if (rx < minBoundX || rx > maxBoundX || ry < minBoundY || ry > maxBoundY) {
                continue;
            }

            // Vòng sóng cảnh báo nhấp nháy
            g.setColor(BOSS_GLOW_LUT[lutIdx]);
            g.fillOval(rx - 8, ry - 8, 16, 16);

            g.setStroke(STROKE_1_5);
            g.setColor(BOSS_RING_LUT[lutIdx]);
            g.drawOval(rx - pulseR, ry - pulseR, pulseR * 2, pulseR * 2);
            g.setStroke(STROKE_1);

            // Biểu tượng đầu lâu pixel 13x13
            g.drawImage(BOSS_SKULL_SPRITE, rx - 6, ry - 6, null);
        }
    }

    private void drawPlayerMarker(Graphics2D g, int cx, int cy, PlayerSnake player, double time) {
        boolean hidden = player.isHidden();
        if (hidden) {
            double cycle = (time * 1.6) % 1.0;
            int lutIdx = Math.max(0, Math.min(LUT_SIZE - 1, (int) (cycle * (LUT_SIZE - 1))));
            g.setStroke(STROKE_1);
            g.setColor(STEALTH_RING_LUT[lutIdx]);
            g.drawOval(cx - 7, cy - 7, 14, 14);
        }

        double angle = player.getAngle();
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);

        // Viền tối 1px bằng cách phình mũi tên ra nhẹ
        for (int i = 0; i < 4; i++) {
            double bx = playerBaseX[i] * 1.28;
            double by = playerBaseY[i] * 1.28;
            polyX[i] = cx + (int) Math.round(bx * cos - by * sin);
            polyY[i] = cy + (int) Math.round(bx * sin + by * cos);
        }
        g.setColor(hidden ? COL_HIDDEN_OUTLINE : COL_PLAYER_OUTLINE);
        g.fillPolygon(polyX, polyY, 4);

        // Thân mũi tên chính
        for (int i = 0; i < 4; i++) {
            double bx = playerBaseX[i];
            double by = playerBaseY[i];
            polyX[i] = cx + (int) Math.round(bx * cos - by * sin);
            polyY[i] = cy + (int) Math.round(bx * sin + by * cos);
        }
        g.setColor(hidden ? COL_HIDDEN_FILL : COL_PLAYER_FILL);
        g.fillPolygon(polyX, polyY, 4);

        // Điểm nhấn lõi nhỏ
        g.setColor(hidden ? COL_HIDDEN_SHADE : COL_PLAYER_SHADE);
        g.fillRect(cx - 1, cy - 1, 2, 2);
    }

    // =========================================================================
    // KÝ HIỆU HƯỚNG, MŨI TÊN BOSS NGOÀI TẦM & NHÃN TỌA ĐỘ
    // =========================================================================
    private void drawCompassLabels(Graphics2D g, int mapX, int mapY) {
        int midX = mapX + MAP_SIZE / 2;
        int midY = mapY + MAP_SIZE / 2;

        g.setFont(LayeredRenderer.FONT_PIXEL_NUMBER);
        FontMetrics fm = g.getFontMetrics();

        // N
        int nw = fm.stringWidth("N");
        LayeredRenderer.drawOutlinedPixelString(g, "N", midX - nw / 2, mapY + 10,
                COL_COMPASS_TEXT, COL_COMPASS_OUTLINE, LayeredRenderer.FONT_PIXEL_NUMBER, LayeredRenderer.FONT_SMALL_BOLD);
        // S
        int sw = fm.stringWidth("S");
        LayeredRenderer.drawOutlinedPixelString(g, "S", midX - sw / 2, mapY + MAP_SIZE - 4,
                COL_COMPASS_TEXT, COL_COMPASS_OUTLINE, LayeredRenderer.FONT_PIXEL_NUMBER, LayeredRenderer.FONT_SMALL_BOLD);
        // W
        LayeredRenderer.drawOutlinedPixelString(g, "W", mapX + 6, midY + 3,
                COL_COMPASS_TEXT, COL_COMPASS_OUTLINE, LayeredRenderer.FONT_PIXEL_NUMBER, LayeredRenderer.FONT_SMALL_BOLD);
        // E
        int ew = fm.stringWidth("E");
        LayeredRenderer.drawOutlinedPixelString(g, "E", mapX + MAP_SIZE - ew - 6, midY + 3,
                COL_COMPASS_TEXT, COL_COMPASS_OUTLINE, LayeredRenderer.FONT_PIXEL_NUMBER, LayeredRenderer.FONT_SMALL_BOLD);
    }

    private void drawOffscreenBossArrows(Graphics2D g, int cx, int cy, int mapX, int mapY,
                                         PlayerSnake player, List<Boss> bosses, double scale, double time) {
        if (bosses == null || bosses.isEmpty()) return;
        int minBoundX = mapX + 8;
        int minBoundY = mapY + 8;
        int maxBoundX = mapX + MAP_SIZE - 8;
        int maxBoundY = mapY + MAP_SIZE - 8;
        double px = player.getX();
        double py = player.getY();

        double pulseScale = 1.0 + 0.14 * Math.sin(time * 7.5);
        double halfInset = (MAP_SIZE * 0.5) - 2.0;

        for (int i = 0; i < bosses.size(); i++) {
            Boss boss = bosses.get(i);
            if (!boss.isAlive()) continue;

            double dx = boss.getX() - px;
            double dy = boss.getY() - py;
            int rx = (int) Math.round(cx + dx * scale);
            int ry = (int) Math.round(cy + dy * scale);
            if (rx >= minBoundX && rx <= maxBoundX && ry >= minBoundY && ry <= maxBoundY) {
                continue;
            }

            double dist = Math.hypot(dx, dy);
            if (dist < 1e-4) continue;
            double ux = dx / dist;
            double uy = dy / dist;

            // Chiếu tia từ tâm ra sát mép hình bát giác bên trong khung
            double tx = (Math.abs(ux) > 1e-6) ? (halfInset / Math.abs(ux)) : Double.MAX_VALUE;
            double ty = (Math.abs(uy) > 1e-6) ? (halfInset / Math.abs(uy)) : Double.MAX_VALUE;
            double tEdge = Math.min(tx, ty);
            double octCornerLimit = (MAP_SIZE - CHAMFER_INNER - 2) * 0.7071;
            double diagSum = Math.abs(ux) + Math.abs(uy);
            if (diagSum > 1e-6) {
                tEdge = Math.min(tEdge, (octCornerLimit * 1.4142) / diagSum);
            }

            int ax = cx + (int) Math.round(ux * tEdge);
            int ay = cy + (int) Math.round(uy * tEdge);

            // Mũi tên hướng ra phía Boss
            double perpX = -uy;
            double perpY = ux;
            double tip = 5.5 * pulseScale;
            double back = -3.5 * pulseScale;
            double wing = 4.5 * pulseScale;

            // Viền tối 1px
            polyX[0] = ax + (int) Math.round(ux * (tip + 1.5));
            polyY[0] = ay + (int) Math.round(uy * (tip + 1.5));
            polyX[1] = ax + (int) Math.round(ux * (back - 1.2) + perpX * (wing + 1.4));
            polyY[1] = ay + (int) Math.round(uy * (back - 1.2) + perpY * (wing + 1.4));
            polyX[2] = ax + (int) Math.round(ux * (back - 1.2) - perpX * (wing + 1.4));
            polyY[2] = ay + (int) Math.round(uy * (back - 1.2) - perpY * (wing + 1.4));
            g.setColor(COL_ENTITY_OUTLINE);
            g.fillPolygon(polyX, polyY, 3);

            // Thân mũi tên đỏ rực
            polyX[0] = ax + (int) Math.round(ux * tip);
            polyY[0] = ay + (int) Math.round(uy * tip);
            polyX[1] = ax + (int) Math.round(ux * back + perpX * wing);
            polyY[1] = ay + (int) Math.round(uy * back + perpY * wing);
            polyX[2] = ax + (int) Math.round(ux * back - perpX * wing);
            polyY[2] = ay + (int) Math.round(uy * back - perpY * wing);
            g.setColor(COL_BOSS_ARROW_FILL);
            g.fillPolygon(polyX, polyY, 3);

            g.setColor(COL_BOSS_ARROW_HIGH);
            g.fillRect(ax - 1, ay - 1, 2, 2);
        }
    }

    private void drawCoordinateStrip(Graphics2D g, int frameX, int frameY, PlayerSnake player) {
        int ix = (int) Math.round(player.getX());
        int iy = (int) Math.round(player.getY());
        if (ix != lastCoordX || iy != lastCoordY) {
            lastCoordX = ix;
            lastCoordY = iy;
            cachedCoordText = "X:" + ix + " Y:" + iy;
        }

        int sx = frameX + (FRAME_SIZE - STRIP_W) / 2;
        int sy = frameY + FRAME_SIZE - 3;

        g.setColor(COL_COORD_SHADOW);
        g.fillRect(sx + 2, sy + 2, STRIP_W, STRIP_H);

        g.setColor(COL_COORD_BG);
        g.fillRect(sx, sy, STRIP_W, STRIP_H);

        g.setColor(cachedStripBorderColor);
        g.drawRect(sx, sy, STRIP_W - 1, STRIP_H - 1);

        g.setColor(COL_COORD_HI);
        g.drawLine(sx + 1, sy + 1, sx + STRIP_W - 2, sy + 1);

        Font chosen = (LayeredRenderer.FONT_PIXEL_NUMBER.canDisplayUpTo(cachedCoordText) == -1)
                ? LayeredRenderer.FONT_PIXEL_NUMBER
                : LayeredRenderer.FONT_SMALL_BOLD;
        g.setFont(chosen);
        FontMetrics fm = g.getFontMetrics();
        int tw = fm.stringWidth(cachedCoordText);
        int tx = sx + (STRIP_W - tw) / 2;
        int ty = sy + 11;
        LayeredRenderer.drawOutlinedPixelString(g, cachedCoordText, tx, ty,
                COL_COORD_TEXT, LayeredRenderer.HUD_TEXT_OUTLINE,
                LayeredRenderer.FONT_PIXEL_NUMBER, LayeredRenderer.FONT_SMALL_BOLD);
    }

    // =========================================================================
    // HÀM TIỆN ÍCH HÌNH HỌC, MÀU SẮC & SPRITE ĐẦU LÂU PIXEL
    // =========================================================================
    private static Color resolveAccentColor(Stage stage) {
        if (stage == null) {
            return new Color(61, 194, 120);
        }
        // Thảo Nguyên ưu tiên tông xanh lục sinh thái để đồng bộ rừng/thảm cỏ trên minimap
        if (stage.hasMeadowVegetation() && !stage.isWaterWorld() && !stage.hasLava()) {
            Color bg = stage.getBackgroundColor();
            return new Color(
                    Math.min(255, bg.getRed() + 14),
                    Math.min(255, bg.getGreen() + 96),
                    Math.min(255, bg.getBlue() + 58)
            );
        }
        Color stageAccent = stage.getAccentColor();
        return (stageAccent != null) ? stageAccent : new Color(61, 194, 120);
    }

    private static Color scaleColor(Color c, float factor) {
        int r = Math.max(0, Math.min(255, Math.round(c.getRed() * factor)));
        int g = Math.max(0, Math.min(255, Math.round(c.getGreen() * factor)));
        int b = Math.max(0, Math.min(255, Math.round(c.getBlue() * factor)));
        return new Color(r, g, b);
    }

    private static Color brightenColor(Color c, float amount) {
        int r = Math.min(255, Math.round(c.getRed() + (255 - c.getRed()) * amount));
        int g = Math.min(255, Math.round(c.getGreen() + (255 - c.getGreen()) * amount));
        int b = Math.min(255, Math.round(c.getBlue() + (255 - c.getBlue()) * amount));
        return new Color(r, g, b);
    }

    private static Polygon createOctagon(int x, int y, int w, int h, int cut) {
        int[] xs = { x + cut, x + w - cut, x + w, x + w, x + w - cut, x + cut, x, x };
        int[] ys = { y, y, y + cut, y + h - cut, y + h, y + h, y + h - cut, y + cut };
        return new Polygon(xs, ys, 8);
    }

    private static BufferedImage createSkullSprite() {
        String[] rows = {
            "....OOOOO....",
            "..OOHHHHHOO..",
            ".OHRRRRRRRHO.",
            ".ORRRRRRRRRO.",
            ".ORROORROORO.",
            ".ORROORROORO.",
            ".ORRRRRRRRRO.",
            "..ORRRORRRRO.",
            "..ORRRRRRRRO.",
            "...OROROROO..",
            "...ORORORO...",
            "....OOOOO....",
            "............."
        };
        BufferedImage img = new BufferedImage(13, 13, BufferedImage.TYPE_INT_ARGB);
        int colOutline = 0xFF1A0406;
        int colRed     = 0xFFEF4444;
        int colHigh    = 0xFFFCA5A5;
        for (int y = 0; y < rows.length; y++) {
            String r = rows[y];
            for (int x = 0; x < r.length(); x++) {
                char ch = r.charAt(x);
                if (ch == 'O') img.setRGB(x, y, colOutline);
                else if (ch == 'R') img.setRGB(x, y, colRed);
                else if (ch == 'H') img.setRGB(x, y, colHigh);
            }
        }
        return img;
    }
}
