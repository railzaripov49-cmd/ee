package com.sandevistan;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class SandevistanClient implements ClientModInitializer {
    private static KeyBinding activateKey;
    private static boolean ctrlWasDown;

    @Override
    public void onInitializeClient() {
        activateKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.sandevistan.activate",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_V,
                "key.category.sandevistan"));

        ClientPlayNetworking.registerGlobalReceiver(StatePayload.ID,
                (payload, context) -> ClientState.apply(payload));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (activateKey.wasPressed()) {
                if (client.player != null) {
                    ClientPlayNetworking.send(new ActivatePayload());
                }
            }
            // Рывок на Ctrl. Читаем клавишу напрямую, чтобы не ломать бег (он тоже на Ctrl).
            boolean ctrl = InputUtil.isKeyPressed(client.getWindow().getHandle(), GLFW.GLFW_KEY_LEFT_CONTROL);
            if (ctrl && !ctrlWasDown && client.player != null && client.currentScreen == null
                    && ClientState.LOCAL.active) {
                ClientPlayNetworking.send(new DashPayload(
                        client.player.input.movementForward,
                        client.player.input.movementSideways));
            }
            ctrlWasDown = ctrl;

            ClientState.tick(client);
        });

        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> HudOverlay.render(drawContext));
        WorldRenderEvents.AFTER_ENTITIES.register(GhostRenderer::render);
    }
}
