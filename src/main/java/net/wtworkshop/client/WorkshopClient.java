package net.wtworkshop.client;

import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item;
import net.wtworkshop.Registration;
import net.wtworkshop.material.Materials;
import net.wtworkshop.material.PartRole;
import net.wtworkshop.material.ToolMaterial;
import net.wtworkshop.part.LegacyPartItem;
import net.wtworkshop.part.PartItem;
import net.wtworkshop.tool.ToolData;
import net.wtworkshop.tool.WorkshopTool;

@EventBusSubscriber(
   modid = "wt_workshop",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public final class WorkshopClient {
   private WorkshopClient() {
   }

   @SubscribeEvent public static void extraModels(net.neoforged.neoforge.client.event.ModelEvent.RegisterAdditional event){
      for(var type:net.wtworkshop.tool.ToolType.values())if(!type.isRanged())for(int i=0;i<net.wtworkshop.tool.ModifierAppearance.STYLES.size();i++)event.register(ModifierLayerModels.layer(type,i));
      for(var type:net.wtworkshop.tool.ToolType.values())if(!type.isRanged())for(var m:net.wtworkshop.api.AddonModifiers.values()){var id=m.overlayModel().apply(type);if(id!=null)event.register(net.minecraft.client.resources.model.ModelResourceLocation.standalone(id));}
   }
   @SubscribeEvent public static void layerModels(net.neoforged.neoforge.client.event.ModelEvent.ModifyBakingResult event){
      for(var type:net.wtworkshop.tool.ToolType.values()){
         // Bows and crossbows keep their own pull/charge model overrides; modifier accents are melee/tool only for now.
         if(type.isRanged())continue;
         var id=net.minecraft.client.resources.model.ModelResourceLocation.inventory(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("wt_workshop",type.id()));
         var base=event.getModels().get(id);var layers=new net.minecraft.client.resources.model.BakedModel[net.wtworkshop.tool.ModifierAppearance.STYLES.size()];
         for(int i=0;i<layers.length;i++){layers[i]=event.getModels().get(ModifierLayerModels.layer(type,i));if(layers[i]==null)throw new IllegalStateException("Missing modifier layer for "+type+"/"+i);}
         var addons=new java.util.TreeMap<String,net.minecraft.client.resources.model.BakedModel>();
         for(var m:net.wtworkshop.api.AddonModifiers.values()){var model=m.overlayModel().apply(type);if(model!=null){var baked=event.getModels().get(net.minecraft.client.resources.model.ModelResourceLocation.standalone(model));if(baked!=null)addons.put(m.id(),baked);}}
         if(base!=null)event.getModels().put(id,new ModifierLayerModels(base,layers,addons));
      }
   }

   @SubscribeEvent
   public static void screens(RegisterMenuScreensEvent event) {
      event.register(Registration.STATION_MENU.get(), StationScreen::new);
      event.register(Registration.PART_BUILDER_MENU.get(), BuilderScreen::new);
      event.register(Registration.SMELTERY_MENU.get(), SmelteryScreen::new);
   }

   @SubscribeEvent
   public static void colors(Item event) {
      Registration.PARTS.values().forEach(part -> event.register((stack, layer) -> {
            ToolMaterial m = PartItem.material(stack);
            return layer == 0 && m != null ? m.color() : -1;
         }, part.get()));
      Registration.LEGACY_PARTS.values().forEach(part -> event.register((stack, layer) -> {
            ToolMaterial m = Materials.get(((LegacyPartItem)part.get()).materialId());
            return m == null ? -1 : m.color();
         }, part.get()));
      event.register((stack, layer) -> Materials.ROSE_GOLD.color(), Registration.ROSE_GOLD_INGOT.get());
      event.register((stack, layer) -> Materials.AMETHYST_BRONZE.color(), Registration.AMETHYST_BRONZE_INGOT.get());
      Registration.TOOLS.values().forEach(tool -> event.register(WorkshopClient::toolColor, tool.get()));
      event.register(WorkshopClient::arrowColor, Registration.ARROW.get());
   }

   private static int arrowColor(ItemStack stack, int layer) {
      var data = net.wtworkshop.tool.WorkshopArrowItem.data(stack);
      if (data == null || layer > 2) {
         return -1;
      }

      ToolMaterial m = switch (layer) {
         case 0 -> data.shaftMaterial();
         case 1 -> data.headMaterial();
         default -> data.fletchingMaterial();
      };
      return m == null ? -1 : m.color();
   }

   @SubscribeEvent
   public static void renderers(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
      event.registerEntityRenderer(Registration.ARROW_ENTITY.get(), WorkshopArrowRenderer::new);
   }

   @SubscribeEvent
   public static void itemProperties(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) {
      event.enqueueWork(() -> {
         var pull = net.minecraft.resources.ResourceLocation.withDefaultNamespace("pull");
         var pulling = net.minecraft.resources.ResourceLocation.withDefaultNamespace("pulling");
         var bow = Registration.TOOLS.get(net.wtworkshop.tool.ToolType.BOW).get();
         net.minecraft.client.renderer.item.ItemProperties.register(bow, pull, (stack, level, entity, seed) ->
            entity == null || entity.getUseItem() != stack ? 0.0F
               : net.wtworkshop.tool.WorkshopBow.pull(stack, stack.getUseDuration(entity) - entity.getUseItemRemainingTicks()));
         net.minecraft.client.renderer.item.ItemProperties.register(bow, pulling, (stack, level, entity, seed) ->
            entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F);
         var crossbow = Registration.TOOLS.get(net.wtworkshop.tool.ToolType.CROSSBOW).get();
         net.minecraft.client.renderer.item.ItemProperties.register(crossbow, pull, (stack, level, entity, seed) ->
            entity == null || net.minecraft.world.item.CrossbowItem.isCharged(stack) ? 0.0F
               : (float)(stack.getUseDuration(entity) - entity.getUseItemRemainingTicks()) / net.minecraft.world.item.CrossbowItem.getChargeDuration(stack, entity));
         net.minecraft.client.renderer.item.ItemProperties.register(crossbow, pulling, (stack, level, entity, seed) ->
            entity != null && entity.isUsingItem() && entity.getUseItem() == stack && !net.minecraft.world.item.CrossbowItem.isCharged(stack) ? 1.0F : 0.0F);
         net.minecraft.client.renderer.item.ItemProperties.register(crossbow, net.minecraft.resources.ResourceLocation.withDefaultNamespace("charged"), (stack, level, entity, seed) ->
            net.minecraft.world.item.CrossbowItem.isCharged(stack) ? 1.0F : 0.0F);
         net.minecraft.client.renderer.item.ItemProperties.register(crossbow, net.minecraft.resources.ResourceLocation.withDefaultNamespace("firework"), (stack, level, entity, seed) -> {
            var charged = stack.get(net.minecraft.core.component.DataComponents.CHARGED_PROJECTILES);
            return charged != null && charged.contains(net.minecraft.world.item.Items.FIREWORK_ROCKET) ? 1.0F : 0.0F;
         });
      });
   }

   private static int toolColor(ItemStack stack, int layer) {
      ToolData data = WorkshopTool.data(stack);
      if (data != null && layer <= 2) {
         PartRole role = switch (layer) {
            case 0 -> PartRole.HANDLE;
            case 1 -> PartRole.HEAD;
            default -> PartRole.BINDING;
         };
         ToolMaterial m = data.material(role);
         return m == null ? -1 : m.color();
      } else {
         return -1;
      }
   }
}
