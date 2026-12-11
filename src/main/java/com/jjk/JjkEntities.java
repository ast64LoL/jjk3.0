package com.jjk;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.world.Heightmap;

public final class JjkEntities {
    private JjkEntities() {}

    public static EntityType<CurseEntity> CURSE;
    public static EntityType<CurseSpiderEntity> CURSE_SPIDER;
    public static EntityType<SpecialCurseEntity> SPECIAL_CURSE;

    public static void register() {
        CURSE = Registry.register(Registries.ENTITY_TYPE, new Identifier(Jjk.ID, "curse"),
            FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, CurseEntity::new)
                .dimensions(EntityDimensions.fixed(0.6f, 1.95f)).trackRangeBlocks(64).build());
        CURSE_SPIDER = Registry.register(Registries.ENTITY_TYPE, new Identifier(Jjk.ID, "curse_spider"),
            FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, CurseSpiderEntity::new)
                .dimensions(EntityDimensions.fixed(1.4f, 0.9f)).trackRangeBlocks(64).build());
        SPECIAL_CURSE = Registry.register(Registries.ENTITY_TYPE, new Identifier(Jjk.ID, "special_curse"),
            FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, SpecialCurseEntity::new)
                .dimensions(EntityDimensions.fixed(1.4f, 4.3f)).trackRangeBlocks(96).build());

        FabricDefaultAttributeRegistry.register(CURSE, CurseEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(CURSE_SPIDER, CurseSpiderEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(SPECIAL_CURSE, SpecialCurseEntity.createAttributes());

        SpawnRestriction.register(CURSE, SpawnRestriction.Location.ON_GROUND,
            Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, HostileEntity::canSpawnInDark);
        SpawnRestriction.register(CURSE_SPIDER, SpawnRestriction.Location.ON_GROUND,
            Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, HostileEntity::canSpawnInDark);

        // Естественное появление в Верхнем мире (ночью и в темноте)
        BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), SpawnGroup.MONSTER, CURSE, 40, 1, 3);
        BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), SpawnGroup.MONSTER, CURSE_SPIDER, 18, 1, 2);
    }
}
