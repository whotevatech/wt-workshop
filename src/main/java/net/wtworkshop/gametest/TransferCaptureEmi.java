package net.wtworkshop.gametest;

import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.registry.EmiRecipeFiller;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.wtworkshop.compat.ViewerRecipes;
import net.wtworkshop.compat.WorkshopEmi;

final class TransferCaptureEmi {
   static String transfer(Minecraft mc, ViewerRecipes.Display display) {
      var recipe = EmiApi.getRecipeManager().getRecipe(display.id());
      if (!(recipe instanceof WorkshopEmi.Recipe)) throw new IllegalStateException("EMI recipe missing: " + display.id());
      var screen = (AbstractContainerScreen<?>) mc.screen;
      var handler = EmiRecipeFiller.getFirstValidHandler(recipe, screen);
      if (handler == null) throw new IllegalStateException("EMI has no workshop recipe handler");
      if (!EmiRecipeFiller.performFill(recipe, screen, EmiCraftContext.Type.FILL_BUTTON, EmiCraftContext.Destination.NONE, 1))
         throw new IllegalStateException("EMI transfer refused");
      return "EMI " + handler.getClass().getSimpleName();
   }
}
