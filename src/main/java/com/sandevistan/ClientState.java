package com.sandevistan;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public final class ClientState {
    public static final int HISTORY = 24;
    /** Как быстро тают афтеимиджи после выключения: 0.007 за тик ~ 7 секунд. */
    public static final float FADE_PER_TICK = 0.007f;
    public static final Map<UUID, Data> TRAILS = new HashMap<>();
    public static final Local LOCAL = new Local();

    public static final class Data {
        public boolean active;
        public float fade;
        public final ArrayDeque<Snap> history = new ArrayDeque<>();
    }

    public static final class Local {
        public boolean active;
        public float energy = SandevistanMod.MAX_ENERGY;
        public float overlay;
        public int flash;
        public int flashMax = 1;
        public int flashRgb;
    }

    public record Snap(double x, double y, double z, float bodyYaw, float headYaw,
                       float pitch, float limbPos, float limbSpeed, int age) {}

    private ClientState() {}

    public static void apply(StatePayload p) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Data d = TRAILS.computeIfAbsent(p.uuid(), k -> new Data());
        d.active = p.active();

        if (mc.player != null && p.uuid().equals(mc.player.getUuid())) {
            boolean flip = LOCAL.active != p.active();
            LOCAL.active = p.active();
            LOCAL.energy = p.energy();
            if (flip) {
                LOCAL.flashMax = p.active() ? 14 : 9;
                LOCAL.flash = LOCAL.flashMax;
                LOCAL.flashRgb = p.active() ? 0xBFF8FF : 0x2060FF;
            }
        }
    }

    public static void tick(MinecraftClient mc) {
        if (mc.world == null || mc.player == null) {
            TRAILS.clear();
            LOCAL.active = false;
            LOCAL.energy = SandevistanMod.MAX_ENERGY;
            LOCAL.overlay = 0f;
            LOCAL.flash = 0;
            return;
        }

        Local l = LOCAL;
        if (l.active) {
            l.energy = Math.max(0f, l.energy - SandevistanMod.DRAIN);
        } else if (l.energy < SandevistanMod.MAX_ENERGY) {
            l.energy = Math.min(SandevistanMod.MAX_ENERGY, l.energy + SandevistanMod.REGEN);
        }
        l.overlay += ((l.active ? 1f : 0f) - l.overlay) * 0.2f;
        if (l.flash > 0) l.flash--;

        Iterator<Map.Entry<UUID, Data>> it = TRAILS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Data> me = it.next();
            Data d = me.getValue();
            if (d.active) {
                d.fade = Math.min(1f, d.fade + 0.25f);
                PlayerEntity pl = mc.world.getPlayerByUuid(me.getKey());
                if (pl != null) {
                    d.history.addLast(new Snap(pl.getX(), pl.getY(), pl.getZ(),
                            pl.bodyYaw, pl.headYaw, pl.getPitch(),
                            pl.limbAnimator.getPos(), pl.limbAnimator.getSpeed(), pl.age));
                    while (d.history.size() > HISTORY) d.history.pollFirst();
                }
            } else {
                d.fade -= FADE_PER_TICK;
                if (d.fade <= 0f) it.remove();
            }
        }
    }
}
