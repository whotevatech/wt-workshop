package net.wtworkshop.compat;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.network.PacketDistributor;
import net.wtworkshop.network.FillRecipePayload;
import net.wtworkshop.station.RecipeFill;

/** JEI "+" button for workshop recipes: checks the inventory, then asks the server to fill the workstation. */
public final class JeiTransfer<C extends AbstractContainerMenu> implements IRecipeTransferHandler<C, ViewerRecipes.Display> {
   private final Class<C> menuClass;
   private final Supplier<MenuType<C>> menuType;
   private final RecipeType<ViewerRecipes.Display> recipeType;
   private final IRecipeTransferHandlerHelper helper;

   public JeiTransfer(Class<C> menuClass, Supplier<MenuType<C>> menuType, RecipeType<ViewerRecipes.Display> recipeType, IRecipeTransferHandlerHelper helper) {
      this.menuClass = menuClass;
      this.menuType = menuType;
      this.recipeType = recipeType;
      this.helper = helper;
   }

   @Override
   public Class<? extends C> getContainerClass() {
      return this.menuClass;
   }

   @Override
   public Optional<MenuType<C>> getMenuType() {
      return Optional.of(this.menuType.get());
   }

   @Override
   public RecipeType<ViewerRecipes.Display> getRecipeType() {
      return this.recipeType;
   }

   @Override
   public IRecipeTransferError transferRecipe(C menu, ViewerRecipes.Display recipe, IRecipeSlotsView slots, Player player, boolean maxTransfer, boolean doTransfer) {
      List<ViewerRecipes.Planned> plan = ViewerRecipes.plan(recipe);
      if (plan.isEmpty()) {
         return this.helper.createUserErrorWithTooltip(Component.translatable("viewer.wt_workshop.transfer_unsupported"));
      }

      List<RecipeFill.Entry> entries = ViewerRecipes.entries(plan);
      List<Integer> missing = RecipeFill.missing(player, menu, entries);
      if (!missing.isEmpty()) {
         // Viewer slots are added inputs first, then catalysts, matching Planned.source().
         List<IRecipeSlotView> views = new ArrayList<>(slots.getSlotViews(RecipeIngredientRole.INPUT));
         views.addAll(slots.getSlotViews(RecipeIngredientRole.CATALYST));
         List<IRecipeSlotView> missingViews = new ArrayList<>();
         for (int i : missing) {
            int source = plan.get(i).source();
            if (source < views.size()) {
               missingViews.add(views.get(source));
            }
         }

         return this.helper.createUserErrorForMissingSlots(Component.translatable("viewer.wt_workshop.transfer_missing"), missingViews);
      }

      if (doTransfer) {
         PacketDistributor.sendToServer(new FillRecipePayload(menu.containerId, maxTransfer, entries));
      }

      return null;
   }
}
