package dev.aldo.mysterycat.entity;

import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/**
 * 1. APPROACH - walk to the nearest creeper (reaching with the right arm when close)
 * 2. LIFT     - clamp the right hand around it and raise it overhead (AI + gravity off,
 *               fuse frozen so it can never explode)
 * 3. STRIKE   - wind up and punch it with the left hand; the creeper dies
 */
public class GrabCreeperGoal extends Goal {
    private enum Phase { APPROACH, LIFT, STRIKE, DONE }

    private static final double SEARCH_RANGE = 16.0;
    private static final double GRAB_DISTANCE_SQ = 2.6;
    private static final int LIFT_TICKS = 28;
    private static final int STRIKE_HIT_TICK = 8;
    private static final int STRIKE_END_TICK = 18;

    private final CreepyCatEntity cat;
    private final double speed;

    private CreeperEntity target;
    private Phase phase = Phase.DONE;
    private int timer;
    private int approachTimer;
    private float grabYaw;
    private int nextAllowedAge;

    public GrabCreeperGoal(CreepyCatEntity cat, double speed) {
        this.cat = cat;
        this.speed = speed;
        this.setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    @Override
    public boolean canStart() {
        if (cat.age < nextAllowedAge) return false;

        List<CreeperEntity> creepers = cat.level().getEntitiesByClass(
            CreeperEntity.class,
            cat.getBoundingBox().expand(SEARCH_RANGE, 6.0, SEARCH_RANGE),
            c -> c.isAlive() && !c.isAiDisabled() && !c.isIgnited()
        );
        if (creepers.isEmpty()) return false;

        creepers.sort(Comparator.comparingDouble(cat::squaredDistanceTo));
        target = creepers.get(0);
        return true;
    }

    @Override
    public boolean shouldContinue() {
        return phase != Phase.DONE && target != null && target.isAlive() && cat.isAlive();
    }

    @Override
    public void start() {
        phase = Phase.APPROACH;
        timer = 0;
        approachTimer = 0;
    }

    @Override
    public void stop() {
        cat.setAction(CreepyCatEntity.ACTION_IDLE);
        cat.releaseHeldCreeper();
        cat.getNavigation().stop();
        target = null;
        phase = Phase.DONE;
        nextAllowedAge = cat.age + 20;
    }

    @Override
    public boolean canStop() {
        // Never interrupt mid-grab; the creeper would be left floating.
        return phase == Phase.APPROACH || phase == Phase.DONE;
    }

    @Override
    public void tick() {
        if (target == null) return;

        switch (phase) {
            case APPROACH -> tickApproach();
            case LIFT -> tickLift();
            case STRIKE -> tickStrike();
            default -> { }
        }
    }

    // ---- phases ------------------------------------------------------------

    private void tickApproach() {
        approachTimer++;
        cat.getLookControl().lookAt(target, 30.0f, 30.0f);
        cat.getNavigation().startMovingTo(target, speed);

        double distSq = cat.squaredDistanceTo(target);

        // Arm out as we get close
        cat.setAction(distSq < 16.0 ? CreepyCatEntity.ACTION_REACH : CreepyCatEntity.ACTION_IDLE);

        if (distSq <= GRAB_DISTANCE_SQ) {
            // Grab!
            double dx = target.getX() - cat.getX();
            double dz = target.getZ() - cat.getZ();
            grabYaw = (float) (MathHelper.atan2(dz, dx) * 180.0 / Math.PI) - 90.0f;

            target.setAiDisabled(true);
            target.setNoGravity(true);
            target.getNavigation().stop();
            target.setVelocity(Vec3d.ZERO);

            cat.getNavigation().stop();
            cat.setHeldCreeper(target);
            cat.setAction(CreepyCatEntity.ACTION_LIFT);
            ((ServerWorld) cat.level()).playSound(null, cat.getX(), cat.getY(), cat.getZ(),
                SoundEvents.ENTITY_CAT_HISS, SoundCategory.NEUTRAL, 1.0f, 0.7f);

            phase = Phase.LIFT;
            timer = 0;
        } else if (approachTimer > 20 * 12) {
            phase = Phase.DONE; // couldn't reach it, give up
        }
    }

    private void tickLift() {
        timer++;
        holdCreeper(Math.min(1.0f, timer / (float) LIFT_TICKS));

        if (timer >= LIFT_TICKS) {
            phase = Phase.STRIKE;
            timer = 0;
            cat.setAction(CreepyCatEntity.ACTION_STRIKE);
        }
    }

    private void tickStrike() {
        timer++;
        holdCreeper(1.0f);

        if (timer == STRIKE_HIT_TICK) {
            ServerWorld world = (ServerWorld) cat.level();
            world.spawnParticles(ParticleTypes.CRIT,
                target.getX(), target.getY() + 0.9, target.getZ(), 20, 0.3, 0.4, 0.3, 0.3);
            world.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, SoundCategory.NEUTRAL, 1.2f, 0.8f);
            // Direct damage: the creeper is killed without ever exploding.
            target.damage(world, world.getDamageSources().mobAttack(cat), 1000.0f);
        }

        if (timer >= STRIKE_END_TICK) {
            phase = Phase.DONE;
        }
    }

    /** Keeps the creeper clamped in the cat's right hand, rising overhead with progress 0..1. */
    private void holdCreeper(float progress) {
        // Lock the cat's facing so the model animation lines up with the creeper
        cat.getNavigation().stop();
        cat.setYaw(grabYaw);
        cat.setBodyYaw(grabYaw);
        cat.setHeadYaw(grabYaw);

        double rad = Math.toRadians(grabYaw);
        double fwdX = -Math.sin(rad);
        double fwdZ = Math.cos(rad);
        double rightX = -Math.cos(rad);
        double rightZ = -Math.sin(rad);

        double x = cat.getX() + fwdX * 0.85 + rightX * 0.25;
        double z = cat.getZ() + fwdZ * 0.85 + rightZ * 0.25;
        double y = cat.getY() + 0.35 + progress * 1.35;

        target.setPosition(x, y, z);
        target.setVelocity(Vec3d.ZERO);
        target.setYaw(grabYaw + 180.0f);
        target.setPitch(0.0f);
        target.setFuseSpeed(-1); // freeze the fuse - no explosions
    }
}
