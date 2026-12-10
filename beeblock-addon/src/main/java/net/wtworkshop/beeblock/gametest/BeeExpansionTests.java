package net.wtworkshop.beeblock.gametest;

import java.util.List;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.gametest.*;
import net.wtworkshop.tool.*;
import net.wtworkshop.station.*;
import net.wtworkshop.beeblock.*;

@GameTestHolder("wt_workshop") @PrefixGameTestTemplate(false)
public final class BeeExpansionTests {
    private static StationLogic.Outcome apply(GameTestHelper h,ItemStack t,ItemStack i){return StationLogic.compute(List.of(ItemStack.EMPTY,ItemStack.EMPTY,ItemStack.EMPTY,t,i),h.getLevel());}
    private static ItemStack royal(){return WorkshopTool.create(ToolType.PICKAXE,ToolData.of("iron","wood","string").withModifierAdded(BeeWorkshop.ROYAL).withAddonSlot(BeeWorkshop.ROYAL,Modifier.Slot.ABILITY));}
    @GameTest(template="empty") public static void propolisPartialCostAndDurabilityComposition(GameTestHelper h){
        var tool=WorkshopTool.create(ToolType.PICKAXE,ToolData.of("iron","wood","string"));
        var partial=apply(h,tool,new ItemStack(Items.MAGMA_CREAM,3));
        h.assertTrue(partial.success()&&WorkshopTool.data(partial.result()).progressOf(BeeWorkshop.PROPOLIS)==3&&WorkshopTool.stats(partial.result()).usedUpgrades()==0,"Partial propolis incorrect");
        var done=apply(h,partial.result(),new ItemStack(Items.MAGMA_CREAM,64));
        h.assertTrue(done.success()&&done.consume()[4]==5&&WorkshopTool.stats(done.result()).usedUpgrades()==1,"Propolis exact cost wrong");
        var wax=apply(h,done.result(),new ItemStack(Items.HONEYCOMB,8)).result();
        float protection=WorkshopTool.stats(wax).spareChance(WorkshopTool.data(wax));
        h.assertTrue(Math.abs(protection-.172)<.001,"Propolis and Waxed did not compose multiplicatively");
        h.succeed();
    }
    @GameTest(template="empty") public static void royalUsesAbilitySlotAndHasCorrectLimit(GameTestHelper h){
        var tool=WorkshopTool.create(ToolType.PICKAXE,ToolData.of("iron","wood","string"));
        var done=apply(h,tool,new ItemStack(Items.GLISTERING_MELON_SLICE,64));
        h.assertTrue(done.success()&&done.consume()[4]==4&&WorkshopTool.stats(done.result()).usedAbilities()==1&&WorkshopTool.data(done.result()).modifierLevel(BeeWorkshop.ROYAL)==1,"Royal application wrong");
        h.assertTrue(!apply(h,done.result(),new ItemStack(Items.GLISTERING_MELON_SLICE,4)).success(),"Royal exceeded maximum");
        h.succeed();
    }
    @GameTest(template="empty") public static void royalRepairsOneHeldToolAndSharesCooldown(GameTestHelper h){
        var p=h.makeMockServerPlayerInLevel();p.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        var main=royal();main.setDamageValue(5);var off=royal();off.setDamageValue(8);
        p.setItemInHand(InteractionHand.MAIN_HAND,main);p.setItemInHand(InteractionHand.OFF_HAND,off);p.getFoodData().setFoodLevel(20);
        h.assertTrue(RoyalRenewalEvents.repairHeld(p)&&main.getDamageValue()==4&&off.getDamageValue()==8,"Royal repaired wrong hand or multiple tools");
        h.assertTrue(!RoyalRenewalEvents.repairHeld(p)&&main.getDamageValue()==4,"Royal ignored cooldown");
        h.succeed();
    }
    @GameTest(template="empty") public static void royalDoesNotRepairHungryCreativeOrInventoryTools(GameTestHelper h){
        var p=h.makeMockServerPlayerInLevel();p.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        var tool=royal();tool.setDamageValue(10);p.setItemInHand(InteractionHand.MAIN_HAND,tool);
        p.getFoodData().setFoodLevel(17);h.assertTrue(!RoyalRenewalEvents.repairHeld(p)&&tool.getDamageValue()==10,"Hungry player repaired tool");
        p.getFoodData().setFoodLevel(20);p.gameMode.changeGameModeForPlayer(GameType.CREATIVE);h.assertTrue(!RoyalRenewalEvents.repairHeld(p),"Creative player triggered food repair");
        p.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.getInventory().setItem(10,tool);
        h.assertTrue(!RoyalRenewalEvents.repairHeld(p)&&tool.getDamageValue()==10,"Inventory tool repaired");
        h.succeed();
    }
}
