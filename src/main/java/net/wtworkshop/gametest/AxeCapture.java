package net.wtworkshop.gametest;

import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.wtworkshop.tool.*;

/** Development-only first-person axe orientation capture. Excluded from public JARs. */
@EventBusSubscriber(modid="wt_workshop", value=Dist.CLIENT)
public final class AxeCapture {
    private static int phase, frames;
    private static boolean opened;
    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        if (!System.getProperty("wt_workshop.previewMode", "").equals("axe")) return;
        String target=System.getProperty("wt_workshop.capture", "");
        var mc=Minecraft.getInstance();
        if(target.isEmpty() || mc.player==null || mc.level==null || mc.getSingleplayerServer()==null) return;
        if(!opened) { opened=true; equip(); }
        if(++frames<65) return;
        try(var image=Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            image.writeToFile(Path.of(target.replace(".png", "-"+phase+".png")));
        } catch(Exception ex) { throw new RuntimeException(ex); }
        frames=0;
        if(++phase==4) mc.stop(); else equip();
    }
    private static void equip() {
        var mc=Minecraft.getInstance(); mc.setScreen(null); mc.options.hideGui=false;
        var data=ToolData.of("iron", "wood", "string");
        if(phase>=2) data=data.withModifierAdded(Modifier.HASTE)
            .withModifierAdded("wt_beeblock_workshop:waxed").withAddonSlot("wt_beeblock_workshop:waxed",Modifier.Slot.UPGRADE)
            .withModifierAdded("wt_beeblock_workshop:honeybound").withAddonSlot("wt_beeblock_workshop:honeybound",Modifier.Slot.ABILITY);
        var tool=WorkshopTool.create(phase%2==0?ToolType.AXE:ToolType.BROAD_AXE,data);
        mc.getSingleplayerServer().execute(()->{
            var level=mc.getSingleplayerServer().overworld(); level.setDayTime(6000);
            var p=mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
            p.gameMode.changeGameModeForPlayer(net.minecraft.world.level.GameType.CREATIVE);
            p.getInventory().selected=0;
            p.setItemInHand(InteractionHand.MAIN_HAND,tool);
            p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);
            p.connection.teleport(0,-58,5,0,15);
        });
    }
}
