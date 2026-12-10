package net.wtworkshop.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.wtworkshop.Registration;
import net.wtworkshop.Workshop;
import net.wtworkshop.material.Materials;
import net.wtworkshop.material.Trait;
import net.wtworkshop.smeltery.SmelteryBlockEntity;
import net.wtworkshop.tool.ToolData;
import net.wtworkshop.tool.ToolStats;
import net.wtworkshop.tool.ToolType;
import net.wtworkshop.tool.WorkshopTool;

/** Regression coverage for the bugs fixed in 0.7.1. */
@GameTestHolder(Workshop.ID)
@PrefixGameTestTemplate(false)
public final class RegressionTests {
   private static SmelteryBlockEntity looseSmeltery(GameTestHelper h) {
      var be = new SmelteryBlockEntity(h.absolutePos(BlockPos.ZERO), Registration.SMELTERY.get().defaultBlockState());
      be.setLevel(h.getLevel());
      return be;
   }

   private static void tick(GameTestHelper h, SmelteryBlockEntity be, int ticks) {
      for (int i = 0; i < ticks; i++) {
         SmelteryBlockEntity.serverTick(h.getLevel(), be.getBlockPos(), be.getBlockState(), be);
      }
   }

   private static void fillTank(GameTestHelper h, SmelteryBlockEntity be, String molten, int amount) {
      var tag = new CompoundTag();
      var tank = new ListTag();
      var fluid = new CompoundTag();
      fluid.putString("molten", molten);
      fluid.putInt("amount", amount);
      tank.add(fluid);
      tag.put("tank", tank);
      tag.put("items", be.items().serializeNBT(h.getLevel().registryAccess()));
      be.loadWithComponents(tag, h.getLevel().registryAccess());
   }

   @GameTest(template = "empty")
   public static void hammerSkipsBlocksItCannotHarvest(GameTestHelper h) {
      var p = h.makeMockServerPlayerInLevel();
      p.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
      p.setItemInHand(InteractionHand.MAIN_HAND, WorkshopTool.create(ToolType.HAMMER, ToolData.of("stone", "wood", "string")));
      var pos = h.absolutePos(new BlockPos(1, 1, 1));
      p.setPos(pos.getX() + .5, pos.getY() + 4, pos.getZ() + .5);
      p.setXRot(90);
      for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) h.getLevel().setBlockAndUpdate(pos.offset(x, 0, z), Blocks.STONE.defaultBlockState());
      h.getLevel().setBlockAndUpdate(pos.offset(1, 0, 0), Blocks.DIAMOND_ORE.defaultBlockState());
      h.assertTrue(p.gameMode.destroyBlock(pos), "Centre block did not break");
      h.assertTrue(h.getLevel().getBlockState(pos.offset(1, 0, 0)).is(Blocks.DIAMOND_ORE), "Stone hammer destroyed diamond ore");
      h.assertTrue(h.getLevel().getBlockState(pos.offset(-1, 0, 0)).isAir(), "Area mining stopped breaking harvestable stone");
      h.succeed();
   }

   @GameTest(template = "empty")
   public static void hopperFedSmelteryStillMelts(GameTestHelper h) {
      var be = looseSmeltery(h);
      be.items().setStackInSlot(0, new ItemStack(Items.IRON_INGOT));
      be.items().setStackInSlot(3, new ItemStack(Items.COAL, 4));
      var top = SmelteryBlockEntity.itemHandler(be, Direction.UP);
      for (int t = 0; t < 300; t++) {
         if (t % 8 == 0) top.insertItem(0, new ItemStack(Items.IRON_INGOT), false); // what a hopper does
         tick(h, be, 1);
      }
      h.assertTrue(be.stored() >= 180, "Hopper-fed smeltery stalled (stored=" + be.stored() + ")");
      h.succeed();
   }

   @GameTest(template = "empty")
   public static void broadAxeLeavesLogBuildings(GameTestHelper h) {
      var p = h.makeMockServerPlayerInLevel();
      p.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
      p.setItemInHand(InteractionHand.MAIN_HAND, WorkshopTool.create(ToolType.BROAD_AXE, ToolData.of("iron", "wood", "string")));
      var base = h.absolutePos(new BlockPos(2, 1, 2));
      for (int y = 0; y < 4; y++) h.getLevel().setBlockAndUpdate(base.above(y), Blocks.OAK_LOG.defaultBlockState());
      // Player-placed leaves are persistent and must not count as a tree.
      h.getLevel().setBlockAndUpdate(base.above(3).east(), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
      p.gameMode.destroyBlock(base);
      h.assertTrue(h.getLevel().getBlockState(base.above()).is(Blocks.OAK_LOG), "Broad Axe felled a log pillar");
      h.succeed();
   }

   @GameTest(template = "empty")
   public static void broadAxeStillFellsTrees(GameTestHelper h) {
      var p = h.makeMockServerPlayerInLevel();
      p.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
      p.setItemInHand(InteractionHand.MAIN_HAND, WorkshopTool.create(ToolType.BROAD_AXE, ToolData.of("iron", "wood", "string")));
      var base = h.absolutePos(new BlockPos(2, 1, 2));
      for (int y = 0; y < 4; y++) h.getLevel().setBlockAndUpdate(base.above(y), Blocks.OAK_LOG.defaultBlockState());
      h.getLevel().setBlock(base.above(4), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, false).setValue(LeavesBlock.DISTANCE, 1), Block.UPDATE_CLIENTS);
      p.gameMode.destroyBlock(base);
      for (int y = 0; y < 4; y++) h.assertTrue(h.getLevel().getBlockState(base.above(y)).isAir(), "Tree log left at height " + y);
      h.succeed();
   }

   @GameTest(template = "empty")
   public static void smelteryKeepsTankWhenBroken(GameTestHelper h) {
      var pos = h.absolutePos(new BlockPos(1, 1, 1));
      h.getLevel().setBlockAndUpdate(pos, Registration.SMELTERY.get().defaultBlockState());
      var be = (SmelteryBlockEntity) h.getLevel().getBlockEntity(pos);
      fillTank(h, be, "iron", 450);
      var drops = Block.getDrops(be.getBlockState(), h.getLevel(), pos, be, null, new ItemStack(Items.IRON_PICKAXE));
      var item = drops.stream().filter(s -> s.is(Registration.SMELTERY_ITEM.get())).findFirst().orElseThrow();
      h.assertTrue(item.has(Registration.SMELTERY_TANK.get()), "Dropped smeltery lost its tank");
      var placed = looseSmeltery(h);
      placed.applyComponentsFromItemStack(item);
      h.assertTrue(placed.stored() == 450, "Placed smeltery did not restore its tank (stored=" + placed.stored() + ")");
      h.succeed();
   }

   @GameTest(template = "empty")
   public static void castProgressSurvivesReload(GameTestHelper h) {
      var be = looseSmeltery(h);
      fillTank(h, be, "iron", 810);
      be.items().setStackInSlot(4, new ItemStack(Registration.INGOT_CAST.get()));
      tick(h, be, 30);
      var copy = looseSmeltery(h);
      copy.loadWithComponents(be.saveWithoutMetadata(h.getLevel().registryAccess()), h.getLevel().registryAccess());
      tick(h, copy, 10);
      h.assertTrue(copy.items().getStackInSlot(5).is(Items.IRON_INGOT), "Cast progress was lost on reload");
      h.succeed();
   }

   @GameTest(template = "empty")
   public static void cosmeticTraitsNowDoSomething(GameTestHelper h) {
      // Leather vs chain binding / bamboo vs wood handle: compare against the stats the parts alone would give.
      var chain = ToolStats.of(ToolType.PICKAXE, ToolData.of("iron", "wood", "chain"));
      var tanned = ToolStats.of(ToolType.PICKAXE, ToolData.of("iron", "wood", "leather"));
      var waxed = ToolStats.of(ToolType.PICKAXE, ToolData.of("iron", "wood", "honeycomb"));
      var wood = ToolStats.of(ToolType.PICKAXE, ToolData.of("iron", "wood", "leather"));
      var light = ToolStats.of(ToolType.PICKAXE, ToolData.of("iron", "bamboo", "leather"));
      h.assertTrue(tanned.trait(Trait.TANNED) > 0 && waxed.trait(Trait.HONEYED) > 0 && light.trait(Trait.LIGHTWEIGHT) > 0, "Trait missing from material");
      h.assertTrue(light.attackSpeed() >= wood.attackSpeed() + 0.19F, "Lightweight did not speed up swings");
      float leatherShare = (1.0F + Materials.LEATHER.binding().durability()) / (1.0F + Materials.CHAIN.binding().durability());
      float chainOnly = chain.durability() / (1.0F + 0.10F * chain.trait(Trait.TANNED));
      h.assertTrue(tanned.durability() >= Math.round(chainOnly * leatherShare * 1.09F), "Tanned gave no extra durability");
      float waxShare = (1.0F + Materials.HONEYCOMB.binding().speed()) / (1.0F + Materials.CHAIN.binding().speed());
      h.assertTrue(waxed.speed() >= chain.speed() * waxShare * 1.049F, "Honeyed gave no extra speed");
      h.succeed();
   }
}
