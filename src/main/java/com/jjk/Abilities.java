package com.jjk;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

public final class Abilities {
    private Abilities() {}

    /** Возвращает true, если способность сработала (тогда списывается ПЭ и включается перезарядка). */
    public static boolean cast(ServerPlayerEntity p, Ability a) {
        return switch (a) {
            case DISMANTLE -> dismantle(p);
            case CLEAVE -> cleave(p);
            case FUGA -> Ultimates.fuga(p);
            case SHRINE -> Ultimates.shrine(p);
            case BLUE -> Ultimates.blue(p);
            case RED -> Ultimates.red(p);
            case PURPLE -> Ultimates.purple(p);
            case INFINITY -> Ultimates.infinity(p);
            case VOID -> Ultimates.voidDomain(p);
            case DOGS -> dogs(p);
            case NUE -> nue(p);
            case SHADOW -> shadow(p);
            case SHADOW_STEP -> shadowStep(p);
            case STOP -> stop(p);
            case EXPLODE -> explode(p);
            case GETLOST -> getLost(p);
            case BOOGIE -> boogie(p);
            case BLACKFLASH -> blackFlash(p);
            case RATIO -> ratio(p);
            case OVERTIME -> overtime(p);
            case RIKA -> Ultimates.rika(p);
            case KATANA -> Ultimates.katana(p);
            case MIMIC -> Ultimates.mimic(p);
            case MASS_SLAM -> Ultimates.massSlam(p);
            case METEOR -> Ultimates.meteor(p);
            case GARUDA -> Ultimates.garuda(p);
        };
    }

    // ===================== СУКУНА =====================

    private static boolean dismantle(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        slash(p, 7f);
        // второй взмах другой рукой через 4 тика
        Jjk.later(w, 4, () -> {
            if (alive(p)) {
                p.swingHand(Hand.OFF_HAND, true);
                slash(p, 7f);
            }
        });
        return true;
    }

    private static void slash(ServerPlayerEntity p, float dmg) {
        ServerWorld w = p.getServerWorld();
        Vec3d eye = p.getEyePos();
        Vec3d dir = p.getRotationVec(1f);
        beam(w, ParticleTypes.SWEEP_ATTACK, eye.add(dir), dir, 20, 1.5);
        snd(p, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 0.7f);
        for (LivingEntity e : inLine(p, 20, 1.6)) {
            hurt(p, e, dmg);
        }
    }

    private static boolean cleave(ServerPlayerEntity p) {
        LivingEntity t = target(p, 25);
        if (t == null) return noTarget(p);
        ServerWorld w = p.getServerWorld();
        float dmg = Math.max(10f, t.getMaxHealth() * 0.5f); // «Разрез» подстраивается под прочность цели
        hurt(p, t, dmg);
        Vec3d c = center(t);
        fx(w, ParticleTypes.SWEEP_ATTACK, c, 6, 0.5, 0);
        fx(w, ParticleTypes.CRIT, c, 25, 0.5, 0.3);
        snd(p, SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 0.6f);
        return true;
    }

    // ===================== ГОДЖО =====================

    /** Синий и красный шары сходятся перед игроком. */
    // ===================== МЕГУМИ =====================

    private static boolean dogs(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        LivingEntity t = target(p, 25);
        long expire = w.getTime() + 20 * 45;
        for (int i = 0; i < 2; i++) {
            WolfEntity wolf = EntityType.WOLF.create(w);
            if (wolf == null) continue;
            double off = i == 0 ? 1.5 : -1.5;
            wolf.refreshPositionAndAngles(p.getX() + off, p.getY(), p.getZ() + 1.0, p.getYaw(), 0);
            wolf.setOwner(p);
            if (wolf.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH) != null) {
                wolf.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(30);
            }
            wolf.setHealth(30f);
            if (wolf.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE) != null) {
                wolf.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE).setBaseValue(8);
            }
            wolf.setCustomName(Text.literal(i == 0 ? "Божественный пёс (белый)" : "Божественный пёс (чёрный)"));
            if (t != null) wolf.setTarget(t);
            w.spawnEntity(wolf);
            Jjk.addSummon(wolf, expire);
            fx(w, ParticleTypes.SMOKE, wolf.getPos().add(0, 0.5, 0), 20, 0.4, 0.02);
        }
        snd(p, SoundEvents.ENTITY_WOLF_HOWL, 1.0f);
        return true;
    }

    private static boolean nue(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        LivingEntity t = target(p, 30);
        Vec3d pt = t != null ? t.getPos() : aim(p, 30);
        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(w);
        if (bolt != null) {
            bolt.refreshPositionAfterTeleport(pt.x, pt.y, pt.z);
            bolt.setChanneler(p);
            w.spawnEntity(bolt);
        }
        for (LivingEntity e : near(p, pt, 4)) {
            magic(p, e, 8f);
        }
        fx(w, ParticleTypes.ELECTRIC_SPARK, pt.add(0, 1, 0), 40, 1.0, 0.3);
        return true;
    }

    private static boolean shadow(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        for (LivingEntity e : near(p, p.getPos(), 7)) {
            e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 4));
            e.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 100, 1));
            fx(w, ParticleTypes.SQUID_INK, e.getPos().add(0, 0.2, 0), 25, 0.4, 0.02);
        }
        ring(w, ParticleTypes.SQUID_INK, p.getPos().add(0, 0.1, 0), 7.0, 60);
        snd(p, SoundEvents.ENTITY_ILLUSIONER_CAST_SPELL, 0.8f);
        return true;
    }

    private static boolean shadowStep(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        Vec3d dir = p.getRotationVec(1f);
        Vec3d from = p.getPos();
        double dist = Math.max(0, Math.min(12, p.getEyePos().distanceTo(aim(p, 14)) - 1.2));
        if (dist < 2) {
            Jjk.msg(p, "§cСлишком мало места");
            return false;
        }
        Vec3d dest = from.add(dir.x * dist, dir.y * dist, dir.z * dist);
        for (double d = 0; d < dist; d += 0.6) {
            fx(w, ParticleTypes.SQUID_INK, from.add(dir.multiply(d)).add(0, 1, 0), 3, 0.25, 0.02);
        }
        fx(w, ParticleTypes.SQUID_INK, from.add(0, 1, 0), 40, 0.5, 0.1);
        p.requestTeleport(dest.x, dest.y, dest.z);
        fx(w, ParticleTypes.SQUID_INK, dest.add(0, 1, 0), 40, 0.5, 0.1);
        snd(p, SoundEvents.ENTITY_ENDERMAN_TELEPORT, 0.7f);
        return true;
    }

    // ===================== ИНУМАКИ =====================

    private static boolean stop(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        for (LivingEntity e : near(p, p.getPos(), 10)) {
            e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 80, 6));
            e.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 80, 1));
            fx(w, ParticleTypes.ENCHANT, center(e), 30, 0.5, 0.5);
        }
        ring(w, ParticleTypes.ENCHANT, p.getPos().add(0, 1, 0), 10.0, 80);
        snd(p, SoundEvents.ENTITY_EVOKER_CAST_SPELL, 1.0f);
        p.sendMessage(Text.literal("§5«Замри!»"), false);
        return true;
    }

    private static boolean explode(ServerPlayerEntity p) {
        LivingEntity t = target(p, 20);
        if (t == null) return noTarget(p);
        ServerWorld w = p.getServerWorld();
        magic(p, t, 14f);
        fx(w, ParticleTypes.EXPLOSION, center(t), 3, 0.5, 0);
        snd(p, SoundEvents.ENTITY_GENERIC_EXPLODE, 1.0f);
        p.sendMessage(Text.literal("§5«Взорвись!»"), false);
        return true;
    }

    private static boolean getLost(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        for (LivingEntity e : near(p, p.getPos(), 8)) {
            Vec3d away = center(e).subtract(center(p)).normalize().multiply(2.0).add(0, 0.6, 0);
            e.setVelocity(away);
            e.velocityModified = true;
            hurt(p, e, 3f);
        }
        ring(w, ParticleTypes.CLOUD, p.getPos().add(0, 0.5, 0), 4.0, 50);
        snd(p, SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, 1.0f);
        p.sendMessage(Text.literal("§5«Прочь!»"), false);
        return true;
    }

    // ===================== ТОДО =====================

    private static boolean boogie(ServerPlayerEntity p) {
        LivingEntity t = target(p, 35);
        if (t == null) return noTarget(p);
        ServerWorld w = p.getServerWorld();
        Vec3d a = p.getPos();
        Vec3d b = t.getPos();
        fx(w, ParticleTypes.PORTAL, a.add(0, 1, 0), 40, 0.5, 0.5);
        fx(w, ParticleTypes.PORTAL, b.add(0, 1, 0), 40, 0.5, 0.5);
        t.requestTeleport(a.x, a.y, a.z);
        p.requestTeleport(b.x, b.y, b.z);
        p.fallDistance = 0;
        snd(p, SoundEvents.ENTITY_ENDERMAN_TELEPORT, 1.2f);
        return true;
    }

    private static boolean blackFlash(ServerPlayerEntity p) {
        LivingEntity t = target(p, 5);
        if (t == null) return noTarget(p);
        ServerWorld w = p.getServerWorld();
        hurt(p, t, 24f);
        Vec3d push = center(t).subtract(center(p)).normalize().multiply(1.2).add(0, 0.3, 0);
        t.setVelocity(push);
        t.velocityModified = true;
        fx(w, ParticleTypes.EXPLOSION, center(t), 2, 0.3, 0);
        fx(w, ParticleTypes.ELECTRIC_SPARK, center(t), 50, 0.6, 0.5);
        fx(w, ParticleTypes.CRIT, center(t), 30, 0.6, 0.5);
        snd(p, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 2.0f);
        return true;
    }

    // ===================== НАНАМИ =====================

    private static boolean ratio(ServerPlayerEntity p) {
        LivingEntity t = target(p, 5);
        if (t == null) return noTarget(p);
        float dmg = Math.max(6f, Math.min(40f, t.getMaxHealth() * 0.3f)); // слабая точка 7:3
        hurt(p, t, dmg);
        fx(p.getServerWorld(), ParticleTypes.CRIT, center(t), 30, 0.4, 0.4);
        snd(p, SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 1.0f);
        return true;
    }

    private static boolean overtime(ServerPlayerEntity p) {
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 300, 1));
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 300, 1));
        ring(p.getServerWorld(), ParticleTypes.CRIT, p.getPos().add(0, 1, 0), 1.0, 30);
        snd(p, SoundEvents.ENTITY_EVOKER_CAST_SPELL, 1.5f);
        return true;
    }

    // ===================== ВСПОМОГАТЕЛЬНОЕ =====================

    private static boolean alive(ServerPlayerEntity p) {
        return p.isAlive() && !p.isRemoved();
    }

    private static boolean noTarget(ServerPlayerEntity p) {
        Jjk.msg(p, "§cНет цели в прицеле");
        return false;
    }

    private static boolean friendly(ServerPlayerEntity p, Entity e) {
        if (e == p) return true;
        return e instanceof TameableEntity t && t.getOwnerUuid() != null && t.getOwnerUuid().equals(p.getUuid());
    }

    private static Vec3d center(Entity e) {
        return e.getPos().add(0, e.getHeight() / 2.0, 0);
    }

    /** Точка, куда смотрит игрок (до блока или на максимальной дистанции). */
    private static Vec3d aim(ServerPlayerEntity p, double range) {
        return p.raycast(range, 1f, false).getPos();
    }

    /** Живая цель в прицеле. */
    private static LivingEntity target(ServerPlayerEntity p, double range) {
        Vec3d s = p.getEyePos();
        Vec3d d = p.getRotationVec(1f);
        Vec3d e = s.add(d.multiply(range));
        Box box = p.getBoundingBox().stretch(d.multiply(range)).expand(1.0);
        EntityHitResult r = ProjectileUtil.raycast(p, s, e, box,
            x -> x instanceof LivingEntity && x.isAlive() && !x.isSpectator() && !friendly(p, x), range * range);
        return r == null ? null : (LivingEntity) r.getEntity();
    }

    /** Существа на линии взгляда. */
    private static List<LivingEntity> inLine(ServerPlayerEntity p, double range, double width) {
        ServerWorld w = p.getServerWorld();
        Vec3d s = p.getEyePos();
        Vec3d d = p.getRotationVec(1f);
        Box box = p.getBoundingBox().stretch(d.multiply(range)).expand(width + 1);
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class, box, x -> x.isAlive() && !friendly(p, x))) {
            Vec3d v = center(e).subtract(s);
            double t = v.dotProduct(d);
            if (t < 0 || t > range) continue;
            if (v.subtract(d.multiply(t)).length() <= width) out.add(e);
        }
        return out;
    }

    /** Существа в радиусе. */
    private static List<LivingEntity> near(ServerPlayerEntity p, Vec3d c, double r) {
        Box box = new Box(c.x - r, c.y - r, c.z - r, c.x + r, c.y + r, c.z + r);
        return p.getServerWorld().getEntitiesByClass(LivingEntity.class, box,
            x -> x.isAlive() && !friendly(p, x) && x.getPos().distanceTo(c) <= r);
    }

    private static void hurt(ServerPlayerEntity p, LivingEntity e, float amount) {
        e.damage(p.getServerWorld().getDamageSources().playerAttack(p), amount);
    }

    private static void magic(ServerPlayerEntity p, LivingEntity e, float amount) {
        e.damage(p.getServerWorld().getDamageSources().indirectMagic(p, p), amount);
    }

    private static void fx(ServerWorld w, ParticleEffect pe, Vec3d pos, int n, double spread, double speed) {
        w.spawnParticles(pe, pos.x, pos.y, pos.z, n, spread, spread, spread, speed);
    }

    private static void beam(ServerWorld w, ParticleEffect pe, Vec3d start, Vec3d dir, double len, double step) {
        for (double d = 0; d < len; d += step) {
            Vec3d pt = start.add(dir.multiply(d));
            w.spawnParticles(pe, pt.x, pt.y, pt.z, 1, 0.1, 0.1, 0.1, 0);
        }
    }

    private static void ring(ServerWorld w, ParticleEffect pe, Vec3d c, double r, int n) {
        for (int i = 0; i < n; i++) {
            double ang = 2 * Math.PI * i / n;
            w.spawnParticles(pe, c.x + Math.cos(ang) * r, c.y, c.z + Math.sin(ang) * r, 1, 0, 0, 0, 0);
        }
    }

    private static void snd(ServerPlayerEntity p, SoundEvent s, float pitch) {
        p.getServerWorld().playSound(null, p.getX(), p.getY(), p.getZ(), s, SoundCategory.PLAYERS, 1.0f, pitch);
    }
}
