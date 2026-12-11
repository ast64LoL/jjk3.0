package com.jjk;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.command.CommandSource;
import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerAbilities;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.*;
import java.util.function.IntConsumer;
import java.util.stream.Collectors;

public class Jjk implements ModInitializer {
    public static final String ID = "jjk";
    public static final Identifier ACTION = new Identifier(ID, "action"); // клиент -> сервер: номер слота
    public static final Identifier SYNC = new Identifier(ID, "sync");     // сервер -> клиент: данные для HUD
    public static final Identifier FX = new Identifier(ID, "fx");         // сервер -> клиент: вспышка экрана

    public static final float MAX_ENERGY = 100f;
    public static final float ENERGY_REGEN_PER_TICK = 0.15f;   // ~3 ПЭ в секунду
    public static final float SET_REGEN_MULT = 2.5f;           // бонус полного комплекта брони
    public static final float SET_COOLDOWN_MULT = 0.75f;       // перезарядки −25% с комплектом
    public static final boolean ALLOW_REROLL = true;           // /jjk reroll доступна всем
    public static final boolean BREAK_BLOCKS = true;           // способности разрушают блоки (Пурпурный, Красный, метеор...)

    static final Map<UUID, Float> ENERGY = new HashMap<>();
    static final Map<UUID, long[]> COOLDOWNS = new HashMap<>();
    static final Set<UUID> INFINITY_ON = new HashSet<>();
    static final Set<UUID> FLYERS = new HashSet<>();
    static final List<Summon> SUMMONS = new ArrayList<>();
    static final List<Task> TASKS = new ArrayList<>();

    record Summon(Entity entity, long expire) {}
    record Task(long time, Runnable run) {}

    @Override
    public void onInitialize() {
        JjkEntities.register();
        JjkItems.register();

        ServerPlayNetworking.registerGlobalReceiver(ACTION, (server, player, handler, buf, sender) -> {
            int slot = buf.readVarInt();
            server.execute(() -> handleAction(player, slot));
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity p = handler.player;
            JjkState st = JjkState.get(server);
            if (!st.techniques.containsKey(p.getUuid())) {
                assign(p, st, null);
            }
            ENERGY.put(p.getUuid(), MAX_ENERGY);
            // сбрасываем сохранённый в мире флаг полёта (вернётся сам, если положен)
            if (!p.isCreative() && !p.isSpectator()) {
                PlayerAbilities ab = p.getAbilities();
                ab.allowFlying = false;
                ab.flying = false;
                p.sendAbilitiesUpdate();
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(Jjk::tick);

        // Бесконечность Годжо и отсутствие урона от падения у Юки
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayerEntity sp)) return true;
            Technique t = techniqueOrNull(sp);
            if (t == Technique.YUKI && source.isOf(DamageTypes.FALL)) return false;
            if (INFINITY_ON.contains(sp.getUuid())
                && (source.getAttacker() != null || source.getSource() != null)) {
                float e = energy(sp);
                if (e >= 4f) {
                    ENERGY.put(sp.getUuid(), e - 4f);
                    sp.getServerWorld().spawnParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1, sp.getZ(),
                        12, 0.6, 0.8, 0.6, 0.05);
                    return false;
                }
                INFINITY_ON.remove(sp.getUuid());
            }
            return true;
        });

        // Убийство проклятий восстанавливает энергию
        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, entity, killed) -> {
            if (entity instanceof ServerPlayerEntity sp) {
                float gain = 0;
                if (killed instanceof SpecialCurseEntity) gain = 100;
                else if (killed instanceof CurseEntity || killed instanceof CurseSpiderEntity) gain = 15;
                if (gain > 0) {
                    addEnergy(sp, gain);
                    msg(sp, "§b+" + (int) gain + " ПЭ");
                }
            }
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(CommandManager.literal("jjk")
                .then(CommandManager.literal("reroll").executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    if (!ALLOW_REROLL && !ctx.getSource().hasPermissionLevel(2)) {
                        ctx.getSource().sendError(Text.literal("Перевыдача техники отключена."));
                        return 0;
                    }
                    assign(p, JjkState.get(ctx.getSource().getServer()), null);
                    return 1;
                }))
                .then(CommandManager.literal("set")
                    .requires(s -> s.hasPermissionLevel(2))
                    .then(CommandManager.argument("name", StringArgumentType.word())
                        .suggests((c, b) -> CommandSource.suggestMatching(
                            Arrays.stream(Technique.values()).map(x -> x.id), b))
                        .executes(ctx -> {
                            ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                            Technique t = Technique.byId(StringArgumentType.getString(ctx, "name"));
                            if (t == null) {
                                ctx.getSource().sendError(Text.literal("Нет такой техники."));
                                return 0;
                            }
                            assign(p, JjkState.get(ctx.getSource().getServer()), t);
                            return 1;
                        })))
            ));
    }

    // ---------- Техники игрока ----------

    static void assign(ServerPlayerEntity p, JjkState st, Technique forced) {
        Technique[] all = Technique.values();
        Technique current = Technique.byId(st.techniques.get(p.getUuid()));
        Technique t = forced;
        if (t == null) {
            do {
                t = all[p.getRandom().nextInt(all.length)];
            } while (t == current && all.length > 1);
        }
        st.techniques.put(p.getUuid(), t.id);
        st.markDirty();
        INFINITY_ON.remove(p.getUuid());
        String list = Arrays.stream(t.abilities).map(a -> a.title).collect(Collectors.joining(", "));
        p.sendMessage(Text.literal("§6Тебе досталась врождённая техника: §e" + t.title), false);
        p.sendMessage(Text.literal("§7Способности: §f" + list), false);
        if (t == Technique.GOJO) {
            p.sendMessage(Text.literal("§bШесть глаз: ночное зрение, подсветка врагов, полёт, затраты ПЭ вдвое меньше."), false);
        }
        p.sendMessage(Text.literal("§7Клавиши: Z X C V B — способности по порядку. Список справа на экране."), false);
        sync(p);
    }

    static Technique techniqueOrNull(ServerPlayerEntity p) {
        return Technique.byId(JjkState.get(p.getServer()).techniques.get(p.getUuid()));
    }

    static Technique techniqueOf(ServerPlayerEntity p, JjkState st) {
        Technique t = Technique.byId(st.techniques.get(p.getUuid()));
        if (t == null) {
            assign(p, st, null);
            t = Technique.byId(st.techniques.get(p.getUuid()));
        }
        return t;
    }

    /** Шесть глаз: у Годжо или у любого в полном комплекте брони Годжо. */
    static boolean hasSixEyes(ServerPlayerEntity p) {
        return techniqueOrNull(p) == Technique.GOJO || JjkItems.fullSet(p) == Technique.GOJO;
    }

    static float energy(ServerPlayerEntity p) {
        return ENERGY.getOrDefault(p.getUuid(), MAX_ENERGY);
    }

    static void addEnergy(ServerPlayerEntity p, float amount) {
        ENERGY.put(p.getUuid(), Math.min(MAX_ENERGY, energy(p) + amount));
    }

    static void msg(ServerPlayerEntity p, String s) {
        p.sendMessage(Text.literal(s), true);
    }

    /** Вспышка/затемнение экрана у игрока. */
    static void flash(ServerPlayerEntity p, int argb, int ticks) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeInt(argb);
        buf.writeVarInt(ticks);
        ServerPlayNetworking.send(p, FX, buf);
    }

    static void sync(ServerPlayerEntity p) {
        Technique t = techniqueOf(p, JjkState.get(p.getServer()));
        long now = p.getServerWorld().getTime();
        long[] cd = COOLDOWNS.get(p.getUuid());
        boolean six = hasSixEyes(p);
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeVarInt(t.ordinal());
        buf.writeFloat(energy(p));
        buf.writeFloat(six ? 0.5f : 1f);
        buf.writeBoolean(INFINITY_ON.contains(p.getUuid()));
        buf.writeBoolean(six);
        buf.writeVarInt(t.abilities.length);
        for (Ability a : t.abilities) {
            long rem = cd == null ? 0 : Math.max(0, cd[a.ordinal()] - now);
            buf.writeVarInt((int) rem);
        }
        ServerPlayNetworking.send(p, SYNC, buf);
    }

    static void addSummon(Entity e, long expire) {
        SUMMONS.add(new Summon(e, expire));
    }

    /** Выполнить действие через delay тиков. */
    static void later(ServerWorld w, int delay, Runnable r) {
        TASKS.add(new Task(w.getTime() + delay, r));
    }

    /** Выполнить шаг count раз с интервалом interval тиков (для анимаций). */
    static void repeat(ServerWorld w, int count, int interval, IntConsumer step) {
        for (int i = 0; i < count; i++) {
            final int k = i;
            later(w, i * interval, () -> step.accept(k));
        }
    }

    // ---------- Действия ----------

    static void handleAction(ServerPlayerEntity p, int slot) {
        if (!p.isAlive() || p.isSpectator()) return;
        Technique t = techniqueOf(p, JjkState.get(p.getServer()));
        if (slot < 0 || slot >= t.abilities.length) return;
        use(p, t.abilities[slot]);
    }

    static void use(ServerPlayerEntity p, Ability a) {
        long now = p.getServerWorld().getTime();
        long[] cd = COOLDOWNS.computeIfAbsent(p.getUuid(), k -> new long[Ability.values().length]);
        if (now < cd[a.ordinal()]) {
            msg(p, "§c" + a.title + ": перезарядка " + ((cd[a.ordinal()] - now + 19) / 20) + " с");
            return;
        }
        float cost = a.cost * (hasSixEyes(p) ? 0.5f : 1f);
        float e = energy(p);
        if (e < cost) {
            msg(p, "§cНе хватает проклятой энергии (нужно " + (int) Math.ceil(cost) + ")");
            return;
        }
        if (!Abilities.cast(p, a)) return;

        p.swingHand(Hand.MAIN_HAND, true);
        boolean set = JjkItems.fullSet(p) != null;
        ENERGY.put(p.getUuid(), Math.max(0, energy(p) - cost));
        cd[a.ordinal()] = now + Math.round(a.cooldown * (set ? SET_COOLDOWN_MULT : 1f));
        sync(p);
    }

    static void tick(MinecraftServer server) {
        long time = server.getOverworld().getTime();

        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (!p.isAlive()) continue;
            Technique set = JjkItems.fullSet(p);
            Technique tech = techniqueOrNull(p);
            boolean six = tech == Technique.GOJO || set == Technique.GOJO;

            float e = energy(p);
            if (e < MAX_ENERGY) {
                float mult = (set != null ? SET_REGEN_MULT : 1f) * (tech == Technique.YUTA ? 2f : 1f) * (six ? 1.5f : 1f);
                ENERGY.put(p.getUuid(), Math.min(MAX_ENERGY, e + ENERGY_REGEN_PER_TICK * mult));
            }
            if (set != null && time % 20 == 0) {
                p.addStatusEffect(new StatusEffectInstance(JjkArmorItem.passive(set), 60, 0, true, false, true));
            }
            if (six && time % 20 == 0) sixEyes(p);
            updateFlight(p, six);

            if (INFINITY_ON.contains(p.getUuid())) {
                if (tech != Technique.GOJO || energy(p) < 0.5f) INFINITY_ON.remove(p.getUuid());
                else infinityTick(p, time);
            }
            // Обратная проклятая техника: Сукуна медленно лечится
            if (tech == Technique.SUKUNA && time % 40 == 0 && p.getHealth() < p.getMaxHealth() && energy(p) >= 5f) {
                p.heal(1f);
                ENERGY.put(p.getUuid(), energy(p) - 2f);
            }
            if (time % 2 == 0) sync(p);
        }

        List<Task> due = new ArrayList<>();
        TASKS.removeIf(t -> {
            if (time >= t.time()) {
                due.add(t);
                return true;
            }
            return false;
        });
        for (Task t : due) {
            try {
                t.run().run();
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }

        SUMMONS.removeIf(s -> {
            if (s.entity().isRemoved()) return true;
            if (time >= s.expire()) {
                s.entity().discard();
                return true;
            }
            return false;
        });
    }

    /** Шесть глаз: ночное зрение и подсветка враждебных существ вокруг. */
    static void sixEyes(ServerPlayerEntity p) {
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, true, false, false));
        Box box = p.getBoundingBox().expand(24);
        for (HostileEntity h : p.getServerWorld().getEntitiesByClass(HostileEntity.class, box, x -> x.isAlive())) {
            h.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 40, 0, true, false, false));
        }
    }

    /** Полёт для владельцев Шести глаз: тратит энергию. */
    static void updateFlight(ServerPlayerEntity p, boolean six) {
        if (p.isCreative() || p.isSpectator()) return;
        PlayerAbilities ab = p.getAbilities();
        UUID id = p.getUuid();
        boolean want = six && energy(p) > 3f;
        if (want) {
            if (!ab.allowFlying) {
                ab.allowFlying = true;
                FLYERS.add(id);
                p.sendAbilitiesUpdate();
            }
            if (ab.flying) {
                ENERGY.put(id, Math.max(0, energy(p) - 0.06f));
                p.fallDistance = 0;
            }
        } else if (FLYERS.remove(id)) {
            ab.allowFlying = false;
            ab.flying = false;
            p.sendAbilitiesUpdate();
        }
    }

    /** Бесконечность: расход энергии, отталкивание врагов и снарядов. */
    static void infinityTick(ServerPlayerEntity p, long time) {
        ServerWorld w = p.getServerWorld();
        UUID id = p.getUuid();
        ENERGY.put(id, Math.max(0, energy(p) - 0.03f));
        Vec3d c = p.getPos().add(0, 1, 0);
        if (time % 3 == 0) {
            Fx.sphereShell(w, ParticleTypes.END_ROD, c, 1.7, 3);
            Fx.sphereShell(w, Fx.BLUE, c, 1.8, 3);
        }
        for (var e : Fx.near(p, c, 3.2)) {
            Vec3d away = Fx.center(e).subtract(c);
            Vec3d h = new Vec3d(away.x, 0, away.z);
            if (h.lengthSquared() < 1e-4) continue;
            h = h.normalize().multiply(0.35);
            Fx.push(e, e.getVelocity().multiply(0.2).add(h.x, 0.05, h.z));
        }
        Box box = new Box(c.x - 3.5, c.y - 3.5, c.z - 3.5, c.x + 3.5, c.y + 3.5, c.z + 3.5);
        for (ProjectileEntity pr : w.getEntitiesByClass(ProjectileEntity.class, box, x -> x.getOwner() != p)) {
            Fx.push(pr, pr.getVelocity().multiply(-0.6));
        }
    }
}
