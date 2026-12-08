package dev.aldo.mysterycat;

import dev.aldo.mysterycat.entity.CreepyCatEntity;
import dev.aldo.mysterycat.item.MysteryCatSpawnEggItem;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.passive.CatEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

public class MysteryCatMod implements ModInitializer {
    public static final String MOD_ID = "mystery_cat";

    /** Ticks between the vanilla cat spawning and it turning into the creepy cat. */
    public static final int TRANSFORM_TICKS = 60;

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    // ---- Entity -----------------------------------------------------------
    public static final RegistryKey<EntityType<?>> CREEPY_CAT_KEY =
        RegistryKey.of(RegistryKeys.ENTITY_TYPE, id("creepy_cat"));

    public static final EntityType<CreepyCatEntity> CREEPY_CAT = Registry.register(
        Registries.ENTITY_TYPE,
        CREEPY_CAT_KEY,
        EntityType.Builder.create(CreepyCatEntity::new, SpawnGroup.CREATURE)
            .dimensions(0.6f, 1.95f)
            .maxTrackingRange(10)
            .build(CREEPY_CAT_KEY)
    );

    // ---- Item -------------------------------------------------------------
    public static final RegistryKey<Item> EGG_KEY =
        RegistryKey.of(RegistryKeys.ITEM, id("mystery_cat_spawn_egg"));

    public static final Item MYSTERY_CAT_SPAWN_EGG = Registry.register(
        Registries.ITEM,
        EGG_KEY,
        new MysteryCatSpawnEggItem(new Item.Settings().registryKey(EGG_KEY))
    );

    // ---- Cats waiting to transform ---------------------------------------
    private static final List<Pending> PENDING = new ArrayList<>();

    private static final class Pending {
        final ServerWorld world;
        final UUID uuid;
        final int palette;
        int ticks = 0;

        Pending(ServerWorld world, UUID uuid, int palette) {
            this.world = world;
            this.uuid = uuid;
            this.palette = palette;
        }
    }

    /** Called by the spawn egg: the freshly spawned vanilla cat will transform shortly. */
    public static void scheduleTransform(ServerWorld world, CatEntity cat, int palette) {
        cat.setAiDisabled(true); // hold still while it "changes"
        PENDING.add(new Pending(world, cat.getUuid(), palette));
    }

    @Override
    public void onInitialize() {
        FabricDefaultAttributeRegistry.register(CREEPY_CAT, CreepyCatEntity.createCreepyCatAttributes());

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS)
            .register(entries -> entries.add(MYSTERY_CAT_SPAWN_EGG));

        ServerTickEvents.END_SERVER_TICK.register(MysteryCatMod::tickPending);
    }

    private static void tickPending(MinecraftServer server) {
        Iterator<Pending> it = PENDING.iterator();
        while (it.hasNext()) {
            Pending p = it.next();
            Entity e = p.world.getEntity(p.uuid);
            if (!(e instanceof CatEntity cat) || !cat.isAlive()) {
                it.remove();
                continue;
            }

            p.ticks++;
            ServerWorld world = p.world;

            if (p.ticks % 4 == 0) {
                world.spawnParticles(ParticleTypes.SMOKE,
                    cat.getX(), cat.getY() + 0.4, cat.getZ(), 3, 0.25, 0.25, 0.25, 0.01);
            }
            if (p.ticks == TRANSFORM_TICKS / 2) {
                world.playSound(null, cat.getX(), cat.getY(), cat.getZ(),
                    SoundEvents.ENTITY_CAT_HISS, SoundCategory.NEUTRAL, 1.0f, 0.6f);
            }

            if (p.ticks >= TRANSFORM_TICKS) {
                CreepyCatEntity creepy = CREEPY_CAT.create(world, SpawnReason.CONVERSION);
                if (creepy != null) {
                    creepy.setPosition(cat.getX(), cat.getY(), cat.getZ());
                    creepy.setYaw(cat.getYaw());
                    creepy.setPalette(p.palette);
                    creepy.setPersistent();
                    if (cat.hasCustomName()) {
                        creepy.setCustomName(cat.getCustomName());
                    }
                    world.spawnEntity(creepy);
                    world.spawnParticles(ParticleTypes.LARGE_SMOKE,
                        cat.getX(), cat.getY() + 0.8, cat.getZ(), 25, 0.3, 0.6, 0.3, 0.03);
                    world.playSound(null, cat.getX(), cat.getY(), cat.getZ(),
                        SoundEvents.ENTITY_ZOMBIE_VILLAGER_CONVERTED, SoundCategory.NEUTRAL, 1.0f, 0.5f);
                }
                cat.discard();
                it.remove();
            }
        }
    }
}
