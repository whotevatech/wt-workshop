package net.wtworkshop.beeblock;

import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.wtworkshop.api.*;
import net.wtworkshop.tool.*;

@Mod("wt_beeblock_workshop")
public final class BeeWorkshop {
    public static final String WAXED="wt_beeblock_workshop:waxed", HONEYBOUND="wt_beeblock_workshop:honeybound",
        PROPOLIS="wt_beeblock_workshop:propolis_seal", ROYAL="wt_beeblock_workshop:royal_renewal";
    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.IntValue WAX_MAX,HONEY_MAX,DURATION,COOLDOWN,PROPOLIS_MAX,ROYAL_MAX,ROYAL_INTERVAL,ROYAL_REPAIR;
    private static final ModConfigSpec.DoubleValue WAX_SAVE,PROPOLIS_SAVE,ROYAL_EXHAUSTION;
    private static final ModConfigSpec.BooleanValue PVP;
    static {
        var b=new ModConfigSpec.Builder();
        b.push("waxed");
        WAX_MAX=b.defineInRange("maximumLevel",3,0,5);
        WAX_SAVE=b.comment("Chance per level to prevent remaining wear. Total tool saving is capped at 90%.").defineInRange("savingChancePerLevel",0.1,0.0,0.3);b.pop();
        b.push("honeybound");
        HONEY_MAX=b.defineInRange("maximumLevel",2,0,3);
        DURATION=b.comment("Slowness duration after real melee health damage.").defineInRange("durationTicks",40,1,200);
        COOLDOWN=b.defineInRange("cooldownTicks",20,0,200);PVP=b.define("affectsPlayers",false);b.pop();
        b.push("propolisSeal");
        PROPOLIS_MAX=b.defineInRange("maximumLevel",2,0,5);
        PROPOLIS_SAVE=b.comment("Chance per level to prevent remaining wear; composes with Waxed under the 90% cap.").defineInRange("savingChancePerLevel",0.08,0.0,0.3);b.pop();
        b.push("royalRenewal");
        ROYAL_MAX=b.defineInRange("maximumLevel",1,0,1);
        ROYAL_INTERVAL=b.comment("Shared player cooldown. Repairs one eligible held tool, main hand first. Requires at least 18 food points and survival/adventure mode.").defineInRange("intervalTicks",100,20,1200);
        ROYAL_REPAIR=b.defineInRange("durabilityPerPulse",1,1,10);
        ROYAL_EXHAUSTION=b.comment("Food exhaustion charged only when durability is actually restored.").defineInRange("exhaustionPerPulse",0.1,0.0,4.0);b.pop();
        SPEC=b.build();
    }
    private static int value(ModConfigSpec.IntValue v){return SPEC.isLoaded()?v.get():v.getDefault();}
    private static double value(ModConfigSpec.DoubleValue v){return SPEC.isLoaded()?v.get():v.getDefault();}
    public static int waxMax(){return value(WAX_MAX);}
    public static int honeyMax(){return value(HONEY_MAX);}
    public static double saving(){return value(WAX_SAVE);}
    public static int duration(){return value(DURATION);}
    public static int cooldown(){return value(COOLDOWN);}
    public static boolean pvp(){return SPEC.isLoaded()?PVP.get():PVP.getDefault();}
    public static int propolisMax(){return value(PROPOLIS_MAX);}
    public static double propolisSaving(){return value(PROPOLIS_SAVE);}
    public static int royalMax(){return value(ROYAL_MAX);}
    public static int royalInterval(){return value(ROYAL_INTERVAL);}
    public static int royalRepair(){return value(ROYAL_REPAIR);}
    public static double royalExhaustion(){return value(ROYAL_EXHAUSTION);}
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("wt_beeblock_workshop",path);}
    private static java.util.function.Supplier<Ingredient> ingredient(String tag){return ()->Ingredient.of(TagKey.create(Registries.ITEM,id(tag)));}
    private static java.util.function.Function<ToolType,ResourceLocation> art(String style){return t->id("item/modifier_layers/"+t.id()+"_"+style);}
    public BeeWorkshop(ModContainer mod){
        mod.registerConfig(net.neoforged.fml.config.ModConfig.Type.SERVER,SPEC);
        AddonModifiers.register(new AddonModifier(id("waxed"),Modifier.Slot.UPGRADE,BeeWorkshop::waxMax,8,ingredient("wax"),t->true,
            ()->Component.translatable("modifier.wt_beeblock_workshop.waxed.desc",net.wtworkshop.util.Text.number(saving()*100)),ChatFormatting.YELLOW,Set.of(),BeeWorkshop::saving,art("waxed")));
        AddonModifiers.register(new AddonModifier(id("honeybound"),Modifier.Slot.ABILITY,BeeWorkshop::honeyMax,8,ingredient("honey"),t->t==ToolType.SWORD||t==ToolType.AXE||t==ToolType.BROAD_AXE,
            ()->Component.translatable("modifier.wt_beeblock_workshop.honeybound.desc",net.wtworkshop.util.Text.number(duration()/20.0)),ChatFormatting.GOLD,Set.of(),()->0,art("honeybound")));
        AddonModifiers.register(new AddonModifier(id("propolis_seal"),Modifier.Slot.UPGRADE,BeeWorkshop::propolisMax,8,ingredient("propolis"),t->true,
            ()->Component.translatable("modifier.wt_beeblock_workshop.propolis_seal.desc",net.wtworkshop.util.Text.number(propolisSaving()*100)),ChatFormatting.GOLD,Set.of(),BeeWorkshop::propolisSaving,art("propolis_seal")));
        AddonModifiers.register(new AddonModifier(id("royal_renewal"),Modifier.Slot.ABILITY,BeeWorkshop::royalMax,4,ingredient("royal_jelly"),t->true,
            ()->Component.translatable("modifier.wt_beeblock_workshop.royal_renewal.desc",royalRepair(),net.wtworkshop.util.Text.number(royalInterval()/20.0),net.wtworkshop.util.Text.number(royalExhaustion())),ChatFormatting.LIGHT_PURPLE,Set.of(),()->0,art("royal_renewal")));
    }
}
