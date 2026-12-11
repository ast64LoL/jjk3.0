package com.jjk;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Мощные и зрелищные способности: орбы, домены, метеор и т.д. */
public final class Ultimates {
    private Ultimates() {}

    // ===================== ГОДЖО =====================

    /** Синий: чёрная дыра из частиц на 4 секунды, затягивает всё вокруг. */
    public static boolean blue(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        Vec3d dir = p.getRotationVec(1f);
        Vec3d c = Fx.aim(p, 14).subtract(dir.multiply(0.7));
        Fx.snd(w, c, SoundEvents.BLOCK_BEACON_POWER_SELECT, 1.4f);
        Jjk.repeat(w, 80, 1, i -> {
            if (Fx.alive(p)) blueTick(p, w, c, i);
        });
        return true;
    }

    private static void blueTick(ServerPlayerEntity p, ServerWorld w, Vec3d c, int i) {
        Fx.spawn(w, Fx.BLUE, c, 6, 0.18, 0);
        Fx.spawn(w, ParticleTypes.SOUL_FIRE_FLAME, c, 4, 0.25, 0.02);
        double a = i * 0.45;
        for (int k = 0; k < 4; k++) {
            double ang = a + k * Math.PI / 2;
            Vec3d o1 = new Vec3d(Math.cos(ang) * 2.0, Math.sin(ang) * 0.8, Math.sin(ang) * 2.0);
            Fx.spawn(w, ParticleTypes.ELECTRIC_SPARK, c.add(o1), 1, 0, 0);
            Vec3d o2 = new Vec3d(Math.cos(-ang) * 2.8, Math.cos(ang) * 1.2, Math.sin(-ang) * 2.8);
            Fx.spawn(w, Fx.BLUE, c.add(o2), 1, 0, 0);
        }
        if (i % 20 == 0) Fx.snd(w, c, SoundEvents.BLOCK_RESPAWN_ANCHOR_AMBIENT, 1.3f);
        if (i % 2 == 0) {
            for (LivingEntity e : Fx.near(p, c, 11)) {
                Vec3d to = c.subtract(Fx.center(e));
                double d = to.length();
                if (d < 0.01) continue;
                double s = 0.3 + (1 - d / 11.0) * 0.6;
                Fx.push(e, e.getVelocity().multiply(0.4).add(to.normalize().multiply(s)));
                if (d < 1.8 && i % 10 == 0) Fx.magic(p, e, 3f);
            }
        }
    }

    /** Красный: летящий шар, взрыв с ударной волной и отбрасыванием. */
    public static boolean red(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        Vec3d dir = p.getRotationVec(1f);
        Vec3d[] pos = {p.getEyePos().add(dir.multiply(1.5))};
        boolean[] done = {false};
        Fx.snd(w, pos[0], SoundEvents.ENTITY_ENDER_DRAGON_SHOOT, 1.4f);
        Jjk.repeat(w, 45, 1, i -> {
            if (done[0]) return;
            Vec3d next = pos[0].add(dir.multiply(1.2));
            pos[0] = next;
            Fx.spawn(w, Fx.RED, next, 8, 0.22, 0);
            Fx.spawn(w, ParticleTypes.SMALL_FLAME, next, 5, 0.3, 0.02);
            double a = i * 0.9;
            for (int k = 0; k < 3; k++) {
                double ang = a + k * Math.PI * 2 / 3;
                Vec3d side = new Vec3d(Math.cos(ang) * 0.7, Math.sin(ang) * 0.7, 0);
                Fx.spawn(w, ParticleTypes.FLAME, next.add(side), 1, 0, 0);
            }
            BlockPos bp = BlockPos.ofFloored(next);
            boolean hitBlock = !w.getBlockState(bp).getCollisionShape(w, bp).isEmpty();
            boolean hitEntity = !Fx.near(p, next, 1.6).isEmpty();
            if (hitBlock || hitEntity || i == 44) {
                done[0] = true;
                redBurst(p, w, next.subtract(dir.multiply(0.8)));
            }
        });
        return true;
    }

    private static void redBurst(ServerPlayerEntity p, ServerWorld w, Vec3d c) {
        Fx.snd(w, c, SoundEvents.ENTITY_GENERIC_EXPLODE, 0.7f);
        Fx.spawn(w, ParticleTypes.EXPLOSION_EMITTER, c, 1, 0, 0);
        for (int k = 1; k <= 8; k++) {
            final double r = k * 1.1;
            Jjk.later(w, k, () -> {
                Fx.ring(w, Fx.RED, c, r, (int) (r * 9));
                Fx.sphereShell(w, ParticleTypes.FLAME, c, r, 14);
            });
        }
        for (LivingEntity e : Fx.near(p, c, 8)) {
            Vec3d away = Fx.center(e).subtract(c);
            double d = Math.max(0.5, away.length());
            Fx.push(e, away.normalize().multiply(2.3).add(0, 0.6, 0));
            Fx.magic(p, e, (float) (6 + 14 * (1 - Math.min(1, d / 9.0))));
        }
        Fx.erase(w, c, 2.6);
    }

    /** Пурпурный: два шара сходятся, затем огромная сфера стирает всё на пути. */
    public static boolean purple(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 28, 3));
        Fx.snd(w, p.getPos(), SoundEvents.BLOCK_BEACON_POWER_SELECT, 1.2f);
        for (int i = 0; i < 25; i += 2) {
            final int tk = i;
            Jjk.later(w, i, () -> {
                if (Fx.alive(p)) chargePurple(p, tk);
            });
        }
        Jjk.later(w, 25, () -> {
            if (Fx.alive(p)) {
                p.swingHand(Hand.MAIN_HAND, true);
                Jjk.flash(p, 0x66FFFFFF, 8);
                firePurple(p);
            }
        });
        return true;
    }

    private static void chargePurple(ServerPlayerEntity p, int tk) {
        ServerWorld w = p.getServerWorld();
        double prog = Math.min(1.0, tk / 20.0);
        double yaw = Math.toRadians(p.getYaw());
        Vec3d fwd = new Vec3d(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3d mid = p.getEyePos().add(fwd.multiply(1.6)).add(0, -0.3, 0);
        double side = 1.3 * (1 - prog);
        Vec3d blue = mid.subtract(right.multiply(side));
        Vec3d red = mid.add(right.multiply(side));
        Fx.spawn(w, Fx.BLUE, blue, 8, 0.16, 0);
        Fx.spawn(w, ParticleTypes.SOUL_FIRE_FLAME, blue, 4, 0.12, 0.01);
        Fx.spawn(w, Fx.RED, red, 8, 0.16, 0);
        Fx.spawn(w, ParticleTypes.FLAME, red, 4, 0.12, 0.01);
        Fx.spawn(w, ParticleTypes.ELECTRIC_SPARK, mid, 4, 0.5, 0.3);
        if (prog >= 1) {
            Fx.spawn(w, Fx.PURPLE, mid, 20, 0.35, 0);
            Fx.spawn(w, ParticleTypes.END_ROD, mid, 6, 0.25, 0.05);
        }
    }

    private static void firePurple(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        Vec3d dir = p.getRotationVec(1f);
        Vec3d[] pos = {p.getEyePos().add(dir.multiply(2))};
        Set<UUID> hit = new HashSet<>();
        Fx.snd(w, pos[0], SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 1.5f);
        Jjk.repeat(w, 45, 1, i -> {
            Vec3d c = pos[0].add(dir);
            pos[0] = c;
            Fx.sphereShell(w, Fx.PURPLE, c, 2.6, 40);
            Fx.sphereShell(w, ParticleTypes.WITCH, c, 2.0, 14);
            Fx.spawn(w, Fx.WHITE, c, 10, 0.6, 0);
            Fx.spawn(w, ParticleTypes.END_ROD, c, 4, 0.9, 0.05);
            Fx.ring(w, Fx.PURPLE, c, 3.4, 24);
            for (LivingEntity e : Fx.near(p, c, 4)) {
                if (hit.add(e.getUuid())) {
                    Fx.magic(p, e, 35f);
                    Fx.push(e, dir.multiply(2.0).add(0, 0.3, 0));
                }
            }
            Fx.erase(w, c, 3.0);
            if (i % 6 == 0) Fx.snd(w, c, SoundEvents.ENTITY_GENERIC_EXPLODE, 0.6f);
        });
    }

    /** Бесконечность: включается/выключается. Включённая блокирует урон от атак. */
    public static boolean infinity(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        UUID id = p.getUuid();
        if (Jjk.INFINITY_ON.remove(id)) {
            Jjk.msg(p, "§7Бесконечность выключена");
            return true;
        }
        Jjk.INFINITY_ON.add(id);
        Jjk.msg(p, "§bБесконечность активна");
        Fx.snd(w, p.getPos(), SoundEvents.BLOCK_BEACON_ACTIVATE, 1.6f);
        Fx.sphereShell(w, ParticleTypes.END_ROD, p.getPos().add(0, 1, 0), 1.8, 40);
        return true;
    }

    /** Безграничная пустота: купол из звёзд, все внутри парализованы. */
    public static boolean voidDomain(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        Vec3d c = p.getPos().add(0, 1, 0);
        double R = 14;
        Fx.snd(w, c, SoundEvents.BLOCK_END_PORTAL_SPAWN, 1.2f);
        Jjk.flash(p, 0xAAFFFFFF, 25);
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 170, 2));
        Jjk.repeat(w, 160, 1, i -> {
            if (!Fx.alive(p)) return;
            Fx.sphereShell(w, ParticleTypes.END_ROD, c, R, 40);
            Fx.sphereShell(w, ParticleTypes.REVERSE_PORTAL, c, R - 0.5, 20);
            for (int k = 0; k < 14; k++) {
                Vec3d in = c.add((w.random.nextDouble() - 0.5) * 2 * R * 0.8,
                    (w.random.nextDouble() - 0.3) * R * 0.8, (w.random.nextDouble() - 0.5) * 2 * R * 0.8);
                Fx.spawn(w, ParticleTypes.END_ROD, in, 1, 0, 0);
            }
            Fx.ring(w, Fx.WHITE, c.add(0, -0.9, 0), R * 0.6 + Math.sin(i * 0.2) * 1.5, 40);
            if (i % 10 == 0) {
                for (LivingEntity e : Fx.near(p, c, R)) {
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 30, 6));
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 30, 3));
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 60, 0));
                    Fx.magic(p, e, 2f);
                    if (e instanceof ServerPlayerEntity sp) Jjk.flash(sp, 0x99FFFFFF, 15);
                }
            }
            if (i % 40 == 0) Fx.snd(w, c, SoundEvents.BLOCK_PORTAL_AMBIENT, 0.6f);
        });
        return true;
    }

    // ===================== СУКУНА =====================

    /** Открытие: огненное кольцо, затем стрела, летящая с огромным взрывом. */
    public static boolean fuga(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 20, 3));
        Fx.snd(w, p.getPos(), SoundEvents.ITEM_FIRECHARGE_USE, 0.8f);
        for (int i = 0; i < 15; i += 2) {
            final double r = Math.max(0.5, 2.5 - i * 0.15);
            Jjk.later(w, i, () -> {
                if (Fx.alive(p)) {
                    Fx.ring(w, ParticleTypes.FLAME, p.getPos().add(0, 1, 0), r, 24);
                    Fx.ring(w, Fx.ORANGE, p.getPos().add(0, 0.3, 0), r, 18);
                }
            });
        }
        Jjk.later(w, 15, () -> {
            if (Fx.alive(p)) {
                p.swingHand(Hand.MAIN_HAND, true);
                fireFuga(p);
            }
        });
        return true;
    }

    private static void fireFuga(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        Vec3d dir = p.getRotationVec(1f);
        Vec3d[] pos = {p.getEyePos().add(dir.multiply(1.5))};
        boolean[] done = {false};
        Fx.snd(w, pos[0], SoundEvents.ENTITY_BLAZE_SHOOT, 0.6f);
        Jjk.repeat(w, 30, 1, i -> {
            if (done[0]) return;
            for (int s = 0; s < 2; s++) {
                Vec3d next = pos[0].add(dir);
                pos[0] = next;
                Fx.spawn(w, ParticleTypes.FLAME, next, 10, 0.3, 0.03);
                Fx.spawn(w, Fx.ORANGE, next, 5, 0.35, 0);
                Fx.spawn(w, ParticleTypes.LAVA, next, 1, 0.3, 0);
                Fx.spawn(w, ParticleTypes.SMOKE, next, 3, 0.3, 0.02);
                BlockPos bp = BlockPos.ofFloored(next);
                boolean hitBlock = !w.getBlockState(bp).getCollisionShape(w, bp).isEmpty();
                if (hitBlock || !Fx.near(p, next, 1.8).isEmpty() || i == 29) {
                    done[0] = true;
                    fugaBurst(p, w, next.subtract(dir.multiply(0.6)));
                    return;
                }
            }
        });
    }

    private static void fugaBurst(ServerPlayerEntity p, ServerWorld w, Vec3d c) {
        Fx.snd(w, c, SoundEvents.ENTITY_GENERIC_EXPLODE, 0.5f);
        Fx.spawn(w, ParticleTypes.EXPLOSION_EMITTER, c, 2, 0.5, 0);
        for (int k = 1; k <= 7; k++) {
            final double r = k * 1.2;
            Jjk.later(w, k, () -> {
                Fx.sphereShell(w, ParticleTypes.FLAME, c, r, 40);
                Fx.sphereShell(w, Fx.ORANGE, c, r, 30);
                Fx.ring(w, ParticleTypes.LAVA, c, r, 6);
            });
        }
        for (LivingEntity e : Fx.near(p, c, 9)) {
            Fx.magic(p, e, 22f);
            e.setOnFireFor(10);
            Fx.push(e, Fx.center(e).subtract(c).normalize().multiply(1.6).add(0, 0.5, 0));
        }
        Fx.erase(w, c, 3.2);
    }

    /** Злобное святилище: сотни невидимых разрезов в радиусе, красные вспышки. */
    public static boolean shrine(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        Vec3d c = p.getPos().add(0, 1, 0);
        double R = 15;
        Fx.snd(w, c, SoundEvents.ENTITY_WITHER_SPAWN, 0.7f);
        Jjk.flash(p, 0x88AA0000, 25);
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 110, 2));
        Jjk.repeat(w, 100, 1, i -> {
            if (!Fx.alive(p)) return;
            Fx.ring(w, Fx.CRIMSON, c.add(0, -0.8, 0), R * (0.5 + 0.5 * ((i % 25) / 25.0)), 50);
            Fx.ring(w, Fx.RED, c.add(0, -0.8, 0), R, 60);
            for (int k = 0; k < 4; k++) {
                Vec3d pt = c.add((w.random.nextDouble() - 0.5) * 2 * R, (w.random.nextDouble() - 0.4) * 6,
                    (w.random.nextDouble() - 0.5) * 2 * R);
                Fx.spawn(w, ParticleTypes.SWEEP_ATTACK, pt, 1, 0.3, 0);
                Fx.spawn(w, Fx.CRIMSON, pt, 6, 0.6, 0);
            }
            if (i % 2 == 0) {
                List<LivingEntity> list = new ArrayList<>(Fx.near(p, c, R));
                for (int k = 0; k < Math.min(4, list.size()); k++) {
                    LivingEntity e = list.get(w.random.nextInt(list.size()));
                    Fx.magic(p, e, 3f);
                    Fx.spawn(w, ParticleTypes.SWEEP_ATTACK, Fx.center(e), 2, 0.4, 0);
                    Fx.spawn(w, ParticleTypes.CRIT, Fx.center(e), 8, 0.4, 0.3);
                    if (e instanceof ServerPlayerEntity sp) Jjk.flash(sp, 0x66AA0000, 10);
                }
            }
            if (i % 20 == 0) {
                for (LivingEntity e : Fx.near(p, c, R)) {
                    Fx.magic(p, e, Math.max(4f, e.getMaxHealth() * 0.12f));
                }
                Fx.snd(w, c, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 0.5f);
            }
            if (i % 5 == 0) {
                for (int k = 0; k < 6; k++) {
                    Vec3d pt = c.add((w.random.nextDouble() - 0.5) * 2 * R, (w.random.nextDouble() - 0.5) * 6,
                        (w.random.nextDouble() - 0.5) * 2 * R);
                    Fx.erase(w, pt, 1.2);
                }
            }
        });
        return true;
    }

    // ===================== ЮТА =====================

    /** Рика: призыв огромного защитника на 30 секунд. */
    public static boolean rika(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        IronGolemEntity g = EntityType.IRON_GOLEM.create(w);
        if (g == null) return false;
        Vec3d dir = p.getRotationVec(1f);
        Vec3d at = p.getPos().add(dir.x * 2.5, 0, dir.z * 2.5);
        g.refreshPositionAndAngles(at.x, at.y, at.z, p.getYaw() + 180, 0);
        g.setPlayerCreated(true);
        g.setCustomName(Text.literal("Рика"));
        if (g.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH) != null) {
            g.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(150);
        }
        g.setHealth(150f);
        if (g.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE) != null) {
            g.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE).setBaseValue(22);
        }
        LivingEntity t = Fx.target(p, 30);
        if (t != null) g.setTarget(t);
        w.spawnEntity(g);
        Jjk.addSummon(g, w.getTime() + 20 * 30);
        Fx.sphereShell(w, ParticleTypes.PORTAL, at.add(0, 1.5, 0), 2.5, 80);
        Fx.sphereShell(w, Fx.WHITE, at.add(0, 1.5, 0), 2.0, 40);
        Fx.snd(w, at, SoundEvents.ENTITY_WARDEN_EMERGE, 1.0f);
        Jjk.flash(p, 0x55C8C8FF, 10);
        return true;
    }

    /** Катана ПЭ: волны энергии, двойной удар. */
    public static boolean katana(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        for (int n = 0; n < 2; n++) {
            final int nn = n;
            Jjk.later(w, n * 5, () -> {
                if (!Fx.alive(p)) return;
                p.swingHand(nn == 0 ? Hand.MAIN_HAND : Hand.OFF_HAND, true);
                Fx.snd(w, p.getPos(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.4f);
                Vec3d eye = p.getEyePos();
                double yaw = Math.toRadians(p.getYaw());
                Vec3d fwd = new Vec3d(-Math.sin(yaw), 0, Math.cos(yaw));
                for (int j = 1; j <= 5; j++) {
                    final double dist = j * 2.5;
                    Jjk.later(w, j, () -> arc(w, eye, fwd, dist, nn == 0 ? -0.5 : 0.5));
                }
                for (LivingEntity e : Fx.inLine(p, 14, 2.4)) {
                    Fx.hurt(p, e, 14f);
                }
            });
        }
        return true;
    }

    private static void arc(ServerWorld w, Vec3d eye, Vec3d fwd, double dist, double tilt) {
        for (int deg = -65; deg <= 65; deg += 5) {
            double a = Math.toRadians(deg);
            double cos = Math.cos(a), sin = Math.sin(a);
            Vec3d v = new Vec3d(fwd.x * cos - fwd.z * sin, 0, fwd.x * sin + fwd.z * cos);
            double bend = (1 - Math.abs(deg) / 65.0) * 0.8;
            Vec3d pt = eye.add(v.multiply(dist - Math.abs(deg) * 0.03)).add(0, tilt + bend - 0.4, 0);
            Fx.spawn(w, Fx.dust(0.6f, 0.85f, 1f, 1.3f), pt, 1, 0, 0);
            Fx.spawn(w, ParticleTypes.END_ROD, pt, 1, 0.02, 0);
        }
    }

    /** Мимикрия: применяет случайную способность любой другой техники. */
    public static boolean mimic(ServerPlayerEntity p) {
        Ability[] all = Ability.values();
        for (int tries = 0; tries < 12; tries++) {
            Ability a = all[p.getRandom().nextInt(all.length)];
            if (a == Ability.MIMIC || a == Ability.INFINITY || a == Ability.VOID || a == Ability.SHRINE
                || a == Ability.RIKA) continue;
            if (Abilities.cast(p, a)) {
                Jjk.msg(p, "§fСкопировано: §e" + a.title);
                return true;
            }
        }
        return false;
    }

    // ===================== ЮКИ =====================

    /** Удар массы: прыжок и падение с ударной волной. */
    public static boolean massSlam(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        Vec3d d = p.getRotationVec(1f);
        Fx.push(p, new Vec3d(d.x * 1.1, 0.95, d.z * 1.1));
        boolean[] done = {false};
        Fx.snd(w, p.getPos(), SoundEvents.ENTITY_ENDER_DRAGON_FLAP, 1.2f);
        Jjk.repeat(w, 50, 1, i -> {
            if (done[0] || !Fx.alive(p)) return;
            Fx.spawn(w, ParticleTypes.CLOUD, p.getPos(), 5, 0.3, 0.02);
            Fx.spawn(w, Fx.GOLD, p.getPos().add(0, 0.8, 0), 4, 0.4, 0);
            if (i > 6 && p.isOnGround()) {
                done[0] = true;
                slamImpact(p, w);
            } else if (i > 6 && i % 2 == 0) {
                p.addVelocity(0, -0.35, 0);
                p.velocityModified = true;
            }
        });
        return true;
    }

    private static void slamImpact(ServerPlayerEntity p, ServerWorld w) {
        Vec3d c = p.getPos();
        p.fallDistance = 0;
        BlockState below = w.getBlockState(p.getBlockPos().down());
        if (below.isAir()) below = Blocks.STONE.getDefaultState();
        Fx.snd(w, c, SoundEvents.ENTITY_GENERIC_EXPLODE, 0.6f);
        Fx.spawn(w, ParticleTypes.EXPLOSION_EMITTER, c, 1, 0, 0);
        Fx.spawn(w, new BlockStateParticleEffect(ParticleTypes.BLOCK, below), c.add(0, 0.3, 0), 120, 1.5, 0.3);
        for (int k = 1; k <= 7; k++) {
            final double r = k * 1.2;
            Jjk.later(w, k, () -> {
                Fx.ring(w, Fx.GOLD, c.add(0, 0.2, 0), r, (int) (r * 8));
                Fx.ring(w, ParticleTypes.CLOUD, c.add(0, 0.1, 0), r, (int) (r * 5));
            });
        }
        for (LivingEntity e : Fx.near(p, c, 8)) {
            Fx.hurt(p, e, 18f);
            Fx.push(e, Fx.center(e).subtract(c).normalize().multiply(1.4).add(0, 0.8, 0));
        }
        Fx.erase(w, c.add(0, -1, 0), 2.2);
        Jjk.flash(p, 0x44FFE090, 6);
    }

    /** Звёздная ярость: метеор с неба. */
    public static boolean meteor(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        Vec3d tgt = Fx.aim(p, 45);
        Vec3d from = tgt.add(6, 38, 4);
        Fx.snd(w, tgt, SoundEvents.ENTITY_GHAST_WARN, 0.6f);
        Jjk.repeat(w, 24, 1, i -> {
            if (i % 2 == 0) Fx.ring(w, Fx.RED, tgt.add(0, 0.2, 0), 6 - i * 0.15, 40);
            Vec3d pos = from.lerp(tgt, (i + 1) / 24.0);
            Fx.spawn(w, ParticleTypes.FLAME, pos, 25, 0.9, 0.05);
            Fx.spawn(w, Fx.ORANGE, pos, 12, 1.1, 0);
            Fx.spawn(w, ParticleTypes.LAVA, pos, 3, 0.8, 0);
            Fx.spawn(w, ParticleTypes.LARGE_SMOKE, pos, 8, 1.0, 0.02);
            if (i % 6 == 0) Fx.snd(w, pos, SoundEvents.ENTITY_BLAZE_SHOOT, 0.5f);
            if (i == 23) meteorImpact(p, w, tgt);
        });
        return true;
    }

    private static void meteorImpact(ServerPlayerEntity p, ServerWorld w, Vec3d c) {
        Fx.snd(w, c, SoundEvents.ENTITY_GENERIC_EXPLODE, 0.45f);
        Fx.spawn(w, ParticleTypes.EXPLOSION_EMITTER, c, 3, 1.5, 0);
        for (int k = 1; k <= 9; k++) {
            final double r = k * 1.4;
            Jjk.later(w, k, () -> {
                Fx.sphereShell(w, ParticleTypes.FLAME, c.add(0, 1, 0), r, 50);
                Fx.ring(w, Fx.ORANGE, c.add(0, 0.2, 0), r, (int) (r * 9));
            });
        }
        for (LivingEntity e : Fx.near(p, c, 11)) {
            double d = Fx.center(e).distanceTo(c);
            Fx.magic(p, e, (float) (8 + 22 * (1 - Math.min(1, d / 12.0))));
            e.setOnFireFor(6);
            Fx.push(e, Fx.center(e).subtract(c).normalize().multiply(1.8).add(0, 0.9, 0));
        }
        Fx.erase(w, c, 4.2);
        Jjk.flash(p, 0x44FFB060, 8);
    }

    /** Пике Гаруды: стремительный рывок сквозь врагов. */
    public static boolean garuda(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        Set<UUID> hit = new HashSet<>();
        Fx.snd(w, p.getPos(), SoundEvents.ENTITY_PHANTOM_SWOOP, 1.0f);
        Jjk.repeat(w, 9, 1, i -> {
            if (!Fx.alive(p)) return;
            Vec3d d = p.getRotationVec(1f);
            Fx.push(p, d.multiply(1.9));
            p.fallDistance = 0;
            double yaw = Math.toRadians(p.getYaw());
            Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
            Vec3d fwd = new Vec3d(-Math.sin(yaw), 0, Math.cos(yaw));
            Vec3d base = p.getPos().add(0, 1.2, 0);
            for (int k = 1; k <= 6; k++) {
                Vec3d off = right.multiply(k * 0.5).subtract(fwd.multiply(k * 0.3)).add(0, k * 0.12, 0);
                Fx.spawn(w, ParticleTypes.END_ROD, base.add(off), 1, 0.02, 0);
                Fx.spawn(w, Fx.GOLD, base.add(off), 1, 0.05, 0);
                Fx.spawn(w, ParticleTypes.END_ROD, base.subtract(off.x, -off.y, off.z), 1, 0.02, 0);
                Fx.spawn(w, Fx.GOLD, base.subtract(off.x, -off.y, off.z), 1, 0.05, 0);
            }
            for (LivingEntity e : Fx.near(p, base, 2.6)) {
                if (hit.add(e.getUuid())) {
                    Fx.hurt(p, e, 14f);
                    Fx.push(e, d.multiply(1.4).add(0, 0.4, 0));
                    Fx.spawn(w, ParticleTypes.CRIT, Fx.center(e), 20, 0.4, 0.3);
                }
            }
        });
        return true;
    }
}
