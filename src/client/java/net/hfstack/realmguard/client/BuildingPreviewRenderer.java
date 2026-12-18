package net.hfstack.realmguard.client;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShapes;

public final class BuildingPreviewRenderer {
    private static BlockPos min;
    private static BlockPos max;
    private static long expiresAt;

    private BuildingPreviewRenderer() {
    }

    public static void initialize() {
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(context -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (min == null || max == null || client.world == null || client.world.getTime() > expiresAt) {
                clear();
                return;
            }
            Vec3d camera = context.worldState().cameraRenderState.pos;
            Box box = new Box(
                    min.getX(), min.getY(), min.getZ(),
                    max.getX() + 1.0, max.getY() + 1.0, max.getZ() + 1.0
            );
            VertexRendering.drawOutline(
                    context.matrices(),
                    context.consumers().getBuffer(RenderLayers.lines()),
                    VoxelShapes.cuboid(box),
                    -camera.x, -camera.y, -camera.z,
                    0xFF44FF88,
                    1.0F
            );
        });
    }

    public static void show(BlockPos previewMin, BlockPos previewMax, int durationTicks) {
        MinecraftClient client = MinecraftClient.getInstance();
        min = previewMin.toImmutable();
        max = previewMax.toImmutable();
        expiresAt = (client.world == null ? 0L : client.world.getTime()) + durationTicks;
    }

    public static void clear() {
        min = null;
        max = null;
        expiresAt = 0L;
    }
}
