package net.wtworkshop.gametest;

import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleMenuProvider;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.wtworkshop.compat.ViewerRecipes;
import net.wtworkshop.material.Materials;
import net.wtworkshop.part.PartItem;
import net.wtworkshop.part.PartType;
import net.wtworkshop.station.StationMenu;

/** Client check (previewMode=transfer): the real JEI/EMI transfer handler fills a server-side Tool Station. */
@EventBusSubscriber(modid = "wt_workshop", value = Dist.CLIENT)
public final class TransferCapture {
   private static int ticks;
   private static int phase;
   private static volatile String result = "";
   private static boolean worldRequested;

   @SubscribeEvent
   public static void tick(ClientTickEvent.Post event) {
      if (!System.getProperty("wt_workshop.previewMode", "").equals("transfer")) return;
      String target = System.getProperty("wt_workshop.capture", "");
      var mc = Minecraft.getInstance();
      if (!target.isEmpty() && mc.level == null && !worldRequested && (mc.screen instanceof net.minecraft.client.gui.screens.TitleScreen || mc.screen instanceof net.minecraft.client.gui.screens.DisconnectedScreen) && mc.getOverlay() == null) {
         // Fresh dev runs have no save: make a peaceful superflat world to test in.
         worldRequested = true;
         var settings = new net.minecraft.world.level.LevelSettings("WorkshopTransfer", net.minecraft.world.level.GameType.SURVIVAL, false,
            net.minecraft.world.Difficulty.PEACEFUL, true, new net.minecraft.world.level.GameRules(), net.minecraft.world.level.WorldDataConfiguration.DEFAULT);
         mc.createWorldOpenFlows().createFreshLevel("WorkshopTransfer", settings, net.minecraft.world.level.levelgen.WorldOptions.defaultWithRandomSeed(),
            access -> access.registryOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET)
               .getHolderOrThrow(net.minecraft.world.level.levelgen.presets.WorldPresets.FLAT).value().createWorldDimensions(), mc.screen);
         return;
      }
      if (target.isEmpty() || mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) return;
      ticks++;
      boolean emi = ModList.get().isLoaded("emi");
      if (phase == 0) {
         if (ticks < 60 || (emi ? !ViewerCaptureEmi.ready() : !ViewerCaptureJei.ready())) return;
         var uuid = mc.player.getUUID();
         mc.getSingleplayerServer().execute(() -> {
            var p = mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);
            p.getInventory().clearContent();
            p.getInventory().add(PartItem.create(PartType.PICKAXE_HEAD, Materials.COPPER));
            p.getInventory().add(PartItem.create(PartType.HANDLE, Materials.BONE));
            p.getInventory().add(PartItem.create(PartType.BINDING, Materials.LEATHER));
            p.openMenu(new SimpleMenuProvider((id, inv, pl) -> new StationMenu(id, inv), Component.literal("Tool Station")));
         });
         phase = 1;
         ticks = 0;
      } else if (phase == 1) {
         if (ticks < 20 || !(mc.player.containerMenu instanceof StationMenu menu)) return;
         var display = ViewerRecipes.build(mc.level).stream()
            .filter(d -> d.kind() == ViewerRecipes.Kind.ASSEMBLY && d.id().getPath().contains("assembly/pickaxe")).findFirst().orElseThrow();
         String via = emi ? TransferCaptureEmi.transfer(mc, display) : TransferCaptureJei.transfer(menu, display, mc.player);
         org.slf4j.LoggerFactory.getLogger("WT Workshop").info("Transfer via {} requested", via);
         phase = 2;
         ticks = 0;
      } else if (phase == 2) {
         if (ticks < 20) return;
         var uuid = mc.player.getUUID();
         mc.getSingleplayerServer().execute(() -> {
            var p = mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);
            boolean ok = p.containerMenu instanceof StationMenu m && m.preview().getItem() instanceof net.wtworkshop.tool.WorkshopTool
               && "copper".equals(net.wtworkshop.tool.WorkshopTool.data(m.preview()).materialId(net.wtworkshop.material.PartRole.HEAD));
            result = ok ? "TRANSFER OK" : "TRANSFER FAIL";
         });
         phase = 3;
         ticks = 0;
      } else if (phase == 3 && ticks > 10 && !result.isEmpty()) {
         org.slf4j.LoggerFactory.getLogger("WT Workshop").info(result);
         try (var image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            image.writeToFile(Path.of(target));
            Files.writeString(Path.of(target + ".txt"), result);
         } catch (Exception e) {
            throw new RuntimeException(e);
         }
         mc.stop();
      }
   }
}
