package dev.aldo.mysterycat.client;

import dev.aldo.mysterycat.MysteryCatMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class MysteryCatClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(CreepyCatModel.LAYER, CreepyCatModel::getTexturedModelData);
        EntityRendererRegistry.register(MysteryCatMod.CREEPY_CAT, CreepyCatRenderer::new);
    }
}
