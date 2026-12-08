package dev.aldo.mysterycat.item;

import dev.aldo.mysterycat.CatPalettes;
import dev.aldo.mysterycat.MysteryCatMod;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.passive.CatEntity;
import net.minecraft.entity.passive.CatVariant;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Spawns a vanilla cat with a random variant. After a short delay
 * (see {@link MysteryCatMod#TRANSFORM_TICKS}) it transforms into a creepy cat
 * that keeps the same variant "colors".
 */
public class MysteryCatSpawnEggItem extends Item {
    public MysteryCatSpawnEggItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        if (!(world instanceof ServerWorld serverWorld)) {
            return ActionResult.SUCCESS;
        }

        BlockPos pos = context.getBlockPos().offset(context.getSide());

        CatEntity cat = EntityType.CAT.create(serverWorld, SpawnReason.SPAWN_ITEM_USE);
        if (cat == null) {
            return ActionResult.FAIL;
        }

        // Pick a random vanilla cat variant
        Registry<CatVariant> variants = serverWorld.getRegistryManager().getOrThrow(RegistryKeys.CAT_VARIANT);
        RegistryEntry<CatVariant> variant = variants.getRandom(serverWorld.getRandom()).orElseThrow();
        String path = variant.getKey().map(key -> key.getValue().getPath()).orElse("tabby");

        cat.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        cat.setYaw(serverWorld.getRandom().nextFloat() * 360.0f);
        cat.setVariant(variant);
        cat.setPersistent();
        serverWorld.spawnEntity(cat);

        MysteryCatMod.scheduleTransform(serverWorld, cat, CatPalettes.indexOf(path));

        serverWorld.playSound(null, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5,
            SoundEvents.ENTITY_CAT_AMBIENT, SoundCategory.NEUTRAL, 1.0f, 1.0f);

        context.getStack().decrementUnlessCreative(1, context.getPlayer());
        return ActionResult.SUCCESS;
    }
}
