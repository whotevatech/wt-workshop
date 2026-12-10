package net.wtworkshop.gametest;

import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.wtworkshop.Registration;
import net.wtworkshop.Workshop;
import net.wtworkshop.builder.PartBuilderMenu;
import net.wtworkshop.compat.ViewerRecipes;
import net.wtworkshop.material.Materials;
import net.wtworkshop.part.PartItem;
import net.wtworkshop.part.PartType;
import net.wtworkshop.station.RecipeFill;
import net.wtworkshop.station.StationMenu;
import net.wtworkshop.tool.Modifier;
import net.wtworkshop.tool.ToolData;
import net.wtworkshop.tool.ToolType;
import net.wtworkshop.tool.WorkshopTool;

/** JEI/EMI recipe transfer: the shared server-side fill logic, driven by the real viewer recipe plans. */
@GameTestHolder(Workshop.ID)
@PrefixGameTestTemplate(false)
public final class RecipeFillTests {
   private static ViewerRecipes.Display find(GameTestHelper h, ViewerRecipes.Kind kind, String idPart) {
      return ViewerRecipes.build(h.getLevel()).stream()
         .filter(d -> d.kind() == kind && d.id().getPath().endsWith(idPart)).findFirst().orElseThrow();
   }

   private static int count(net.minecraft.world.entity.player.Player p, net.minecraft.world.item.Item item) {
      int n = 0;
      for (ItemStack s : p.getInventory().items) {
         if (s.is(item)) {
            n += s.getCount();
         }
      }
      return n;
   }

   @GameTest(template = "empty")
   public static void assemblyFillAcceptsAnyMaterial(GameTestHelper h) {
      var p = h.makeMockPlayer(GameType.SURVIVAL);
      p.getInventory().add(PartItem.create(PartType.PICKAXE_HEAD, Materials.COPPER));
      p.getInventory().add(PartItem.create(PartType.HANDLE, Materials.BONE));
      p.getInventory().add(PartItem.create(PartType.BINDING, Materials.LEATHER));
      var menu = new StationMenu(1, p.getInventory());
      var plan = ViewerRecipes.entries(ViewerRecipes.plan(find(h, ViewerRecipes.Kind.ASSEMBLY, "assembly/pickaxe")));
      h.assertTrue(RecipeFill.missing(p, menu, plan).isEmpty(), "Copper/bone/leather parts not accepted");
      h.assertTrue(RecipeFill.fill(p, menu, plan, false), "Fill reported failure");
      var out = menu.preview();
      var data = WorkshopTool.data(out);
      h.assertTrue(out.is(Registration.TOOLS.get(ToolType.PICKAXE).get()) && data != null && data.materialId(net.wtworkshop.material.PartRole.HEAD).equals("copper"), "Station did not preview the copper pickaxe");
      h.assertTrue(p.getInventory().items.stream().allMatch(ItemStack::isEmpty), "Parts left behind in inventory");
      h.succeed();
   }

   @GameTest(template = "empty")
   public static void modifierFillMovesToolAndIngredients(GameTestHelper h) {
      var p = h.makeMockPlayer(GameType.SURVIVAL);
      p.getInventory().add(WorkshopTool.create(ToolType.PICKAXE, ToolData.of("iron", "wood", "string")));
      p.getInventory().add(new ItemStack(Items.REDSTONE, 40));
      var menu = new StationMenu(1, p.getInventory());
      var plan = ViewerRecipes.entries(ViewerRecipes.plan(find(h, ViewerRecipes.Kind.MODIFIERS, "modifier/pickaxe/haste/redstone")));
      h.assertTrue(RecipeFill.fill(p, menu, plan, false), "Fill reported failure");
      h.assertTrue(menu.tool().getItem() instanceof WorkshopTool && menu.getSlot(5).getItem().getCount() == 16, "Wrong tool/redstone placement");
      h.assertTrue(count(p, Items.REDSTONE) == 24, "Redstone not taken exactly");
      h.assertTrue(WorkshopTool.data(menu.preview()).modifierLevel(Modifier.HASTE) == 1, "Station preview did not add Haste");
      h.succeed();
   }

   @GameTest(template = "empty")
   public static void maxFillTakesWholeStack(GameTestHelper h) {
      var p = h.makeMockPlayer(GameType.SURVIVAL);
      p.getInventory().add(WorkshopTool.create(ToolType.PICKAXE, ToolData.of("iron", "wood", "string")));
      p.getInventory().add(new ItemStack(Items.REDSTONE, 40));
      var menu = new StationMenu(1, p.getInventory());
      var plan = ViewerRecipes.entries(ViewerRecipes.plan(find(h, ViewerRecipes.Kind.MODIFIERS, "modifier/pickaxe/haste/redstone")));
      RecipeFill.fill(p, menu, plan, true);
      h.assertTrue(menu.getSlot(5).getItem().getCount() == 40 && menu.tool().getCount() == 1, "Max fill wrong");
      h.succeed();
   }

   @GameTest(template = "empty")
   public static void fillReturnsExistingInputsAndNeverDupes(GameTestHelper h) {
      var p = h.makeMockPlayer(GameType.SURVIVAL);
      p.getInventory().add(PartItem.create(PartType.PICKAXE_HEAD, Materials.IRON));
      p.getInventory().add(PartItem.create(PartType.HANDLE, Materials.WOOD));
      var menu = new StationMenu(1, p.getInventory());
      menu.getSlot(5).set(new ItemStack(Items.QUARTZ, 5));
      var plan = ViewerRecipes.entries(ViewerRecipes.plan(find(h, ViewerRecipes.Kind.ASSEMBLY, "assembly/pickaxe")));
      h.assertTrue(!RecipeFill.missing(p, menu, plan).isEmpty(), "Missing binding not reported");
      h.assertTrue(!RecipeFill.fill(p, menu, plan, false), "Incomplete fill reported success");
      h.assertTrue(count(p, Items.QUARTZ) == 5 && menu.getSlot(5).getItem().isEmpty(), "Old input not returned");
      int parts = 0;
      for (int i = 1; i <= 5; i++) parts += menu.getSlot(i).getItem().getCount();
      for (ItemStack s : p.getInventory().items) if (s.getItem() instanceof PartItem) parts += s.getCount();
      h.assertTrue(parts == 2 && menu.preview().isEmpty(), "Parts duplicated or lost");
      h.succeed();
   }

   @GameTest(template = "empty")
   public static void partBuilderFillsPatternAndMaterial(GameTestHelper h) {
      var p = h.makeMockPlayer(GameType.SURVIVAL);
      p.getInventory().add(new ItemStack(Registration.PATTERNS.get(PartType.PICKAXE_HEAD).get()));
      p.getInventory().add(new ItemStack(Items.COBBLESTONE, 10));
      var menu = new PartBuilderMenu(1, p.getInventory());
      var display = ViewerRecipes.build(h.getLevel()).stream()
         .filter(d -> d.kind() == ViewerRecipes.Kind.PARTS && d.output().items().getFirst().getItem() instanceof PartItem part
            && part.type == PartType.PICKAXE_HEAD && "stone".equals(d.output().items().getFirst().get(Registration.PART_MATERIAL.get())))
         .findFirst().orElseThrow();
      var plan = ViewerRecipes.entries(ViewerRecipes.plan(display));
      h.assertTrue(RecipeFill.fill(p, menu, plan, false), "Builder fill failed");
      var out = menu.compute();
      h.assertTrue(out.success() && "stone".equals(out.result().get(Registration.PART_MATERIAL.get())), "Builder did not preview a stone pickaxe head");
      h.succeed();
   }

   @GameTest(template = "empty")
   public static void fillRejectsBadPackets(GameTestHelper h) {
      var p = h.makeMockPlayer(GameType.SURVIVAL);
      p.getInventory().add(new ItemStack(Items.DIAMOND, 3));
      var menu = new StationMenu(1, p.getInventory());
      var bad = List.of(new RecipeFill.Entry(9, 1, List.of(new ItemStack(Items.DIAMOND))));
      h.assertTrue(!RecipeFill.fill(p, menu, bad, false) && count(p, Items.DIAMOND) == 3, "Out-of-range slot accepted");
      var wrongSlot = List.of(new RecipeFill.Entry(StationLogicSlots.HEAD, 1, List.of(new ItemStack(Items.DIAMOND))));
      RecipeFill.fill(p, menu, wrongSlot, false);
      h.assertTrue(menu.getSlot(1).getItem().isEmpty() && count(p, Items.DIAMOND) == 3, "Item placed into a slot that rejects it");
      h.succeed();
   }

   private static final class StationLogicSlots {
      static final int HEAD = net.wtworkshop.station.StationLogic.HEAD;
   }
}
