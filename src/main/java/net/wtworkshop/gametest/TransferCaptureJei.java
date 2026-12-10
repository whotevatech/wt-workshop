package net.wtworkshop.gametest;

import net.minecraft.world.entity.player.Player;
import net.wtworkshop.compat.ViewerRecipes;
import net.wtworkshop.compat.WorkshopJei;
import net.wtworkshop.station.StationMenu;

final class TransferCaptureJei {
   static String transfer(StationMenu menu, ViewerRecipes.Display display, Player player) {
      var runtime = WorkshopJei.runtime;
      var category = runtime.getRecipeManager().getRecipeCategory(WorkshopJei.TYPES.get(ViewerRecipes.Kind.ASSEMBLY));
      var handler = runtime.getRecipeTransferManager().getRecipeTransferHandler(menu, category).orElseThrow(() -> new IllegalStateException("JEI has no workshop transfer handler"));
      var error = handler.transferRecipe(menu, display, null, player, false, true);
      if (error != null) throw new IllegalStateException("JEI transfer refused: " + error.getType());
      return "JEI " + handler.getClass().getSimpleName();
   }
}
