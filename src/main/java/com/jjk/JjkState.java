package com.jjk;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateManager;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Хранит технику каждого игрока (сохраняется вместе с миром). */
public class JjkState extends PersistentState {
    public final Map<UUID, String> techniques = new HashMap<>();

    @Override
    public NbtCompound writeNbt(NbtCompound nbt) {
        NbtCompound t = new NbtCompound();
        techniques.forEach((k, v) -> t.putString(k.toString(), v));
        nbt.put("techniques", t);
        return nbt;
    }

    public static JjkState fromNbt(NbtCompound nbt) {
        JjkState st = new JjkState();
        NbtCompound t = nbt.getCompound("techniques");
        for (String k : t.getKeys()) {
            st.techniques.put(UUID.fromString(k), t.getString(k));
        }
        return st;
    }

    public static JjkState get(MinecraftServer server) {
        PersistentStateManager m = server.getOverworld().getPersistentStateManager();
        return m.getOrCreate(JjkState::fromNbt, JjkState::new, "jjk_state");
    }
}
