package net.wtworkshop.client;

import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.wtworkshop.tool.WorkshopArrow;

/** Flying modular arrows use the standard arrow look. */
public class WorkshopArrowRenderer extends ArrowRenderer<WorkshopArrow> {
   private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/projectiles/arrow.png");

   public WorkshopArrowRenderer(EntityRendererProvider.Context context) {
      super(context);
   }

   @Override
   public ResourceLocation getTextureLocation(WorkshopArrow arrow) {
      return TEXTURE;
   }
}
