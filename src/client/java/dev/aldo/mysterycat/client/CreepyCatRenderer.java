package dev.aldo.mysterycat.client;

import dev.aldo.mysterycat.CatPalettes;
import dev.aldo.mysterycat.MysteryCatMod;
import dev.aldo.mysterycat.entity.CreepyCatEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.util.Identifier;

public class CreepyCatRenderer extends MobEntityRenderer<CreepyCatEntity, CreepyCatRenderState, CreepyCatModel> {
    private static final Identifier[] TEXTURES = new Identifier[CatPalettes.NAMES.length];

    static {
        for (int i = 0; i < TEXTURES.length; i++) {
            TEXTURES[i] = MysteryCatMod.id("textures/entity/creepy_cat/" + CatPalettes.NAMES[i] + ".png");
        }
    }

    public CreepyCatRenderer(EntityRendererFactory.Context context) {
        super(context, new CreepyCatModel(context.getPart(CreepyCatModel.LAYER)), 0.45f);
    }

    @Override
    public CreepyCatRenderState createRenderState() {
        return new CreepyCatRenderState();
    }

    @Override
    public void updateRenderState(CreepyCatEntity entity, CreepyCatRenderState state, float tickProgress) {
        super.updateRenderState(entity, state, tickProgress);
        state.palette = entity.getPalette();
        state.action = entity.getAction();
        state.actionTicks = entity.getActionTicks() + tickProgress;
    }

    @Override
    public Identifier getTexture(CreepyCatRenderState state) {
        return TEXTURES[Math.max(0, Math.min(TEXTURES.length - 1, state.palette))];
    }
}
