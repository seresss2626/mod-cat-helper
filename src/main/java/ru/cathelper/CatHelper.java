package ru.cathelper;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import ru.cathelper.entity.CatCompanionEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CatHelper implements ModInitializer {
    public static final String MOD_ID = "cathelper";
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
        LOGGER.info("CatHelper companion entity registered.");
    }
}
