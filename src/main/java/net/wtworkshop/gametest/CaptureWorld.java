package net.wtworkshop.gametest;

import net.minecraft.client.Minecraft;

/** Dev-client helper: when there's no save to quick-play into, make a peaceful superflat world. */
final class CaptureWorld {
   private static boolean requested;

   private CaptureWorld() {
   }

   /** Returns true while the world is still being created (callers should wait). */
   static boolean ensure(Minecraft mc) {
      if (mc.level != null) return false;
      if (!requested && mc.getOverlay() == null
         && (mc.screen instanceof net.minecraft.client.gui.screens.TitleScreen || mc.screen instanceof net.minecraft.client.gui.screens.DisconnectedScreen)) {
         requested = true;
         var settings = new net.minecraft.world.level.LevelSettings("WorkshopCapture", net.minecraft.world.level.GameType.SURVIVAL, false,
            net.minecraft.world.Difficulty.PEACEFUL, true, new net.minecraft.world.level.GameRules(), net.minecraft.world.level.WorldDataConfiguration.DEFAULT);
         mc.createWorldOpenFlows().createFreshLevel("WorkshopCapture", settings, net.minecraft.world.level.levelgen.WorldOptions.defaultWithRandomSeed(),
            access -> access.registryOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET)
               .getHolderOrThrow(net.minecraft.world.level.levelgen.presets.WorldPresets.FLAT).value().createWorldDimensions(), mc.screen);
      }
      return true;
   }
}
