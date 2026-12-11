package com.jjk;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class JjkClient implements ClientModInitializer {
    /** Z X C V B — рядом с WASD, пять слотов способностей. Меняются в настройках управления. */
    static final KeyBinding[] KEYS = new KeyBinding[5];

    @Override
    public void onInitializeClient() {
        int[] codes = {GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_C, GLFW.GLFW_KEY_V, GLFW.GLFW_KEY_B};
        for (int i = 0; i < KEYS.length; i++) {
            KEYS[i] = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.jjk.ability" + (i + 1), InputUtil.Type.KEYSYM, codes[i], "category.jjk"));
        }

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (ClientState.flashTicks > 0) ClientState.flashTicks--;
            if (client.player == null || client.currentScreen != null) return;
            for (int i = 0; i < KEYS.length; i++) {
                while (KEYS[i].wasPressed()) send(i);
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(Jjk.SYNC, (client, handler, buf, sender) -> {
            int ord = buf.readVarInt();
            float energy = buf.readFloat();
            float costMult = buf.readFloat();
            boolean infinity = buf.readBoolean();
            boolean six = buf.readBoolean();
            int n = buf.readVarInt();
            int[] cd = new int[n];
            for (int i = 0; i < n; i++) cd[i] = buf.readVarInt();
            client.execute(() -> {
                Technique[] all = Technique.values();
                if (ord < 0 || ord >= all.length) return;
                ClientState.technique = all[ord];
                ClientState.energy = energy;
                ClientState.costMult = costMult;
                ClientState.infinity = infinity;
                ClientState.sixEyes = six;
                ClientState.cooldowns = cd;
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(Jjk.FX, (client, handler, buf, sender) -> {
            int argb = buf.readInt();
            int ticks = buf.readVarInt();
            client.execute(() -> {
                ClientState.flashColor = argb;
                ClientState.flashTicks = ticks;
                ClientState.flashMax = Math.max(1, ticks);
            });
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ClientState.technique = null;
            ClientState.flashTicks = 0;
        });
        HudRenderCallback.EVENT.register(JjkHud::render);

        // Проклятия (свои текстуры на стандартных моделях)
        EntityRendererRegistry.register(JjkEntities.CURSE,
            ctx -> new CurseRenderer<CurseEntity>(ctx, new Identifier(Jjk.ID, "textures/entity/curse.png"), 1.0f));
        EntityRendererRegistry.register(JjkEntities.SPECIAL_CURSE,
            ctx -> new CurseRenderer<SpecialCurseEntity>(ctx, new Identifier(Jjk.ID, "textures/entity/special_curse.png"), 2.2f));
        EntityRendererRegistry.register(JjkEntities.CURSE_SPIDER, CurseSpiderRenderer::new);
    }

    static void send(int slot) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeVarInt(slot);
        ClientPlayNetworking.send(Jjk.ACTION, buf);
    }
}
