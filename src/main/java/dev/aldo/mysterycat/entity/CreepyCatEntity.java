package dev.aldo.mysterycat.entity;

import dev.aldo.mysterycat.CatPalettes;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.world.World;

/**
 * A tall, two-legged, two-armed cat. It hunts creepers: walks up to one, grabs it
 * with one hand, lifts it overhead and punches it to death with the other hand.
 * The creeper never gets the chance to explode.
 */
public class CreepyCatEntity extends PathAwareEntity {
    public static final int ACTION_IDLE = 0;
    public static final int ACTION_REACH = 1;
    public static final int ACTION_LIFT = 2;
    public static final int ACTION_STRIKE = 3;
    public static final int ACTION_SLAM = 4;
    public static final int ACTION_VICTORY = 5;
    public static final int ACTION_CHARGE = 6;
    public static final int ACTION_ROAR = 7;

    private static final TrackedData<Integer> PALETTE =
        DataTracker.registerData(CreepyCatEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> ACTION =
        DataTracker.registerData(CreepyCatEntity.class, TrackedDataHandlerRegistry.INTEGER);

    /** Our own reference to the world (avoids depending on getWorld()/getEntityWorld() naming). */
    private final World ownWorld;

    private int lastAction = ACTION_IDLE;
    private int actionTicks = 0;
    private CreeperEntity heldCreeper;
    private int roarTicks = 0;

    public CreepyCatEntity(EntityType<? extends PathAwareEntity> type, World world) {
        super(type, world);
        this.ownWorld = world;
    }

    public static DefaultAttributeContainer.Builder createCreepyCatAttributes() {
        return MobEntity.createMobAttributes()
            .add(EntityAttributes.MAX_HEALTH, 40.0)
            .add(EntityAttributes.MOVEMENT_SPEED, 0.34)
            .add(EntityAttributes.FOLLOW_RANGE, 24.0)
            .add(EntityAttributes.ATTACK_DAMAGE, 3.0);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(PALETTE, 0);
        builder.add(ACTION, ACTION_IDLE);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(1, new GrabCreeperGoal(this, 1.15));
        this.goalSelector.add(2, new WanderAroundFarGoal(this, 0.8));
        this.goalSelector.add(3, new LookAtEntityGoal(this, PlayerEntity.class, 8.0f));
        this.goalSelector.add(4, new LookAroundGoal(this));
    }

    /** Called right after the transformation: the new monster roars for 2.5 seconds. */
    public void startRoar() {
        if (ownWorld instanceof ServerWorld sw) {
            roarTicks = 50;
            setAction(ACTION_ROAR);
            sw.playSound(null, getX(), getY(), getZ(),
                SoundEvents.ENTITY_RAVAGER_ROAR, SoundCategory.HOSTILE, 1.6f, 0.6f);
        }
    }

    public boolean isRoaring() {
        return roarTicks > 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (ownWorld instanceof ServerWorld sw) {
            if (roarTicks > 0) {
                roarTicks--;
                getNavigation().stop();
                if (roarTicks % 6 == 0) {
                    sw.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME,
                        getX(), getY() + 1.2, getZ(), 6, 0.5, 0.8, 0.5, 0.03);
                }
                if (roarTicks == 0) {
                    setAction(ACTION_IDLE);
                }
            } else if (getAction() == ACTION_IDLE && this.random.nextInt(400) == 0) {
                sw.playSound(null, getX(), getY(), getZ(),
                    SoundEvents.ENTITY_CAT_STRAY_AMBIENT, SoundCategory.HOSTILE, 1.2f, 0.4f);
            }
        }
        int action = getAction();
        if (action != lastAction) {
            lastAction = action;
            actionTicks = 0;
        } else {
            actionTicks++;
        }
    }

    // ---- accessors ---------------------------------------------------------

    public World level() {
        return ownWorld;
    }

    public int getPalette() {
        int p = this.dataTracker.get(PALETTE);
        return Math.max(0, Math.min(CatPalettes.NAMES.length - 1, p));
    }

    public void setPalette(int palette) {
        this.dataTracker.set(PALETTE, palette);
    }

    public int getAction() {
        return this.dataTracker.get(ACTION);
    }

    public void setAction(int action) {
        this.dataTracker.set(ACTION, action);
    }

    public int getActionTicks() {
        return actionTicks;
    }

    public void setHeldCreeper(CreeperEntity creeper) {
        this.heldCreeper = creeper;
    }

    /** Let go of a creeper (used when the goal ends, or the cat dies / is removed). */
    public void releaseHeldCreeper() {
        if (heldCreeper != null && heldCreeper.isAlive()) {
            heldCreeper.setAiDisabled(false);
            heldCreeper.setNoGravity(false);
        }
        heldCreeper = null;
    }

    @Override
    public void onDeath(DamageSource damageSource) {
        releaseHeldCreeper();
        super.onDeath(damageSource);
    }

    @Override
    public void remove(RemovalReason reason) {
        releaseHeldCreeper();
        super.remove(reason);
    }

    // ---- saving ------------------------------------------------------------

    @Override
    protected void writeCustomData(WriteView view) {
        super.writeCustomData(view);
        view.putInt("Palette", getPalette());
    }

    @Override
    protected void readCustomData(ReadView view) {
        super.readCustomData(view);
        setPalette(view.getInt("Palette", 0));
    }

    // ---- sounds ------------------------------------------------------------

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_CAT_STRAY_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_CAT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_CAT_DEATH;
    }
}
