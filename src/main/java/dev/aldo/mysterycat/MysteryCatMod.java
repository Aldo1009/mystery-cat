package dev.aldo.mysterycat;

import dev.aldo.mysterycat.entity.CreepyCatEntity;
import dev.aldo.mysterycat.item.MysteryCatSpawnEggItem;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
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
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

public class MysteryCatMod implements ModInitializer {
    public static final String MOD_ID = "mystery_cat";

    /** Length of the transformation sequence (100 ticks = 5 seconds). */
    public static final int TRANSFORM_TICKS = 100;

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
            .dimensions(0.9f, 2.4f)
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
        final double x, y, z;
        final float yaw;
        int ticks = 0;

        Pending(ServerWorld world, CatEntity cat, int palette) {
            this.world = world;
            this.uuid = cat.getUuid();
            this.palette = palette;
            this.x = cat.getX();
            this.y = cat.getY();
            this.z = cat.getZ();
            this.yaw = cat.getYaw();
        }
    }

    /** Called by the spawn egg: the freshly spawned vanilla cat will transform shortly. */
    public static void scheduleTransform(ServerWorld world, CatEntity cat, int palette) {
        cat.setAiDisabled(true);   // hold still while it "changes"
        cat.setNoGravity(true);    // it is about to levitate
        PENDING.add(new Pending(world, cat, palette));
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
            if (animate(p, cat)) {
                it.remove();
            }
        }
    }

    // ---- the transformation sequence ------------------------------------------
    //  0-60  : cat levitates, spinning faster and faster; soul-fire helixes + enchant glyphs
    //  40    : lightning strike
    //  40-100: violent shaking, smoke and portal particles, eerie screams
    //  100   : cat explodes into a burst of soul fire and the Creepy Cat appears

    private static boolean animate(Pending p, CatEntity cat) {
        ServerWorld w = p.world;
        int t = p.ticks;
        double ft = t / (double) TRANSFORM_TICKS;

        // --- movement: rise, spin, shake
        double rise = 1.3 * Math.sin(Math.min(1.0, t / 60.0) * Math.PI / 2.0);
        double shake = t > 40 ? Math.min(1.0, (t - 40) / 40.0) * 0.13 : 0.0;
        double sx = (w.getRandom().nextDouble() - 0.5) * 2.0 * shake;
        double sz = (w.getRandom().nextDouble() - 0.5) * 2.0 * shake;
        double sy = (w.getRandom().nextDouble() - 0.5) * shake;
        cat.setPosition(p.x + sx, p.y + rise + sy, p.z + sz);
        cat.setVelocity(Vec3d.ZERO);
        float spin = (float) (p.yaw + t * t * 0.09);
        cat.setYaw(spin);
        cat.setBodyYaw(spin);
        cat.setHeadYaw(spin);

        // --- soul-fire helixes
        for (int arm = 0; arm < 3; arm++) {
            double ang = t * 0.35 + arm * (Math.PI * 2.0 / 3.0);
            double r = 1.0 - 0.5 * ft;
            double y = p.y + 0.1 + ((t * 0.05 + arm * 0.7) % 2.4);
            w.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME,
                p.x + Math.cos(ang) * r, y, p.z + Math.sin(ang) * r, 1, 0.0, 0.0, 0.0, 0.0);
        }

        // --- enchant glyphs swirling into the cat
        w.spawnParticles(ParticleTypes.ENCHANT,
            cat.getX(), cat.getY() + 1.0, cat.getZ(), 4, 0.6, 0.6, 0.6, 0.5);

        // --- expanding ground ring
        if (t % 2 == 0) {
            double rr = 0.4 + (t % 24) * 0.07;
            for (int i = 0; i < 14; i++) {
                double a = i * (Math.PI * 2.0 / 14.0) + t * 0.1;
                w.spawnParticles(ParticleTypes.SMOKE,
                    p.x + Math.cos(a) * rr, p.y + 0.05, p.z + Math.sin(a) * rr, 1, 0.0, 0.02, 0.0, 0.0);
            }
        }

        // --- dark phase
        if (t >= 40) {
            w.spawnParticles(ParticleTypes.LARGE_SMOKE,
                cat.getX(), cat.getY() + 0.8, cat.getZ(), 2, 0.3, 0.5, 0.3, 0.02);
            w.spawnParticles(ParticleTypes.PORTAL,
                cat.getX(), cat.getY() + 1.0, cat.getZ(), 6, 0.4, 0.7, 0.4, 0.6);
        }

        // --- sounds and lightning
        if (t == 3)  sound(w, cat, SoundEvents.ENTITY_CAT_HISS, 1.0f, 0.5f);
        if (t == 20) sound(w, cat, SoundEvents.ENTITY_ENDERMAN_SCREAM, 0.6f, 0.4f);
        if (t == 40) {
            strike(w, p.x, p.y, p.z);
            sound(w, cat, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 1.0f, 1.0f);
        }
        if (t == 60) sound(w, cat, SoundEvents.ENTITY_CAT_HISS, 1.2f, 0.4f);
        if (t == 80) sound(w, cat, SoundEvents.ENTITY_ENDERMAN_SCREAM, 0.8f, 0.3f);

        // --- finale
        if (t >= TRANSFORM_TICKS) {
            finish(p, cat);
            return true;
        }
        return false;
    }

    private static void finish(Pending p, CatEntity cat) {
        ServerWorld w = p.world;

        CreepyCatEntity creepy = CREEPY_CAT.create(w, SpawnReason.CONVERSION);
        if (creepy != null) {
            creepy.setPosition(p.x, p.y, p.z);
            creepy.setYaw(p.yaw);
            creepy.setPalette(p.palette);
            creepy.setPersistent();
            if (cat.hasCustomName()) {
                creepy.setCustomName(cat.getCustomName());
            }
            w.spawnEntity(creepy);
            creepy.startRoar();
        }

        double cx = cat.getX();
        double cy = cat.getY() + 1.0;
        double cz = cat.getZ();

        // burst ring of soul fire + smoke
        for (int i = 0; i < 40; i++) {
            double a = i * (Math.PI * 2.0 / 40.0);
            w.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME,
                p.x + Math.cos(a) * 1.2, p.y + 0.3, p.z + Math.sin(a) * 1.2, 2, 0.0, 0.1, 0.0, 0.08);
        }
        w.spawnParticles(ParticleTypes.EXPLOSION, cx, cy, cz, 1, 0.0, 0.0, 0.0, 0.0);
        w.spawnParticles(ParticleTypes.LARGE_SMOKE, cx, cy, cz, 50, 0.5, 0.8, 0.5, 0.06);
        w.spawnParticles(ParticleTypes.SOUL, cx, cy, cz, 30, 0.5, 0.8, 0.5, 0.12);
        w.spawnParticles(ParticleTypes.CRIT, cx, cy, cz, 40, 0.6, 0.8, 0.6, 0.6);

        strike(w, p.x, p.y, p.z);
        sound(w, cat, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 1.0f, 0.8f);
        sound(w, cat, SoundEvents.ENTITY_WITHER_SPAWN, 0.6f, 1.5f);
        sound(w, cat, SoundEvents.ENTITY_ZOMBIE_VILLAGER_CONVERTED, 1.0f, 0.5f);

        cat.discard();
    }

    private static void sound(ServerWorld w, CatEntity cat, SoundEvent s, float volume, float pitch) {
        w.playSound(null, cat.getX(), cat.getY(), cat.getZ(), s, SoundCategory.NEUTRAL, volume, pitch);
    }

    /** Visual-only lightning: no damage, no fire. */
    private static void strike(ServerWorld w, double x, double y, double z) {
        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(w, SpawnReason.EVENT);
        if (bolt != null) {
            bolt.setPosition(x, y, z);
            bolt.setCosmetic(true);
            w.spawnEntity(bolt);
        }
    }
}
