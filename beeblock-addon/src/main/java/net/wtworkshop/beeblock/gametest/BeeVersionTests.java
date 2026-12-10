package net.wtworkshop.beeblock.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;

/** The addon must accept every 0.8.x Workshop release but no 0.9 build, including 0.9 pre-releases. */
@GameTestHolder("wt_workshop")
@PrefixGameTestTemplate(false)
public final class BeeVersionTests {
   @GameTest(template = "empty")
   public static void workshopRangeStopsBefore09(GameTestHelper h) {
      var dep = ModList.get().getModContainerById("wt_beeblock_workshop").orElseThrow().getModInfo().getDependencies().stream()
         .filter(d -> d.getModId().equals("wt_workshop")).findFirst().orElseThrow();
      var range = dep.getVersionRange();
      for (String ok : new String[]{"0.8.1-beta.1", "0.8.2-beta.1", "0.8.10"}) {
         h.assertTrue(range.containsVersion(new DefaultArtifactVersion(ok)), "Range rejects " + ok);
      }
      for (String bad : new String[]{"0.8.0-beta.1", "0.9.0-alpha.1", "0.9.0-beta.1", "0.9.0"}) {
         h.assertTrue(!range.containsVersion(new DefaultArtifactVersion(bad)), "Range accepts " + bad);
      }
      h.succeed();
   }
}
