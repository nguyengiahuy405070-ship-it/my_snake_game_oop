package com.snakearena.world;

/**
 * Tiện ích lấy mẫu loại địa hình tại tọa độ thế giới (phục vụ Minimap hoặc AI).
 */
public final class TerrainSampler {

    public enum TileKind {
        LAND,
        WATER,
        MUD,
        LAVA
    }

    private TerrainSampler() {}

    public static TileKind sampleTile(ChunkManager world, double wx, double wy) {
        if (world == null) return TileKind.LAND;
        if (world.isOnLava(wx, wy)) return TileKind.LAVA;
        if (world.isInWater(wx, wy)) return TileKind.WATER;
        if (world.isInMud(wx, wy)) return TileKind.MUD;
        return TileKind.LAND;
    }
}
