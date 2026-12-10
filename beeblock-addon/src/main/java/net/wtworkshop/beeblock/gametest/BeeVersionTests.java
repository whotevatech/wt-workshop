package net.wtworkshop.beeblock.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;

/** The addon must accept every 0.9.x Workshop release but no 0.10 build, including 0.10 pre-releases. */
@GameTestHolder("wt_workshop")
@PrefixGameTestTemplate(false)
public final class BeeVersionTests {
   @GameTest(template = "empty")
   public static void workshopRangeStopsBefore010(GameTestHelper h) {
      var dep = ModList.get().getModContainerById("wt_beeblock_workshop").orElseThrow().getModInfo().getDependencies().stream()
         .filter(d -> d.getModId().equals("wt_workshop")).findFirst().orElseThrow();
      var range = dep.getVersionRange();
      for (String ok : new String[]{"0.9.0-beta.1", "0.9.1-beta.1", "0.9.10"}) {
         h.assertTrue(range.containsVersion(new DefaultArtifactVersion(ok)), "Range rejects " + ok);
      }
      for (String bad : new String[]{"0.8.4-beta.1", "0.9.0-alpha.1", "0.10.0-alpha.1", "0.10.0-beta.1", "0.10.0"}) {
         h.assertTrue(!range.containsVersion(new DefaultArtifactVersion(bad)), "Range accepts " + bad);
      }
      h.succeed();
   }

   @GameTest(template = "empty")
   public static void royalRenewalRepairsBows(GameTestHelper h) {
      var p = h.makeMockServerPlayerInLevel();
      p.gameMode.changeGameModeForPlayer(net.minecraft.world.level.GameType.SURVIVAL);
      var data = net.wtworkshop.tool.ToolData.of("iron", "wood", "string")
         .withAddonSlot(net.wtworkshop.beeblock.BeeWorkshop.ROYAL, net.wtworkshop.tool.Modifier.Slot.ABILITY)
         .withModifierAdded(net.wtworkshop.beeblock.BeeWorkshop.ROYAL);
      var bow = net.wtworkshop.tool.WorkshopTool.create(net.wtworkshop.tool.ToolType.BOW, data);
      bow.setDamageValue(10);
      p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, bow);
      p.getFoodData().setFoodLevel(20);
      h.assertTrue(net.wtworkshop.beeblock.RoyalRenewalEvents.repairHeld(p) && p.getMainHandItem().getDamageValue() < 10, "Royal Renewal did not repair a bow");
      h.succeed();
   }
}
