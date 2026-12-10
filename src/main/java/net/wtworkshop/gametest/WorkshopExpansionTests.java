package net.wtworkshop.gametest;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.*;
import net.wtworkshop.material.*;
import net.wtworkshop.part.*;
import net.wtworkshop.station.*;
import net.wtworkshop.tool.*;

@GameTestHolder("wt_workshop") @PrefixGameTestTemplate(false)
public final class WorkshopExpansionTests {
    @GameTest(template="empty") public static void namingPreservesDataAndSurvivesSwapAndSave(GameTestHelper h){
        var d=ToolData.of("iron","wood","string").withModifierAdded(Modifier.HASTE).withXp(3,27).withExpansion("copper");
        var tool=WorkshopTool.create(ToolType.PICKAXE,d);tool.setDamageValue(44);
        h.assertTrue(StationNaming.rename(tool,"  My §cWorkshop\nPick  ") && tool.getHoverName().getString().equals("My WorkshopPick"),"Name sanitization failed");
        h.assertTrue(WorkshopTool.data(tool).equals(d)&&tool.getDamageValue()==44,"Naming changed tool state");
        var result=StationLogic.compute(List.of(PartItem.create(PartType.PICKAXE_HEAD,Materials.DIAMOND),ItemStack.EMPTY,ItemStack.EMPTY,tool,ItemStack.EMPTY),h.getLevel());
        h.assertTrue(result.success()&&result.result().getHoverName().getString().equals("My WorkshopPick")&&WorkshopTool.data(result.result()).level()==3,"Swap lost name or XP");
        var ops=h.getLevel().registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
        var saved=ItemStack.CODEC.parse(ops,ItemStack.CODEC.encodeStart(ops,result.result()).getOrThrow()).getOrThrow();
        h.assertTrue(ItemStack.matches(saved,result.result()),"Named tool save roundtrip failed");
        StationNaming.rename(saved,"");h.assertTrue(!saved.has(DataComponents.CUSTOM_NAME)&&WorkshopTool.data(saved).modifierLevel(Modifier.HASTE)==1,"Clear name damaged tool data");
        h.assertTrue(StationNaming.clean("🙂".repeat(70)).codePointCount(0,StationNaming.clean("🙂".repeat(70)).length())==50,"Unicode name limit wrong");
        h.succeed();
    }
    @GameTest(template="empty") public static void stationNamingRejectsOtherInputsAndBareItems(GameTestHelper h){
        var p=h.makeMockPlayer(GameType.SURVIVAL);var menu=new StationMenu(1,p.getInventory());
        menu.getSlot(4).set(WorkshopTool.create(ToolType.AXE,ToolData.of("iron","wood","string")));
        menu.getSlot(5).set(new ItemStack(Items.REDSTONE));
        h.assertTrue(!menu.renameTool("Blocked")&&!menu.tool().has(DataComponents.CUSTOM_NAME),"Rename ignored pending operation");
        menu.getSlot(5).set(ItemStack.EMPTY);
        h.assertTrue(menu.renameTool("Old Friend")&&menu.tool().getHoverName().getString().equals("Old Friend"),"Station rename failed");
        h.assertTrue(menu.preview().isEmpty()&&menu.tool().getCount()==1,"Rename created duplicate output");
        h.assertTrue(!StationNaming.rename(new ItemStack(Items.IRON_PICKAXE),"No")&&!menu.renameTool("x".repeat(129)),"Invalid rename accepted");
        h.succeed();
    }
    @GameTest(template="empty") public static void newTraitsHaveRoleSpecificTradeoffs(GameTestHelper h){
        var flexible=ToolStats.of(ToolType.PICKAXE,ToolData.of("iron","wood","string"));
        h.assertTrue(flexible.trait(Trait.FLEXIBLE)==1&&flexible.durability()==266&&Math.abs(flexible.speed()-6.3)<0.001,"Flexible stats disagree with description");
        var balanced=ToolStats.of(ToolType.PICKAXE,ToolData.of("iron","iron","string"));
        h.assertTrue(balanced.trait(Trait.BALANCED)==1&&balanced.attackSpeed()>flexible.attackSpeed()&&balanced.speed()<flexible.speed(),"Balanced tradeoff missing");
        var tempered=ToolStats.of(ToolType.PICKAXE,ToolData.of("iron","copper","string"));
        h.assertTrue(tempered.trait(Trait.TEMPERED)==1&&tempered.durability()>flexible.durability()&&tempered.attack()<flexible.attack(),"Tempered tradeoff missing");
        h.assertTrue(!Materials.COPPER.traits(PartRole.HEAD).containsKey(Trait.TEMPERED),"Handle trait leaked onto head");
        h.succeed();
    }
    @GameTest(template="empty") public static void comparisonPredictsRealSwapWithoutMutation(GameTestHelper h){
        var tool=WorkshopTool.create(ToolType.PICKAXE,ToolData.of("iron","wood","string").withXp(2,9));tool.setDamageValue(40);
        var input=List.of(ItemStack.EMPTY,PartItem.create(PartType.HANDLE,Materials.IRON),ItemStack.EMPTY,tool,ItemStack.EMPTY);
        var result=StationLogic.compute(input,h.getLevel());
        var lines=StationComparison.lines(tool,result.result());
        h.assertTrue(result.success()&&WorkshopTool.stats(result.result()).trait(Trait.BALANCED)==1,"Real swap differs from expected trait");
        h.assertTrue(lines.stream().anyMatch(c->c.getString().toLowerCase(java.util.Locale.ROOT).contains("balanced")),"Comparison omits gained trait");
        h.assertTrue(tool.getDamageValue()==40&&WorkshopTool.data(tool).materialId(PartRole.HANDLE).equals("wood")&&input.get(1).getCount()==1,"Comparison mutated inputs");
        h.assertTrue(Math.abs(tool.getDamageValue()/(double)tool.getMaxDamage()-result.result().getDamageValue()/(double)result.result().getMaxDamage())<.01,"Swap did not retain wear");
        h.succeed();
    }
}
