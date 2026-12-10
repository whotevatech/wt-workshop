package net.wtworkshop.station;

import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tiers;
import net.wtworkshop.material.*;
import net.wtworkshop.tool.*;
import net.wtworkshop.util.Text;

public final class StationComparison {
    private StationComparison(){}
    public static Component tier(ToolStats stats){
        String id=stats.tier() instanceof Tiers t?t.name().toLowerCase(Locale.ROOT):"custom";
        return Component.translatable("tier.wt_workshop."+id);
    }
    public static List<Component> lines(ItemStack before,ItemStack after){
        var b=WorkshopTool.data(before);var a=WorkshopTool.data(after);
        if(a==null) {after=before;a=b;}
        if(a==null)return List.of(Component.translatable("screen.wt_workshop.compare.hint"));
        var lines=new ArrayList<Component>();
        for(var role:PartRole.values()){
            var old=b==null?Component.literal("--"):b.material(role).displayName();
            lines.add(Component.translatable("screen.wt_workshop.compare.part",
                Component.translatable("role.wt_workshop."+role.name().toLowerCase(Locale.ROOT)),old,a.material(role).displayName()));
        }
        var bs=WorkshopTool.stats(before);var as=WorkshopTool.stats(after);
        lines.add(Component.translatable("screen.wt_workshop.compare.durability",bs==null?"--":remaining(before),remaining(after)));
        lines.add(Component.translatable("screen.wt_workshop.compare.speed",bs==null?"--":Text.number(bs.speed()),Text.number(as.speed())));
        lines.add(Component.translatable("screen.wt_workshop.compare.rate",bs==null?"--":Text.number(4+bs.attackSpeed()),Text.number(4+as.attackSpeed())));
        lines.add(Component.translatable("screen.wt_workshop.compare.attack",bs==null?"--":Text.number(bs.attack()+1),Text.number(as.attack()+1)));
        lines.add(Component.translatable("screen.wt_workshop.compare.tier",bs==null?Component.literal("--"):tier(bs),tier(as)));
        for(var trait:Trait.values()){
            int old=bs==null?0:bs.trait(trait),now=as.trait(trait);
            if(old!=now)lines.add(Component.translatable("screen.wt_workshop.compare.trait",Component.literal(trait.displayName(Math.max(old,now)).getString()),old,now).withStyle(now>old?net.minecraft.ChatFormatting.DARK_GREEN:net.minecraft.ChatFormatting.DARK_RED));
        }
        if(b!=null)lines.add(Component.translatable("screen.wt_workshop.compare.retained"));
        return List.copyOf(lines);
    }
    private static String remaining(ItemStack stack){return (stack.getMaxDamage()-stack.getDamageValue())+"/"+stack.getMaxDamage();}
}
