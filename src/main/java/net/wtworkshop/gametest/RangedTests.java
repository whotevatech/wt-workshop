package net.wtworkshop.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.wtworkshop.Registration;
import net.wtworkshop.Workshop;
import net.wtworkshop.builder.PartBuilderLogic;
import net.wtworkshop.compat.ViewerRecipes;
import net.wtworkshop.material.Materials;
import net.wtworkshop.part.PartItem;
import net.wtworkshop.part.PartType;
import net.wtworkshop.station.RecipeFill;
import net.wtworkshop.station.StationLogic;
import net.wtworkshop.station.StationMenu;
import net.wtworkshop.tool.ArrowData;
import net.wtworkshop.tool.Modifier;
import net.wtworkshop.tool.ToolData;
import net.wtworkshop.tool.ToolType;
import net.wtworkshop.tool.WorkshopArrow;
import net.wtworkshop.tool.WorkshopArrowItem;
import net.wtworkshop.tool.WorkshopBow;
import net.wtworkshop.tool.WorkshopCrossbow;
import net.wtworkshop.tool.WorkshopTool;

/** 0.9 ranged weapons: assembly, parts, stats, virtual enchantments and real shots. */
@GameTestHolder(Workshop.ID)
@PrefixGameTestTemplate(false)
public final class RangedTests {
   private static ItemStack bow(String limb) {
      return WorkshopTool.create(ToolType.BOW, ToolData.of(limb, "wood", "string"));
   }

   private static StationLogic.Outcome station(GameTestHelper h, ItemStack a, ItemStack b, ItemStack c) {
      return StationLogic.compute(List.of(a, b, c, ItemStack.EMPTY, ItemStack.EMPTY), h.getLevel());
   }

   private static int ench(GameTestHelper h, ItemStack stack, net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> key) {
      var holder = h.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(key);
      return stack.getEnchantmentLevel(holder);
   }

   @GameTest(template = "empty")
   public static void bowAndCrossbowAssemble(GameTestHelper h) {
      var bowOut = station(h, PartItem.create(PartType.BOW_LIMB, Materials.WOOD), PartItem.create(PartType.HANDLE, Materials.WOOD), PartItem.create(PartType.BOWSTRING, Materials.STRING));
      h.assertTrue(bowOut.success() && bowOut.result().getItem() instanceof WorkshopBow, "Bow did not assemble");
      var cbOut = station(h, PartItem.create(PartType.BOW_LIMB, Materials.IRON), PartItem.create(PartType.TOUGH_HANDLE, Materials.WOOD), PartItem.create(PartType.BOWSTRING, Materials.LEATHER));
      h.assertTrue(cbOut.success() && cbOut.result().getItem() instanceof WorkshopCrossbow, "Crossbow did not assemble");
      h.assertTrue(WorkshopTool.usable(bowOut.result()) && WorkshopTool.usable(cbOut.result()), "New ranged weapons unusable");
      h.succeed();
   }

   @GameTest(template = "empty")
   public static void arrowsAssembleInFours(GameTestHelper h) {
      var out = station(h, PartItem.create(PartType.ARROW_HEAD, Materials.IRON), PartItem.create(PartType.ARROW_SHAFT, Materials.BAMBOO), PartItem.create(PartType.FLETCHING, Materials.FEATHER));
      h.assertTrue(out.success() && out.result().is(Registration.ARROW.get()) && out.result().getCount() == 4, "Arrows did not assemble as 4");
      var data = WorkshopArrowItem.data(out.result());
      h.assertTrue(data != null && data.head().equals("iron") && data.fletching().equals("feather"), "Arrow data wrong");
      h.assertTrue(out.consume()[0] == 1 && out.consume()[1] == 1 && out.consume()[2] == 1, "Arrow parts not consumed one each");
      h.assertTrue(out.result().is(net.minecraft.tags.ItemTags.ARROWS), "Workshop arrows are not in the arrows tag");
      h.succeed();
   }

   @GameTest(template = "empty")
   public static void softPartsOnlyTakeSoftMaterials(GameTestHelper h) {
      h.assertTrue(PartType.BOWSTRING.accepts(Materials.STRING) && PartType.BOWSTRING.accepts(Materials.LEATHER), "Bowstring rejects string/leather");
      h.assertTrue(!PartType.BOWSTRING.accepts(Materials.CHAIN) && !PartType.BOWSTRING.accepts(Materials.IRON), "Bowstring accepts metal");
      h.assertTrue(PartType.FLETCHING.accepts(Materials.FEATHER) && !PartType.FLETCHING.accepts(Materials.CHAIN), "Fletching materials wrong");
      h.assertTrue(!PartType.BINDING.accepts(Materials.FEATHER) && !PartType.GUARD.accepts(Materials.FEATHER), "Feather accepted as a tool binding");
      var feather = PartBuilderLogic.compute(new ItemStack(Registration.PATTERNS.get(PartType.FLETCHING).get()), new ItemStack(Items.FEATHER, 4), -1, h.getLevel());
      h.assertTrue(feather.success() && "feather".equals(feather.result().get(Registration.PART_MATERIAL.get())), "Part Builder can't make feather fletching");
      var chainString = PartBuilderLogic.compute(new ItemStack(Registration.PATTERNS.get(PartType.BOWSTRING).get()), new ItemStack(Items.CHAIN, 8), -1, h.getLevel());
      h.assertTrue(!chainString.success(), "Part Builder made a chain bowstring");
      h.succeed();
   }

   @GameTest(template = "empty")
   public static void rangedStatsFollowMaterialsAndModifiers(GameTestHelper h) {
      var wood = WorkshopTool.stats(bow("wood"));
      var iron = WorkshopTool.stats(bow("iron"));
      h.assertTrue(iron.power() > wood.power() && iron.drawTicks() > wood.drawTicks() && iron.velocity() > wood.velocity(), "Limb material does not trade power for draw");
      var haste = WorkshopTool.stats(WorkshopTool.create(ToolType.BOW, ToolData.of("iron", "wood", "string").withModifierAdded(Modifier.HASTE).withModifierAdded(Modifier.HASTE)));
      h.assertTrue(haste.drawTicks() < iron.drawTicks(), "Haste did not speed up the draw");
      var sharp = WorkshopTool.stats(WorkshopTool.create(ToolType.BOW, ToolData.of("iron", "wood", "string").withModifierAdded(Modifier.SHARPNESS)));
      h.assertTrue(Math.abs(sharp.power() - iron.power() - 0.1F) < 0.001F, "Sharpness did not add 10% arrow damage");
      h.assertTrue(iron.attack() == 0.0F, "Bows gained melee damage");
      h.succeed();
   }

   @GameTest(template = "empty")
   public static void rangedModifiersMapToVanillaEnchantments(GameTestHelper h) {
      var cb = WorkshopTool.create(ToolType.CROSSBOW, ToolData.of("iron", "wood", "string")
         .withModifierAdded(Modifier.MULTISHOT).withModifierAdded(Modifier.PIERCING).withModifierAdded(Modifier.HASTE).withModifierAdded(Modifier.HASTE).withModifierAdded(Modifier.HASTE));
      h.assertTrue(ench(h, cb, Enchantments.MULTISHOT) == 1 && ench(h, cb, Enchantments.PIERCING) == 1 && ench(h, cb, Enchantments.QUICK_CHARGE) == 2, "Crossbow virtual enchantments wrong");
      var b = WorkshopTool.create(ToolType.BOW, ToolData.of("iron", "wood", "string").withModifierAdded(Modifier.FIERY).withModifierAdded(Modifier.KNOCKBACK).withModifierAdded(Modifier.INFINITY));
      h.assertTrue(ench(h, b, Enchantments.FLAME) == 1 && ench(h, b, Enchantments.PUNCH) == 1 && ench(h, b, Enchantments.INFINITY) == 1, "Bow virtual enchantments wrong");
      h.assertTrue(ench(h, b, Enchantments.FIRE_ASPECT) == 0 && ench(h, b, Enchantments.KNOCKBACK) == 0 && ench(h, b, Enchantments.MULTISHOT) == 0, "Bow leaked melee/crossbow enchantments");
      h.assertTrue(!Modifier.SILKY.allowedOn(ToolType.BOW) && !Modifier.AUTOSMELT.allowedOn(ToolType.CROSSBOW) && !Modifier.MULTISHOT.allowedOn(ToolType.BOW) && !Modifier.INFINITY.allowedOn(ToolType.CROSSBOW), "Ranged modifier rules wrong");
      h.assertTrue(Modifier.INFINITY.conflictsWith(Modifier.MENDING), "Infinity should conflict with Mending");
      h.succeed();
   }

   @GameTest(template = "empty")
   public static void fullDrawShotUsesBowStats(GameTestHelper h) {
      var p = h.makeMockServerPlayerInLevel();
      p.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
      var stack = bow("iron");
      p.setItemInHand(InteractionHand.MAIN_HAND, stack);
      p.getInventory().add(new ItemStack(Items.ARROW, 5));
      var item = (WorkshopBow) stack.getItem();
      item.releaseUsing(stack, h.getLevel(), p, item.getUseDuration(stack, p) - 200);
      var arrows = h.getLevel().getEntitiesOfClass(AbstractArrow.class, new AABB(p.blockPosition()).inflate(8), e -> e.getOwner() == p);
      var power = WorkshopTool.stats(stack).power();
      h.assertTrue(arrows.size() == 1, "Expected one arrow, got " + arrows.size());
      h.assertTrue(Math.abs(arrows.get(0).getBaseDamage() - 2.0 * power) < 0.001, "Arrow damage not scaled by bow power");
      h.assertTrue(arrows.get(0).isCritArrow(), "Full draw was not a crit");
      h.assertTrue(stack.getDamageValue() == 1 || WorkshopTool.stats(stack).spareChance(WorkshopTool.data(stack)) > 0, "Bow took no wear");
      h.assertTrue(WorkshopTool.data(stack).xp() > 0, "Full-draw shot gave no tool XP");
      int left = 0;
      for (var s : p.getInventory().items) if (s.is(Items.ARROW)) left += s.getCount();
      h.assertTrue(left == 4, "Arrow not consumed");
      h.succeed();
   }

   @GameTest(template = "empty")
   public static void workshopArrowsWorkInVanillaBows(GameTestHelper h) {
      var p = h.makeMockServerPlayerInLevel();
      p.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
      var vanilla = new ItemStack(Items.BOW);
      p.setItemInHand(InteractionHand.MAIN_HAND, vanilla);
      var ammo = WorkshopArrowItem.create(new ArrowData("diamond", "wood", "feather"), 2);
      p.getInventory().add(ammo);
      ((net.minecraft.world.item.BowItem) Items.BOW).releaseUsing(vanilla, h.getLevel(), p, Items.BOW.getUseDuration(vanilla, p) - 200);
      var arrows = h.getLevel().getEntitiesOfClass(WorkshopArrow.class, new AABB(p.blockPosition()).inflate(8), e -> e.getOwner() == p);
      h.assertTrue(arrows.size() == 1, "Vanilla bow did not fire a workshop arrow");
      var expected = new ArrowData("diamond", "wood", "feather").stats().damage();
      h.assertTrue(Math.abs(arrows.get(0).getBaseDamage() - expected) < 0.001 && expected > 2.0F, "Workshop arrow damage wrong: " + arrows.get(0).getBaseDamage());
      h.assertTrue(WorkshopArrowItem.data(arrows.get(0).getPickupItemStackOrigin()) != null, "Fired arrow lost its materials");
      h.succeed();
   }

   @GameTest(template = "empty")
   public static void crossbowMultishotFiresThree(GameTestHelper h) {
      var p = h.makeMockServerPlayerInLevel();
      p.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
      var cb = WorkshopTool.create(ToolType.CROSSBOW, ToolData.of("iron", "wood", "string").withModifierAdded(Modifier.MULTISHOT));
      p.setItemInHand(InteractionHand.MAIN_HAND, cb);
      cb.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(List.of(new ItemStack(Items.ARROW), new ItemStack(Items.ARROW), new ItemStack(Items.ARROW))));
      ((WorkshopCrossbow) cb.getItem()).performShooting(h.getLevel(), p, InteractionHand.MAIN_HAND, cb, 3.15F, 1.0F, null);
      var arrows = h.getLevel().getEntitiesOfClass(AbstractArrow.class, new AABB(p.blockPosition()).inflate(8), e -> e.getOwner() == p);
      h.assertTrue(arrows.size() == 3, "Expected 3 crossbow arrows, got " + arrows.size());
      h.assertTrue(!WorkshopCrossbow.isCharged(cb), "Crossbow still charged after firing");
      h.succeed();
   }

   @GameTest(template = "empty")
   public static void arrowRecipeFillsStation(GameTestHelper h) {
      var p = h.makeMockPlayer(GameType.SURVIVAL);
      p.getInventory().add(PartItem.create(PartType.ARROW_HEAD, Materials.STONE));
      p.getInventory().add(PartItem.create(PartType.ARROW_SHAFT, Materials.BONE));
      p.getInventory().add(PartItem.create(PartType.FLETCHING, Materials.STRING));
      var menu = new StationMenu(1, p.getInventory());
      var display = ViewerRecipes.build(h.getLevel()).stream().filter(d -> d.id().getPath().contains("assembly/arrow")).findFirst().orElseThrow();
      h.assertTrue(RecipeFill.fill(p, menu, ViewerRecipes.entries(ViewerRecipes.plan(display)), false), "Arrow recipe fill failed");
      h.assertTrue(menu.preview().is(Registration.ARROW.get()) && menu.preview().getCount() == 4, "Station did not preview 4 arrows");
      h.succeed();
   }
}
