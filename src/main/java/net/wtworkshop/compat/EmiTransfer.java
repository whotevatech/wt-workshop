package net.wtworkshop.compat;

import java.util.ArrayList;
import java.util.List;
import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.api.recipe.handler.EmiRecipeHandler;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.wtworkshop.network.FillRecipePayload;
import net.wtworkshop.station.RecipeFill;

/** EMI fill button for workshop recipes on the Tool Station and Part Builder. */
public final class EmiTransfer<T extends AbstractContainerMenu> implements EmiRecipeHandler<T> {
   private final ViewerRecipes.Target target;

   public EmiTransfer(ViewerRecipes.Target target) {
      this.target = target;
   }

   private static ViewerRecipes.Display display(EmiRecipe recipe) {
      return recipe instanceof WorkshopEmi.Recipe r ? r.display() : null;
   }

   @Override
   public EmiPlayerInventory getInventory(AbstractContainerScreen<T> screen) {
      List<EmiStack> stacks = new ArrayList<>();
      var player = Minecraft.getInstance().player;
      if (player != null) {
         for (ItemStack s : player.getInventory().items) {
            if (!s.isEmpty()) {
               stacks.add(EmiStack.of(s));
            }
         }
      }

      // What's already in the inputs gets handed back before filling, so it counts as available.
      var menu = screen.getMenu();
      for (int i = 0; i < RecipeFill.inputCount(menu); i++) {
         ItemStack s = menu.getSlot(1 + i).getItem();
         if (!s.isEmpty()) {
            stacks.add(EmiStack.of(s));
         }
      }

      return new EmiPlayerInventory(stacks);
   }

   @Override
   public boolean supportsRecipe(EmiRecipe recipe) {
      var d = display(recipe);
      return d != null && ViewerRecipes.target(d.kind()) == this.target && !ViewerRecipes.plan(d).isEmpty();
   }

   @Override
   public boolean canCraft(EmiRecipe recipe, EmiCraftContext<T> context) {
      var d = display(recipe);
      var player = Minecraft.getInstance().player;
      return d != null && player != null && RecipeFill.missing(player, context.getScreenHandler(), ViewerRecipes.entries(ViewerRecipes.plan(d))).isEmpty();
   }

   @Override
   public boolean craft(EmiRecipe recipe, EmiCraftContext<T> context) {
      var d = display(recipe);
      if (d == null || !this.canCraft(recipe, context)) {
         return false;
      }

      PacketDistributor.sendToServer(new FillRecipePayload(context.getScreenHandler().containerId, context.getAmount() > 1, ViewerRecipes.entries(ViewerRecipes.plan(d))));
      Minecraft.getInstance().setScreen(context.getScreen());
      return true;
   }
}
