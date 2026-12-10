package net.wtworkshop.beeblock;

import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.wtworkshop.tool.WorkshopTool;

@EventBusSubscriber(modid="wt_beeblock_workshop")
public final class RoyalRenewalEvents {
    private static final String LAST="wt_beeblock_workshop_royal_tick";
    @SubscribeEvent public static void tick(PlayerTickEvent.Post event){
        if(event.getEntity() instanceof ServerPlayer player) repairHeld(player);
    }
    public static boolean repairHeld(ServerPlayer player){
        if(BeeWorkshop.royalMax()==0 || player.isSpectator() || player.getAbilities().instabuild || player.getFoodData().getFoodLevel()<18)return false;
        long now=player.level().getGameTime();
        var tag=player.getPersistentData();
        if(tag.contains(LAST)){
            long last=tag.getLong(LAST);
            if(now<last){tag.putLong(LAST,now);return false;}
            if(now-last<BeeWorkshop.royalInterval())return false;
        }
        for(var stack:List.of(player.getMainHandItem(),player.getOffhandItem())){
            var data=WorkshopTool.data(stack);
            if(!(stack.getItem() instanceof net.wtworkshop.tool.WorkshopTool) || data==null || !stack.isDamaged() || data.modifierLevel(BeeWorkshop.ROYAL)==0)continue;
            int repaired=Math.min(stack.getDamageValue(),BeeWorkshop.royalRepair());
            stack.setDamageValue(stack.getDamageValue()-repaired);
            player.causeFoodExhaustion((float)BeeWorkshop.royalExhaustion());
            tag.putLong(LAST,now);
            return true;
        }
        return false;
    }
}
