package net.wtworkshop.gametest;

import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.wtworkshop.Registration;
import net.wtworkshop.client.*;
import net.wtworkshop.material.*;
import net.wtworkshop.part.*;
import net.wtworkshop.station.*;
import net.wtworkshop.tool.*;

/** Real station/menu/network checks and screenshots; never in public JARs. */
@EventBusSubscriber(modid="wt_workshop",value=Dist.CLIENT)
public final class ExpansionCapture {
    private static boolean opened,named;
    private static int phase,frames,waits;
    private static StationScreen station;
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        if(!System.getProperty("wt_workshop.previewMode","").equals("expansion"))return;
        String target=System.getProperty("wt_workshop.capture","");
        var mc=Minecraft.getInstance();
        if(target.isEmpty()||mc.player==null||mc.level==null||mc.getSingleplayerServer()==null)return;
        try {
            if(!opened){
                opened=true;mc.options.hideGui=false;
                mc.getSingleplayerServer().execute(()->{
                    var level=mc.getSingleplayerServer().overworld();
                    var p=mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                    var pos=new BlockPos(0,-59,0);
                    level.setBlockAndUpdate(pos,Registration.TOOL_STATION.get().defaultBlockState());
                    p.connection.teleport(.5,-58,2.5,180,0);
                    p.openMenu(new SimpleMenuProvider((id,inv,player)->new StationMenu(id,inv,ContainerLevelAccess.create(level,pos)),Component.translatable("block.wt_workshop.tool_station")));
                    var menu=(StationMenu)p.containerMenu;
                    menu.getSlot(4).set(WorkshopTool.create(ToolType.PICKAXE,ToolData.of("iron","wood","string").withXp(5,12).withModifierAdded(Modifier.HASTE)));
                });return;
            }
            if(!named){
                if(!(mc.screen instanceof StationScreen screen)||!(mc.player.containerMenu instanceof StationMenu menu)||WorkshopTool.data(menu.tool())==null){if(++waits>400)throw new IllegalStateException("Station did not open");return;}
                station=screen;
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(new net.wtworkshop.network.RenameToolPayload(menu.containerId,"Hivebreaker"));
                named=true;return;
            }
            if(++frames<55)return;
            if(phase==0){
                if(!(mc.player.containerMenu instanceof StationMenu menu)||!menu.tool().getHoverName().getString().equals("Hivebreaker"))throw new IllegalStateException("Real rename payload did not persist");
                if(net.neoforged.fml.ModList.get().isLoaded("forestry")){
                    var registry=net.minecraft.core.registries.BuiltInRegistries.ITEM;
                    for(String id:new String[]{"forestry:propolis","forestry:royal_jelly"}){
                        var item=new ItemStack(registry.get(net.minecraft.resources.ResourceLocation.parse(id)));
                        if(item.isEmpty()||net.wtworkshop.api.AddonModifiers.forIngredient(item)==null)throw new IllegalStateException("Forestry ingredient tag missing: "+id);
                    }
                    org.slf4j.LoggerFactory.getLogger("WT Workshop").info("Verified live Forestry propolis and royal jelly tags");
                }
                org.slf4j.LoggerFactory.getLogger("WT Workshop").info("Verified real station rename payload and synchronized custom name");
            }
            try(var image=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
                image.writeToFile(Path.of(target.replace(".png","-"+phase+".png")));
            }
            frames=0;phase++;
            if(phase==1){
                mc.getSingleplayerServer().execute(()->{
                    var p=mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                    ((StationMenu)p.containerMenu).getSlot(2).set(PartItem.create(PartType.HANDLE,Materials.IRON));
                });
                for(var child:station.children())if(child instanceof Button b&&b.getMessage().getString().equals(Component.translatable("screen.wt_workshop.compare").getString()))b.onPress();
            }else if(phase==2){
                ClientHooks.openGuide(station);
            }else if(phase==3||phase==4){
                var screen=(GuideScreen)mc.screen;
                var topic=GuideScreen.class.getDeclaredField("topic");topic.setAccessible(true);topic.setInt(screen,phase==3?1:5);
                var page=GuideScreen.class.getDeclaredField("page");page.setAccessible(true);page.setInt(screen,0);
                var rebuild=GuideScreen.class.getDeclaredMethod("rebuild");rebuild.setAccessible(true);rebuild.invoke(screen);
                if(phase==4){page.setInt(screen,2);var refresh=GuideScreen.class.getDeclaredMethod("refresh");refresh.setAccessible(true);refresh.invoke(screen);}
            }else if(phase==5){
                mc.screen.onClose();
                if(mc.screen!=station||!(mc.player.containerMenu instanceof StationMenu))throw new IllegalStateException("Guide did not return to the active station");
                boolean retained=mc.getSingleplayerServer().submit(()->{
                    var p=mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                    return p.containerMenu instanceof StationMenu menu && menu.tool().getHoverName().getString().equals("Hivebreaker") && !menu.getSlot(2).getItem().isEmpty();
                }).join();
                if(!retained)throw new IllegalStateException("Guide lost authoritative station inputs");
                org.slf4j.LoggerFactory.getLogger("WT Workshop").info("Verified guide returns to active station with server inputs retained");
            }else mc.stop();
        } catch(Exception ex){throw new RuntimeException(ex);}
    }
}
