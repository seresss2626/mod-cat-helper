package ru.cathelper.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.ai.navigation.PathNavigation;

import java.util.EnumSet;

/** First playable server-side companion entity. */
public final class CatCompanionEntity extends PathfinderMob {
    public CatCompanionEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.30D)
                .add(Attributes.FOLLOW_RANGE, 24.0D)
                .add(Attributes.STEP_HEIGHT, 1.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(3, new FollowNearbyPlayerGoal(this));
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    private static final class FollowNearbyPlayerGoal extends Goal {
        private final CatCompanionEntity companion;
        private final PathNavigation navigation;
        private Player target;
        private int repathDelay;

        private FollowNearbyPlayerGoal(CatCompanionEntity companion) {
            this.companion = companion;
            this.navigation = companion.getNavigation();
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (this.companion.isOrderedToSit() || this.companion.isPassenger()) {
                return false;
            }
            this.target = this.companion.level().getNearestPlayer(this.companion, 12.0D);
            return this.target != null && this.companion.distanceToSqr(this.target) > 6.25D;
        }

        @Override
        public boolean canContinueToUse() {
            return this.target != null
                    && this.target.isAlive()
                    && !this.companion.isOrderedToSit()
                    && this.companion.distanceToSqr(this.target) > 4.0D
                    && this.companion.distanceToSqr(this.target) < 400.0D;
        }

        @Override
        public void start() {
            this.repathDelay = 0;
        }

        @Override
        public void stop() {
            this.target = null;
            this.navigation.stop();
        }

        @Override
        public void tick() {
            if (this.target == null) return;
            this.companion.getLookControl().setLookAt(this.target, 30.0F, 30.0F);
            if (--this.repathDelay <= 0) {
                this.repathDelay = 10;
                this.navigation.moveTo(this.target, 1.12D);
            }
        }
    }
}
