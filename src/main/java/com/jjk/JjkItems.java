package com.jjk;

import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

import java.util.EnumMap;
import java.util.Map;

public final class JjkItems {
    private JjkItems() {}

    public static final Map<Technique, JjkArmorItem[]> ARMOR = new EnumMap<>(Technique.class);

    public static Item CURSE_ORB;
    public static Item CURSE_SEAL;
    public static Item SUKUNA_FINGER;
    public static Item EGG_CURSE;
    public static Item EGG_SPIDER;
    public static Item EGG_BOSS;

    /** Проклятая сфера: даёт 40 ПЭ. */
    static class OrbItem extends Item {
        OrbItem(Settings s) { super(s); }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            if (!world.isClient && user instanceof ServerPlayerEntity sp) {
                Jjk.addEnergy(sp, 40f);
                Jjk.msg(sp, "§b+40 ПЭ");
                world.playSound(null, user.getX(), user.getY(), user.getZ(),
                    SoundEvents.BLOCK_BEACON_POWER_SELECT, SoundCategory.PLAYERS, 1f, 1.6f);
                if (!sp.getAbilities().creativeMode) stack.decrement(1);
            }
            return TypedActionResult.success(stack, world.isClient);
        }
    }

    /** Печать: призывает Особое проклятие. */
    static class SealItem extends Item {
        SealItem(Settings s) { super(s); }

        @Override
        public ActionResult useOnBlock(ItemUsageContext ctx) {
            if (!(ctx.getWorld() instanceof ServerWorld w)) return ActionResult.SUCCESS;
            BlockPos pos = ctx.getBlockPos().offset(ctx.getSide());
            SpecialCurseEntity boss = JjkEntities.SPECIAL_CURSE.create(w);
            if (boss == null) return ActionResult.FAIL;
            float yaw = ctx.getPlayer() != null ? ctx.getPlayer().getYaw() + 180f : 0f;
            boss.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0f);
            w.spawnEntity(boss);
            w.getServer().getPlayerManager().broadcast(Text.literal("§5Печать сломана. Явилось Особое проклятие!"), false);
            if (ctx.getPlayer() == null || !ctx.getPlayer().getAbilities().creativeMode) {
                ctx.getStack().decrement(1);
            }
            return ActionResult.SUCCESS;
        }
    }

    /** Палец: даёт технику Сукуны. */
    static class FingerItem extends Item {
        FingerItem(Settings s) { super(s); }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            if (!world.isClient && user instanceof ServerPlayerEntity sp) {
                Jjk.assign(sp, JjkState.get(sp.getServer()), Technique.SUKUNA);
                world.playSound(null, user.getX(), user.getY(), user.getZ(),
                    SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.PLAYERS, 0.8f, 0.7f);
                Jjk.flash(sp, 0xAA600000, 40);
                if (!sp.getAbilities().creativeMode) stack.decrement(1);
            }
            return TypedActionResult.success(stack, world.isClient);
        }
    }

    private static Item reg(String id, Item item) {
        return Registry.register(Registries.ITEM, new Identifier(Jjk.ID, id), item);
    }

    public static void register() {
        ArmorItem.Type[] types = {
            ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS
        };
        String[] names = {"helmet", "chestplate", "leggings", "boots"};

        for (Technique t : Technique.values()) {
            JjkArmorMaterial mat = new JjkArmorMaterial(Jjk.ID + ":" + t.id);
            JjkArmorItem[] items = new JjkArmorItem[4];
            for (int i = 0; i < 4; i++) {
                items[i] = Registry.register(Registries.ITEM,
                    new Identifier(Jjk.ID, t.id + "_" + names[i]),
                    new JjkArmorItem(mat, types[i], t, new FabricItemSettings()));
            }
            ARMOR.put(t, items);
        }

        CURSE_ORB = reg("curse_orb", new OrbItem(new FabricItemSettings().maxCount(16)));
        CURSE_SEAL = reg("curse_seal", new SealItem(new FabricItemSettings().maxCount(4)));
        SUKUNA_FINGER = reg("sukuna_finger", new FingerItem(new FabricItemSettings().maxCount(1)));
        EGG_CURSE = reg("curse_spawn_egg", new SpawnEggItem(JjkEntities.CURSE, 0x3B2F4D, 0xC6F23A, new FabricItemSettings()));
        EGG_SPIDER = reg("curse_spider_spawn_egg", new SpawnEggItem(JjkEntities.CURSE_SPIDER, 0x1D1626, 0xB02A4A, new FabricItemSettings()));
        EGG_BOSS = reg("special_curse_spawn_egg", new SpawnEggItem(JjkEntities.SPECIAL_CURSE, 0x241230, 0xFF3030, new FabricItemSettings()));

        Registry.register(Registries.ITEM_GROUP, new Identifier(Jjk.ID, "main"),
            FabricItemGroup.builder()
                .icon(() -> new ItemStack(ARMOR.get(Technique.GOJO)[0]))
                .displayName(Text.translatable("itemGroup.jjk.main"))
                .entries((ctx, entries) -> {
                    for (JjkArmorItem[] arr : ARMOR.values()) {
                        for (JjkArmorItem it : arr) entries.add(it);
                    }
                    entries.add(CURSE_ORB);
                    entries.add(CURSE_SEAL);
                    entries.add(SUKUNA_FINGER);
                    entries.add(EGG_CURSE);
                    entries.add(EGG_SPIDER);
                    entries.add(EGG_BOSS);
                })
                .build());
    }

    /** Если на игроке полный комплект одного персонажа — возвращает его технику, иначе null. */
    public static Technique fullSet(ServerPlayerEntity p) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        Technique found = null;
        for (EquipmentSlot s : slots) {
            ItemStack st = p.getEquippedStack(s);
            if (!(st.getItem() instanceof JjkArmorItem a)) return null;
            if (found == null) found = a.technique;
            else if (found != a.technique) return null;
        }
        return found;
    }
}
