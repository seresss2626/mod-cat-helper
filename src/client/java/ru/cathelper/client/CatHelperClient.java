package ru.cathelper.client;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.entity.EntityRenderers;
import ru.cathelper.CatHelper;

public final class CatHelperClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRenderers.register(CatHelper.CAT_COMPANION, CatCompanionRenderer::new);
    }
}
