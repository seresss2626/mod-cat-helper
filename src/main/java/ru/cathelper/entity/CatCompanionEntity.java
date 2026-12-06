package ru.cathelper.entity;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import ru.cathelper.ai.CompanionDialogue;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.ai.navigation.PathNavigation;

import java.util.EnumSet;

/**
 * Persistent first playable CatHelper companion.
 * All companion state is stored in the entity's world save; no network service is used.
 */
public final class CatCompanionEntity extends PathfinderMob {
    private static final String DEFAULT_NAME = "Котик";
    private String companionName = DEFAULT_NAME;
    private String personality = "curious";
    private int friendship = 0;
    private int hunger = 100;
    private int experience = 0;
    private int level = 1;
    private String command = "follow";
    private int idleTicks = 0;

    public CatCompanionEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.30D)
                .add(Attributes.FOLLOW_RANGE, 24.0D)
                .add(Attributes.STEP_HEIGHT, 1.0D);
    }

    public String getCompanionName() { return companionName; }
    public String getPersonality() { return personality; }
    public int getFriendship() { return friendship; }
    public int getHunger() { return hunger; }
    public int getCompanionLevel() { return level; }
    public String getCommand() { return command; }
    public String getAmbientDialogue() {
        return CompanionDialogue.respond(CompanionDialogue.Topic.STATUS, this.companionName, this.personality);
    }

    public void setCompanionName(String name) {
        if (name != null && !name.isBlank()) {
            this.companionName = name.substring(0, Math.min(32, name.length()));
            this.setCustomName(net.minecraft.network.chat.Component.literal(this.companionName));
            this.setCustomNameVisible(true);
        }
    }

    public void setPersonality(String personality) {
        if (personality != null && switch (personality) {
            case "friendly", "curious", "cautious", "brave", "independent", "playful" -> true;
            default -> false;
        }) this.personality = personality;
    }

    public void setCommand(String command) {
        if (command == null) return;
        switch (command) {
            case "follow" -> { this.command = command; }
            case "stay" -> { this.command = command; this.getNavigation().stop(); }
            default -> { }
        }
    }

    public void rewardFriendship(int amount) {
        this.friendship = Math.max(0, Math.min(1000, this.friendship + amount));
        this.experience = Math.max(0, this.experience + Math.max(0, amount));
        while (this.experience >= this.level * 100 && this.level < 100) {
            this.experience -= this.level * 100;
            this.level++;
        }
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

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (this.level().isClientSide()) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) {
            this.rewardFriendship(5);
            return InteractionResult.CONSUME;
        }
        this.setCommand("follow".equals(this.command) ? "stay" : "follow");
        return InteractionResult.CONSUME;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide() && ++this.idleTicks >= 1200) {
            this.idleTicks = 0;
            if (this.hunger > 0) this.hunger--;
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("CatHelperName", this.companionName);
        tag.putString("CatHelperPersonality", this.personality);
        tag.putInt("CatHelperFriendship", this.friendship);
        tag.putInt("CatHelperHunger", this.hunger);
        tag.putInt("CatHelperExperience", this.experience);
        tag.putInt("CatHelperLevel", this.level);
        tag.putString("CatHelperCommand", this.command);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("CatHelperName")) this.setCompanionName(tag.getStringOr("CatHelperName", DEFAULT_NAME));
        if (tag.contains("CatHelperPersonality")) this.setPersonality(tag.getStringOr("CatHelperPersonality", "curious"));
        this.friendship = Math.max(0, Math.min(1000, tag.getIntOr("CatHelperFriendship", 0)));
        this.hunger = Math.max(0, Math.min(100, tag.getIntOr("CatHelperHunger", 100)));
        this.experience = Math.max(0, tag.getIntOr("CatHelperExperience", 0));
        this.level = Math.max(1, Math.min(100, tag.getIntOr("CatHelperLevel", 1)));
        if (tag.contains("CatHelperCommand")) this.setCommand(tag.getStringOr("CatHelperCommand", "follow"));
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
            if (this.companion.isPassenger() || !"follow".equals(this.companion.command)) return false;
            this.target = this.companion.level().getNearestPlayer(this.companion, 12.0D);
            return this.target != null && this.companion.distanceToSqr(this.target) > 6.25D;
        }

        @Override
        public boolean canContinueToUse() {
            return "follow".equals(this.companion.command)
                    && this.target != null && this.target.isAlive()
                    && this.companion.distanceToSqr(this.target) > 4.0D
                    && this.companion.distanceToSqr(this.target) < 400.0D;
        }

        @Override
        public void start() { this.repathDelay = 0; }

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
