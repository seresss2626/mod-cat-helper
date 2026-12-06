package ru.cathelper;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.network.chat.Component;
import ru.cathelper.entity.CatCompanionEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CatHelper implements ModInitializer {
    public static final String MOD_ID = "cathelper";
    private static final String INTRO_TAG = "cathelper_intro_seen";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final Identifier CAT_COMPANION_ID = Identifier.fromNamespaceAndPath(MOD_ID, "cat_companion");
    public static final EntityType<CatCompanionEntity> CAT_COMPANION = Registry.register(BuiltInRegistries.ENTITY_TYPE,
            CAT_COMPANION_ID,
            EntityType.Builder.of(CatCompanionEntity::new, MobCategory.CREATURE)
                    .sized(0.65F, 1.8F)
                    .clientTrackingRange(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, CAT_COMPANION_ID))
    );

    @Override
    public void onInitialize() {
        FabricDefaultAttributeRegistry.register(CAT_COMPANION, CatCompanionEntity.createAttributes());

        // The introduction is attached to the player's saved entity tags, so it
        // happens once per player and survives disconnects and world restarts.
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            var player = handler.player;
            if (player.getTags().contains(INTRO_TAG)) return;

            ServerLevel level = player.serverLevel();
            BlockPos base = player.blockPosition();
            BlockPos boxPos = base.relative(player.getDirection().getClockWise());
            if (!level.getBlockState(boxPos).canBeReplaced()) {
                boxPos = base.relative(player.getDirection().getCounterClockWise());
            }
            if (!level.getBlockState(boxPos).canBeReplaced()) {
                boxPos = base.above();
            }

            boolean boxPlaced = level.getBlockState(boxPos).canBeReplaced()
                    && level.setBlock(boxPos, Blocks.CHEST.defaultBlockState(), 3);
            BlockPos catPos = boxPlaced
                    ? boxPos.relative(player.getDirection().getClockWise())
                    : base.relative(player.getDirection().getOpposite());

            CatCompanionEntity companion = CAT_COMPANION.spawn(level, catPos, EntitySpawnReason.TRIGGERED);
            if (companion == null) {
                if (boxPlaced) level.setBlock(boxPos, Blocks.AIR.defaultBlockState(), 3);
                LOGGER.warn("Could not spawn the first CatHelper companion for {}", player.getGameProfile().getName());
                return;
            }

            player.addTag(INTRO_TAG);
            player.sendSystemMessage(Component.literal("Рядом появилась коробка. Кажется, внутри кто-то шуршит..."));
            player.sendSystemMessage(Component.literal("Мяу! Привет! Я " + companion.getCompanionName()
                    + ". Нажми на меня, чтобы переключить следование, или Shift + ПКМ, чтобы подружиться."));
            LOGGER.info("Spawned first CatHelper introduction for {}", player.getGameProfile().getName());
        });

        LOGGER.info("CatHelper companion entity registered.");
    }
}
