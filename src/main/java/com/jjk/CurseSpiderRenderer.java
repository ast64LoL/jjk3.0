package com.jjk;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.SpiderEntityRenderer;
import net.minecraft.util.Identifier;

public class CurseSpiderRenderer extends SpiderEntityRenderer<CurseSpiderEntity> {
    private static final Identifier TEXTURE = new Identifier(Jjk.ID, "textures/entity/curse_spider.png");

    public CurseSpiderRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
    }

    @Override
    public Identifier getTexture(CurseSpiderEntity entity) {
        return TEXTURE;
    }
}
