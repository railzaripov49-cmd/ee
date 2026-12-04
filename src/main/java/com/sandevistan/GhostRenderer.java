package com.sandevistan;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

import java.util.Map;
import java.util.UUID;

/**
 * Афтеимиджи: полупрозрачные копии модели игрока в его прошлых позициях и позах.
 * Это не сущности, просто модель рисуется с цветом и прозрачностью.
 */
public final class GhostRenderer {
    private static final int[] DELAYS = {3, 6, 9, 12, 15, 18};
    // неоново-голубой, белый, электрик-синий
    private static final int[][] COLORS = {{0, 229, 255}, {235, 250, 255}, {60, 120, 255}};
    private static final int FULL_BRIGHT = 15728880;

    private GhostRenderer() {}

    public static void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || ClientState.TRAILS.isEmpty()) return;

        MatrixStack ms = ctx.matrixStack();
        VertexConsumerProvider vcp = ctx.consumers();
        if (ms == null || vcp == null) return;

        Vec3d cam = ctx.camera().getPos();
        boolean firstPerson = mc.options.getPerspective().isFirstPerson();

        for (Map.Entry<UUID, ClientState.Data> en : ClientState.TRAILS.entrySet()) {
            ClientState.Data d = en.getValue();
            if (d.fade <= 0f || d.history.size() <= DELAYS[0]) continue;

            PlayerEntity pe = mc.world.getPlayerByUuid(en.getKey());
            if (!(pe instanceof AbstractClientPlayerEntity player)) continue;

            EntityRenderer<?> er = mc.getEntityRenderDispatcher().getRenderer(player);
            if (!(er instanceof PlayerEntityRenderer renderer)) continue;
            PlayerEntityModel<AbstractClientPlayerEntity> model = renderer.getModel();

            ClientState.Snap[] arr = d.history.toArray(new ClientState.Snap[0]);
            Identifier tex = player.getSkinTextures().texture();

            for (int i = 0; i < DELAYS.length; i++) {
                int idx = arr.length - 1 - DELAYS[i];
                if (idx < 0) break;
                ClientState.Snap s = arr[idx];

                // не рисуем копии под самим игроком
                double ox = s.x() - player.getX();
                double oy = s.y() - player.getY();
                double oz = s.z() - player.getZ();
                if (ox * ox + oy * oy + oz * oz < 0.12) continue;

                // от первого лица не рисуем копии впритык к камере
                if (firstPerson && player == mc.player) {
                    double cx = s.x() - cam.x;
                    double cy = s.y() + 1.0 - cam.y;
                    double cz = s.z() - cam.z;
                    if (cx * cx + cy * cy + cz * cz < 2.6) continue;
                }

                int[] c = COLORS[Math.floorMod(s.age() / 2 + i, COLORS.length)];
                float alpha = Math.max(0f, (float) Math.sqrt(d.fade) * (0.62f - 0.08f * i));
                int argb = ((int) (alpha * 255f) << 24) | (c[0] << 16) | (c[1] << 8) | c[2];

                ms.push();
                ms.translate(s.x() - cam.x, s.y() - cam.y, s.z() - cam.z);
                ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0f - s.bodyYaw()));
                ms.scale(-1.0f, -1.0f, 1.0f);
                ms.scale(0.9375f, 0.9375f, 0.9375f);
                ms.translate(0.0f, -1.501f, 0.0f);

                float headRel = MathHelper.wrapDegrees(s.headYaw() - s.bodyYaw());
                model.setAngles(player, s.limbPos(), s.limbSpeed(), s.age(), headRel, s.pitch());

                VertexConsumer vc = vcp.getBuffer(RenderLayer.getEntityTranslucent(tex));
                model.render(ms, vc, FULL_BRIGHT, OverlayTexture.DEFAULT_UV, argb);
                ms.pop();
            }
        }
    }
}
