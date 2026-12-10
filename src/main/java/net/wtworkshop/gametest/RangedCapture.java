package net.wtworkshop.gametest;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.wtworkshop.Registration;
import net.wtworkshop.builder.PartBuilderMenu;
import net.wtworkshop.material.Materials;
import net.wtworkshop.part.PartItem;
import net.wtworkshop.part.PartType;
import net.wtworkshop.tool.ArrowData;
import net.wtworkshop.tool.ToolData;
import net.wtworkshop.tool.ToolType;
import net.wtworkshop.tool.WorkshopArrowItem;
import net.wtworkshop.tool.WorkshopTool;

/** Client screenshots for 0.9 ranged weapons (previewMode=ranged): item sheet, Part Builder, drawn bow, loaded crossbow. */
@EventBusSubscriber(modid = "wt_workshop", value = Dist.CLIENT)
public final class RangedCapture {
   private static int ticks;
   private static int phase;

   private static void shot(Minecraft mc, String name) {
      String target = System.getProperty("wt_workshop.capture", "");
      try (var image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
         image.writeToFile(Path.of(target.replace(".png", "-" + name + ".png")));
      } catch (Exception e) {
         throw new RuntimeException(e);
      }
   }

   private static void server(Minecraft mc, java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action) {
      var uuid = mc.player.getUUID();
      mc.getSingleplayerServer().execute(() -> action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(uuid)));
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent.Post event) {
      if (!System.getProperty("wt_workshop.previewMode", "").equals("ranged")) return;
      var mc = Minecraft.getInstance();
      if (CaptureWorld.ensure(mc) || mc.player == null || mc.level == null) return;
      ticks++;
      switch (phase) {
         case 0 -> {
            if (ticks < 60) return;
            mc.options.hideGui = false;
            // Park the pointer in a corner so no hover tooltip covers the screens.
            org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().getWindow(), 1, 1);
            mc.setScreen(new Sheet());
            next();
         }
         case 1 -> {
            if (ticks < 30) return;
            shot(mc, "items");
            var menu = new net.wtworkshop.station.StationMenu(0, mc.player.getInventory());
            menu.getSlot(4).set(WorkshopTool.create(ToolType.BOW, ToolData.of("iron", "wood", "string")));
            menu.getSlot(5).set(new ItemStack(Items.REDSTONE, 64));
            menu.getSlot(0).set(net.wtworkshop.station.StationLogic.compute(menu.inputList(), mc.level).result());
            mc.setScreen(station(menu));
            phase = 10;
            ticks = 0;
         }
         case 10 -> {
            if (ticks < 30) return;
            shot(mc, "station-bow");
            var menu = new net.wtworkshop.station.StationMenu(0, mc.player.getInventory());
            menu.getSlot(1).set(PartItem.create(PartType.ARROW_HEAD, Materials.DIAMOND));
            menu.getSlot(2).set(PartItem.create(PartType.ARROW_SHAFT, Materials.WOOD));
            menu.getSlot(3).set(PartItem.create(PartType.FLETCHING, Materials.FEATHER));
            menu.getSlot(0).set(net.wtworkshop.station.StationLogic.compute(menu.inputList(), mc.level).result());
            mc.setScreen(station(menu));
            next();
         }
         case 11 -> {
            if (ticks < 30) return;
            shot(mc, "station-arrows");
            mc.setScreen(new Tip());
            next();
         }
         case 12 -> {
            if (ticks < 30) return;
            shot(mc, "tooltip");
            mc.setScreen(null);
            phase = 1;
            server(mc, p -> {
               p.openMenu(new SimpleMenuProvider((id, inv, pl) -> new PartBuilderMenu(id, inv), Component.literal("Part Builder")));
               p.containerMenu.getSlot(PartBuilderMenu.PATTERN).set(new ItemStack(Registration.BLANK_PATTERN.get(), 8));
            });
            next();
         }
         case 2 -> {
            if (ticks < 30) return;
            shot(mc, "builder");
            mc.player.closeContainer();
            server(mc, p -> {
               p.closeContainer();
               p.getInventory().clearContent();
               p.setItemInHand(InteractionHand.MAIN_HAND, WorkshopTool.create(ToolType.BOW, ToolData.of("iron", "wood", "string")));
               p.getInventory().add(new ItemStack(Items.ARROW, 16));
            });
            next();
         }
         case 3 -> {
            if (ticks < 20) return;
            // Hold the use key, as a player would, or the client lets go of the bow straight away.
            mc.options.keyUse.setDown(true);
            mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
            next();
         }
         case 4 -> {
            if (ticks < 40) return;
            shot(mc, "bow-drawn");
            mc.options.keyUse.setDown(false);
            mc.gameMode.releaseUsingItem(mc.player);
            server(mc, p -> {
               var cb = WorkshopTool.create(ToolType.CROSSBOW, ToolData.of("diamond", "wood", "leather"));
               cb.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(List.of(WorkshopArrowItem.create(new ArrowData("iron", "wood", "feather"), 1))));
               p.setItemInHand(InteractionHand.MAIN_HAND, cb);
            });
            next();
         }
         case 5 -> {
            if (ticks < 30) return;
            shot(mc, "crossbow-loaded");
            mc.options.keyUse.setDown(true);
            mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
            mc.options.keyUse.setDown(false);
            next();
         }
         case 6 -> {
            if (ticks < 12) return;
            var arrows = mc.level.getEntitiesOfClass(net.wtworkshop.tool.WorkshopArrow.class, mc.player.getBoundingBox().inflate(64));
            org.slf4j.LoggerFactory.getLogger("WT Workshop").info("RANGED CHECK crossbow fired workshop arrows: {}", arrows.size());
            shot(mc, "crossbow-fired");
            mc.stop();
         }
         default -> {
         }
      }
   }

   /** A Tool Station that ignores the pointer, so no hover tooltip covers the preview. */
   private static Screen station(net.wtworkshop.station.StationMenu menu) {
      return new net.wtworkshop.client.StationScreen(menu, Minecraft.getInstance().player.getInventory(), Component.literal("Tool Station")) {
         @Override
         public void render(GuiGraphics g, int mx, int my, float delta) {
            super.render(g, -100, -100, delta);
         }
      };
   }

   private static void next() {
      phase++;
      ticks = 0;
   }

   private static final class Tip extends Screen {
      Tip() {
         super(Component.literal("Tooltip"));
      }

      @Override
      public void render(GuiGraphics g, int mx, int my, float delta) {
         g.fill(0, 0, this.width, this.height, 0xff20282e);
         var bow = WorkshopTool.create(ToolType.BOW, ToolData.of("iron", "wood", "string"));
         var cb = WorkshopTool.create(ToolType.CROSSBOW, ToolData.of("diamond", "wood", "leather"));
         var arrow = WorkshopArrowItem.create(new ArrowData("diamond", "wood", "feather"), 4);
         int[][] at = {{14, 14}, {this.width / 2 + 6, 14}, {14, 210}};
         int i = 0;
         for (var s : List.of(bow, cb, arrow)) {
            int x = at[i][0], top = at[i][1];
            i++;
            g.pose().pushPose();
            g.pose().translate(x, top, 0);
            g.pose().scale(3, 3, 1);
            g.renderItem(s, 0, 0);
            g.pose().popPose();
            g.renderTooltip(this.font, getTooltipFromItem(Minecraft.getInstance(), s), java.util.Optional.empty(), x - 12, top + 64);
         }
      }
   }

   private static final class Sheet extends Screen {
      Sheet() {
         super(Component.literal("Ranged"));
      }

      private static List<ItemStack> row(String... limbs) {
         var out = new ArrayList<ItemStack>();
         for (String l : limbs) out.add(WorkshopTool.create(ToolType.BOW, ToolData.of(l, "wood", "string")));
         for (String l : limbs) out.add(WorkshopTool.create(ToolType.CROSSBOW, ToolData.of(l, "wood", "leather")));
         return out;
      }

      @Override
      public void render(GuiGraphics g, int mx, int my, float delta) {
         g.fill(0, 0, this.width, this.height, 0xff20282e);
         g.drawCenteredString(this.font, "WT WORKSHOP 0.9 / BOWS, CROSSBOWS AND ARROWS", this.width / 2, 12, 0xffead5aa);
         List<List<ItemStack>> rows = new ArrayList<>();
         rows.add(row("wood", "iron", "diamond", "netherite"));
         var arrows = new ArrayList<ItemStack>();
         for (String[] a : new String[][]{{"flint", "wood", "feather"}, {"iron", "bamboo", "feather"}, {"diamond", "bone", "leather"}, {"netherite", "blaze", "string"}}) {
            arrows.add(WorkshopArrowItem.create(new ArrowData(a[0], a[1], a[2]), 4));
         }
         rows.add(arrows);
         var parts = new ArrayList<ItemStack>();
         parts.add(PartItem.create(PartType.BOW_LIMB, Materials.IRON));
         parts.add(PartItem.create(PartType.BOWSTRING, Materials.STRING));
         parts.add(PartItem.create(PartType.ARROW_HEAD, Materials.DIAMOND));
         parts.add(PartItem.create(PartType.ARROW_SHAFT, Materials.WOOD));
         parts.add(PartItem.create(PartType.FLETCHING, Materials.FEATHER));
         for (PartType t : new PartType[]{PartType.BOW_LIMB, PartType.ARROW_HEAD}) {
            parts.add(new ItemStack(Registration.PATTERNS.get(t).get()));
            parts.add(new ItemStack(Registration.CASTS.get(t).get()));
         }
         rows.add(parts);
         int y = 36;
         for (var r : rows) {
            int x = (this.width - r.size() * 70) / 2;
            for (var s : r) {
               g.pose().pushPose();
               g.pose().translate(x, y, 0);
               g.pose().scale(4, 4, 1);
               g.renderItem(s, 0, 0);
               g.pose().popPose();
               g.renderItemDecorations(this.font, s, x + 48, y + 48);
               x += 70;
            }
            y += 80;
         }
      }
   }
}
