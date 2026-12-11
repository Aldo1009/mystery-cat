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
 * 2. LIFT     - clamp the right hand around it and raise it to head height (AI, gravity and
 *               fuse frozen so it can never explode); it squirms
 * 3. STRIKE   - three punches with the left hand, the creeper jerks back on each one
 * 4. SLAM     - raise it, then smash it into the ground; it dies
 * 5. VICTORY  - the cat throws its arms up and hisses
 */
public class GrabCreeperGoal extends Goal {
    private enum Phase { APPROACH, LIFT, STRIKE, SLAM, VICTORY, DONE }

    private static final double SEARCH_RANGE = 16.0;
    private static final double GRAB_DISTANCE_SQ = 3.8;
    private static final int LIFT_TICKS = 24;
    private static final int STRIKE_TICKS = 34;      // punches land at 6, 16, 26
    private static final int SLAM_HIT_TICK = 8;
    private static final int SLAM_END_TICK = 12;
    private static final int VICTORY_TICKS = 44;

    /** Max height of the held creeper above the cat's feet (cat is ~1.95 tall). */
    private static final double HOLD_HEIGHT = 0.85;

    private final CreepyCatEntity cat;
    private final double speed;

    private CreeperEntity target;
    private Phase phase = Phase.DONE;
    private int timer;
    private int approachTimer;
    private float grabYaw;
    private int nextAllowedAge;
    private double jerk;

    public GrabCreeperGoal(CreepyCatEntity cat, double speed) {
        this.cat = cat;
        this.speed = speed;
        this.setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    @Override
    public boolean canStart() {
        if (cat.age < nextAllowedAge || cat.isRoaring()) return false;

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
        if (phase == Phase.DONE || !cat.isAlive()) return false;
        if (phase == Phase.VICTORY) return true;
        return target != null && target.isAlive();
    }

    @Override
    public void start() {
        phase = Phase.APPROACH;
        timer = 0;
        approachTimer = 0;
        jerk = 0;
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
            case SLAM -> tickSlam();
            case VICTORY -> tickVictory();
            default -> { }
        }
    }

    // ---- phases ------------------------------------------------------------

    private void tickApproach() {
        approachTimer++;
        cat.getLookControl().lookAt(target, 30.0f, 30.0f);
        double distSq = cat.squaredDistanceTo(target);
        cat.getNavigation().startMovingTo(target, distSq > 16.0 ? speed * 1.3 : speed);

        // Sprint with claws out, then arm out as we get close
        cat.setAction(distSq < 16.0 ? CreepyCatEntity.ACTION_REACH : CreepyCatEntity.ACTION_CHARGE);

        if (distSq <= GRAB_DISTANCE_SQ) {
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

            ServerWorld world = (ServerWorld) cat.level();
            world.playSound(null, cat.getX(), cat.getY(), cat.getZ(),
                SoundEvents.ENTITY_CAT_HISS, SoundCategory.NEUTRAL, 1.0f, 0.6f);
            world.spawnParticles(ParticleTypes.CRIT,
                target.getX(), target.getY() + 0.9, target.getZ(), 12, 0.3, 0.4, 0.3, 0.2);

            phase = Phase.LIFT;
            timer = 0;
        } else if (approachTimer > 20 * 12) {
            phase = Phase.DONE; // couldn't reach it, give up
        }
    }

    private void tickLift() {
        timer++;
        float p = Math.min(1.0f, timer / (float) LIFT_TICKS);
        // ease-out so it "snaps" up and then settles
        float eased = 1.0f - (1.0f - p) * (1.0f - p);
        holdCreeper(eased * HOLD_HEIGHT, 0.0, (float) Math.sin(timer * 1.6) * 20.0f * p);

        if (timer % 6 == 0) {
            ((ServerWorld) cat.level()).spawnParticles(ParticleTypes.SMOKE,
                target.getX(), target.getY() + 0.9, target.getZ(), 3, 0.2, 0.3, 0.2, 0.01);
        }

        if (timer >= LIFT_TICKS) {
            phase = Phase.STRIKE;
            timer = 0;
            cat.setAction(CreepyCatEntity.ACTION_STRIKE);
        }
    }

    private void tickStrike() {
        timer++;
        jerk *= 0.65;

        if (timer == 6 || timer == 16 || timer == 26) {
            int n = timer == 6 ? 0 : (timer == 16 ? 1 : 2);
            ServerWorld world = (ServerWorld) cat.level();
            double hx = target.getX();
            double hy = target.getY() + 0.9;
            double hz = target.getZ();

            world.spawnParticles(ParticleTypes.CRIT, hx, hy, hz, 18 + n * 8, 0.3, 0.4, 0.3, 0.35);
            world.spawnParticles(ParticleTypes.ENCHANTED_HIT, hx, hy, hz, 10 + n * 6, 0.3, 0.4, 0.3, 0.4);
            world.playSound(null, hx, hy, hz,
                SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, SoundCategory.NEUTRAL, 1.2f, 0.8f + n * 0.15f);
            if (n == 2) {
                world.playSound(null, hx, hy, hz,
                    SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, SoundCategory.NEUTRAL, 1.2f, 0.7f);
            }

            jerk = 0.4 + n * 0.1;
            // real damage = red hurt flash; the creeper survives until the slam
            target.damage(world, world.getDamageSources().mobAttack(cat), 3.0f);
        }

        holdCreeper(HOLD_HEIGHT, jerk, (float) Math.sin(timer * 2.2) * 12.0f);

        if (timer >= STRIKE_TICKS) {
            phase = Phase.SLAM;
            timer = 0;
            jerk = 0;
            cat.setAction(CreepyCatEntity.ACTION_SLAM);
        }
    }

    private void tickSlam() {
        timer++;
        ServerWorld world = (ServerWorld) cat.level();

        if (timer < SLAM_HIT_TICK) {
            // wind-up: lift a little higher
            float p = timer / (float) SLAM_HIT_TICK;
            holdCreeper(HOLD_HEIGHT + 0.35 * p, 0.0, 0.0f);
        } else if (timer == SLAM_HIT_TICK) {
            // SLAM: smash it into the ground in front of the cat
            holdCreeper(0.0, 0.1, 0.0f);
            double x = target.getX();
            double y = target.getY();
            double z = target.getZ();

            world.spawnParticles(ParticleTypes.EXPLOSION, x, y + 0.3, z, 1, 0.0, 0.0, 0.0, 0.0);
            world.spawnParticles(ParticleTypes.POOF, x, y + 0.2, z, 30, 0.5, 0.2, 0.5, 0.08);
            world.spawnParticles(ParticleTypes.CRIT, x, y + 0.5, z, 40, 0.5, 0.4, 0.5, 0.5);
            world.spawnParticles(ParticleTypes.LARGE_SMOKE, x, y + 0.2, z, 15, 0.4, 0.1, 0.4, 0.05);
            for (int i = 0; i < 24; i++) {
                double a = i * (Math.PI * 2.0 / 24.0);
                world.spawnParticles(ParticleTypes.POOF,
                    x + Math.cos(a) * 1.4, y + 0.1, z + Math.sin(a) * 1.4, 1, 0.0, 0.05, 0.0, 0.05);
            }
            world.playSound(null, x, y, z,
                SoundEvents.ENTITY_IRON_GOLEM_DAMAGE, SoundCategory.NEUTRAL, 1.4f, 0.6f);
            world.playSound(null, x, y, z,
                SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, SoundCategory.NEUTRAL, 1.4f, 0.6f);

            // Direct damage: the creeper dies without ever exploding.
            target.damage(world, world.getDamageSources().mobAttack(cat), 1000.0f);
        } else {
            holdCreeper(0.0, 0.1, 0.0f);
        }

        if (timer >= SLAM_END_TICK) {
            phase = Phase.VICTORY;
            timer = 0;
            cat.releaseHeldCreeper();
            cat.setAction(CreepyCatEntity.ACTION_VICTORY);
            world.playSound(null, cat.getX(), cat.getY(), cat.getZ(),
                SoundEvents.ENTITY_CAT_HISS, SoundCategory.NEUTRAL, 1.2f, 0.5f);
            world.playSound(null, cat.getX(), cat.getY(), cat.getZ(),
                SoundEvents.ENTITY_RAVAGER_ROAR, SoundCategory.HOSTILE, 1.6f, 0.6f);
        }
    }

    private void tickVictory() {
        timer++;
        ServerWorld world = (ServerWorld) cat.level();
        if (timer % 7 == 0) {
            world.playSound(null, cat.getX(), cat.getY(), cat.getZ(),
                SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, SoundCategory.HOSTILE, 1.2f, 0.5f);
        }
        if (timer % 3 == 0) {
            world.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME,
                cat.getX(), cat.getY() + 1.0, cat.getZ(), 3, 0.4, 0.8, 0.4, 0.02);
        }
        cat.getNavigation().stop();
        if (timer >= VICTORY_TICKS) {
            phase = Phase.DONE;
        }
    }

    /**
     * Keeps the creeper clamped in the cat's right hand.
     * @param height height of the creeper's feet above the cat's feet
     * @param push   extra distance the creeper is knocked away from the cat (punch reaction)
     * @param wobble yaw wiggle in degrees (squirming)
     */
    private void holdCreeper(double height, double push, float wobble) {
        cat.getNavigation().stop();
        cat.setYaw(grabYaw);
        cat.setBodyYaw(grabYaw);
        cat.setHeadYaw(grabYaw);

        double rad = Math.toRadians(grabYaw);
        double fwdX = -Math.sin(rad);
        double fwdZ = Math.cos(rad);
        double rightX = -Math.cos(rad);
        double rightZ = -Math.sin(rad);

        double reach = 1.3 + push;
        double x = cat.getX() + fwdX * reach + rightX * 0.4;
        double z = cat.getZ() + fwdZ * reach + rightZ * 0.4;
        double y = cat.getY() + 0.1 + height;

        target.setPosition(x, y, z);
        target.setVelocity(Vec3d.ZERO);
        target.setYaw(grabYaw + 180.0f + wobble);
        target.setPitch(0.0f);
        target.setFuseSpeed(-1); // freeze the fuse - no explosions
    }
}
