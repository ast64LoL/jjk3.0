package com.jjk;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Общие помощники для эффектов и способностей. */
public final class Fx {
    private Fx() {}

    public static final DustParticleEffect BLUE = dust(0.25f, 0.65f, 1.0f, 1.5f);
    public static final DustParticleEffect RED = dust(1.0f, 0.12f, 0.12f, 1.5f);
    public static final DustParticleEffect PURPLE = dust(0.72f, 0.2f, 1.0f, 1.8f);
    public static final DustParticleEffect WHITE = dust(1f, 1f, 1f, 1.3f);
    public static final DustParticleEffect ORANGE = dust(1.0f, 0.5f, 0.1f, 1.8f);
    public static final DustParticleEffect GOLD = dust(1.0f, 0.8f, 0.2f, 1.4f);
    public static final DustParticleEffect CRIMSON = dust(0.8f, 0.05f, 0.1f, 1.2f);

    public static DustParticleEffect dust(float r, float g, float b, float size) {
        return new DustParticleEffect(new Vector3f(r, g, b), size);
    }

    public static boolean alive(ServerPlayerEntity p) {
        return p.isAlive() && !p.isRemoved();
    }

    public static boolean friendly(ServerPlayerEntity p, Entity e) {
        if (e == p) return true;
        return e instanceof TameableEntity t && t.getOwnerUuid() != null && t.getOwnerUuid().equals(p.getUuid());
    }

    public static Vec3d center(Entity e) {
        return e.getPos().add(0, e.getHeight() / 2.0, 0);
    }

    /** Точка, куда смотрит игрок. */
    public static Vec3d aim(ServerPlayerEntity p, double range) {
        return p.raycast(range, 1f, false).getPos();
    }

    public static LivingEntity target(ServerPlayerEntity p, double range) {
        Vec3d s = p.getEyePos();
        Vec3d d = p.getRotationVec(1f);
        Vec3d e = s.add(d.multiply(range));
        Box box = p.getBoundingBox().stretch(d.multiply(range)).expand(1.0);
        EntityHitResult r = ProjectileUtil.raycast(p, s, e, box,
            x -> x instanceof LivingEntity && x.isAlive() && !x.isSpectator() && !friendly(p, x), range * range);
        return r == null ? null : (LivingEntity) r.getEntity();
    }

    public static List<LivingEntity> near(ServerPlayerEntity p, Vec3d c, double r) {
        Box box = new Box(c.x - r, c.y - r, c.z - r, c.x + r, c.y + r, c.z + r);
        return p.getServerWorld().getEntitiesByClass(LivingEntity.class, box,
            x -> x.isAlive() && !friendly(p, x) && center(x).distanceTo(c) <= r + x.getWidth() / 2.0);
    }

    public static List<LivingEntity> inLine(ServerPlayerEntity p, double range, double width) {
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

    public static void hurt(ServerPlayerEntity p, LivingEntity e, float amount) {
        e.damage(p.getServerWorld().getDamageSources().playerAttack(p), amount);
    }

    public static void magic(ServerPlayerEntity p, LivingEntity e, float amount) {
        DamageSource src = p.getServerWorld().getDamageSources().indirectMagic(p, p);
        e.damage(src, amount);
    }

    public static void push(Entity e, Vec3d v) {
        e.setVelocity(v);
        e.velocityModified = true;
    }

    public static void spawn(ServerWorld w, ParticleEffect pe, Vec3d pos, int n, double spread, double speed) {
        w.spawnParticles(pe, pos.x, pos.y, pos.z, n, spread, spread, spread, speed);
    }

    public static void beam(ServerWorld w, ParticleEffect pe, Vec3d start, Vec3d dir, double len, double step) {
        for (double d = 0; d < len; d += step) {
            Vec3d pt = start.add(dir.multiply(d));
            w.spawnParticles(pe, pt.x, pt.y, pt.z, 1, 0.08, 0.08, 0.08, 0);
        }
    }

    /** Горизонтальное кольцо. */
    public static void ring(ServerWorld w, ParticleEffect pe, Vec3d c, double r, int n) {
        for (int i = 0; i < n; i++) {
            double ang = 2 * Math.PI * i / n;
            w.spawnParticles(pe, c.x + Math.cos(ang) * r, c.y, c.z + Math.sin(ang) * r, 1, 0, 0, 0, 0);
        }
    }

    /** Случайные точки на поверхности сферы. */
    public static void sphereShell(ServerWorld w, ParticleEffect pe, Vec3d c, double r, int n) {
        Random rnd = w.random;
        for (int i = 0; i < n; i++) {
            double x = rnd.nextGaussian(), y = rnd.nextGaussian(), z = rnd.nextGaussian();
            double len = Math.sqrt(x * x + y * y + z * z);
            if (len < 1e-6) continue;
            w.spawnParticles(pe, c.x + x / len * r, c.y + y / len * r, c.z + z / len * r, 1, 0, 0, 0, 0);
        }
    }

    public static void snd(ServerWorld w, Vec3d pos, SoundEvent s, float pitch) {
        w.playSound(null, pos.x, pos.y, pos.z, s, SoundCategory.PLAYERS, 1.0f, pitch);
    }

    /** Стирает блоки в сфере (если включено в настройках мода). Не трогает бедрок, контейнеры и жидкости. */
    public static void erase(ServerWorld w, Vec3d c, double r) {
        if (!Jjk.BREAK_BLOCKS) return;
        int ri = (int) Math.ceil(r);
        BlockPos.Mutable bp = new BlockPos.Mutable();
        for (int dx = -ri; dx <= ri; dx++) {
            for (int dy = -ri; dy <= ri; dy++) {
                for (int dz = -ri; dz <= ri; dz++) {
                    if (dx * dx + dy * dy + dz * dz > r * r) continue;
                    bp.set(c.x + dx, c.y + dy, c.z + dz);
                    BlockState st = w.getBlockState(bp);
                    if (st.isAir() || st.hasBlockEntity()) continue;
                    float h = st.getHardness(w, bp);
                    if (h < 0 || h > 60) continue;
                    w.setBlockState(bp.toImmutable(), Blocks.AIR.getDefaultState());
                }
            }
        }
    }
}
