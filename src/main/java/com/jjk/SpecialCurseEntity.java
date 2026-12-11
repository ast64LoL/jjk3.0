package com.jjk;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Особое проклятие — босс с полосой здоровья и тремя атаками. */
public class SpecialCurseEntity extends HostileEntity {
    private final ServerBossBar bossBar = new ServerBossBar(
        Text.literal("Особое проклятие"), BossBar.Color.PURPLE, BossBar.Style.NOTCHED_10);
    private int special = 100;

    public SpecialCurseEntity(EntityType<? extends SpecialCurseEntity> type, World world) {
        super(type, world);
        this.experiencePoints = 120;
        this.setCustomName(Text.literal("Особое проклятие"));
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
            .add(EntityAttributes.GENERIC_MAX_HEALTH, 260.0)
            .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.29)
            .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 11.0)
            .add(EntityAttributes.GENERIC_ARMOR, 6.0)
            .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.8)
            .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(2, new MeleeAttackGoal(this, 1.0, false));
        this.goalSelector.add(5, new WanderAroundFarGoal(this, 0.8));
        this.goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 12.0f));
        this.goalSelector.add(6, new LookAroundGoal(this));
        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    @Override
    public void onStartedTrackingBy(ServerPlayerEntity player) {
        super.onStartedTrackingBy(player);
        this.bossBar.addPlayer(player);
    }

    @Override
    public void onStoppedTrackingBy(ServerPlayerEntity player) {
        super.onStoppedTrackingBy(player);
        this.bossBar.removePlayer(player);
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        this.bossBar.setPercent(this.getHealth() / this.getMaxHealth());
        if (!(this.getWorld() instanceof ServerWorld w)) return;

        if (this.age % 4 == 0) {
            w.spawnParticles(ParticleTypes.SQUID_INK, getX(), getY() + 2.0, getZ(), 4, 0.8, 1.4, 0.8, 0.02);
            w.spawnParticles(Fx.CRIMSON, getX(), getY() + 2.0, getZ(), 3, 0.9, 1.5, 0.9, 0);
        }
        LivingEntity t = this.getTarget();
        if (t == null || !t.isAlive()) return;
        if (--special <= 0) {
            special = this.getHealth() < this.getMaxHealth() / 2 ? 60 : 100;
            switch (this.random.nextInt(3)) {
                case 0 -> shockwave(w);
                case 1 -> summon(w);
                default -> beam(w, t);
            }
        }
    }

    private void shockwave(ServerWorld w) {
        Vec3d c = this.getPos();
        w.playSound(null, getX(), getY(), getZ(), SoundEvents.ENTITY_GENERIC_EXPLODE, this.getSoundCategory(), 1f, 0.6f);
        for (int r = 2; r <= 8; r += 2) {
            for (int i = 0; i < r * 8; i++) {
                double a = Math.PI * 2 * i / (r * 8);
                w.spawnParticles(Fx.PURPLE, c.x + Math.cos(a) * r, c.y + 0.2, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
            }
        }
        for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class, getBoundingBox().expand(8),
            x -> x != this && x.isAlive() && !(x instanceof HostileEntity))) {
            e.damage(w.getDamageSources().mobAttack(this), 9f);
            Vec3d away = e.getPos().subtract(c);
            if (away.lengthSquared() > 1e-4) {
                Vec3d v = away.normalize().multiply(1.6).add(0, 0.6, 0);
                e.setVelocity(v);
                e.velocityModified = true;
            }
        }
    }

    private void summon(ServerWorld w) {
        for (int i = 0; i < 2; i++) {
            CurseEntity c = JjkEntities.CURSE.create(w);
            if (c == null) continue;
            c.refreshPositionAndAngles(getX() + (i == 0 ? 2.5 : -2.5), getY(), getZ() + 1.5, this.getYaw(), 0);
            w.spawnEntity(c);
            w.spawnParticles(ParticleTypes.PORTAL, c.getX(), c.getY() + 1, c.getZ(), 30, 0.4, 0.8, 0.4, 0.3);
        }
        w.playSound(null, getX(), getY(), getZ(), SoundEvents.ENTITY_EVOKER_PREPARE_SUMMON, this.getSoundCategory(), 1f, 0.7f);
    }

    private void beam(ServerWorld w, LivingEntity t) {
        Vec3d from = this.getEyePos();
        Vec3d to = t.getPos().add(0, t.getHeight() / 2, 0);
        Vec3d d = to.subtract(from);
        double len = d.length();
        if (len < 0.01) return;
        Vec3d dir = d.normalize();
        for (double s = 0; s < len; s += 0.5) {
            Vec3d pt = from.add(dir.multiply(s));
            w.spawnParticles(Fx.CRIMSON, pt.x, pt.y, pt.z, 2, 0.1, 0.1, 0.1, 0);
            w.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, pt.x, pt.y, pt.z, 1, 0.05, 0.05, 0.05, 0.01);
        }
        t.damage(w.getDamageSources().indirectMagic(this, this), 13f);
        t.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 100, 1));
        w.playSound(null, getX(), getY(), getZ(), SoundEvents.ENTITY_WARDEN_SONIC_BOOM, this.getSoundCategory(), 1f, 1.2f);
    }

    @Override
    public boolean tryAttack(Entity target) {
        boolean ok = super.tryAttack(target);
        if (ok && target instanceof LivingEntity l) {
            l.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 100, 1));
            l.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1));
        }
        return ok;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_WARDEN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_WARDEN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_WARDEN_DEATH;
    }
}
