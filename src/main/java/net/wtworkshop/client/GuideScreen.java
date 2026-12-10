package net.wtworkshop.client;

import java.util.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.wtworkshop.material.*;
import net.wtworkshop.tool.*;

/** Self-contained manual: no external book mod or network download required. */
public final class GuideScreen extends Screen {
    private final Screen parent;
    private int topic,page,x,y;
    private Button previous,next;
    private List<Leaf> leaves=List.of();
    private static final String[] TOPICS={"start","materials","modifiers","leveling","care","ranged","bee"};
    private record Leaf(Component title,List<FormattedCharSequence> lines){}
    public GuideScreen(Screen parent){super(Component.translatable("item.wt_workshop.workshop_guide"));this.parent=parent;}
    @Override protected void init(){
        x=(width-390)/2;y=(height-300)/2;
        for(int i=0;i<TOPICS.length;i++){
            final int index=i;
            addRenderableWidget(Button.builder(Component.translatable("guide.wt_workshop.topic."+TOPICS[i]),b->{topic=index;page=0;rebuild();})
                .bounds(x+9,y+36+i*25,104,20).build());
        }
        previous=addRenderableWidget(Button.builder(Component.literal("<"),b->{page--;refresh();}).bounds(x+123,y+270,28,20).build());
        next=addRenderableWidget(Button.builder(Component.literal(">"),b->{page++;refresh();}).bounds(x+258,y+270,28,20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"),b->onClose()).bounds(x+297,y+270,82,20).build());
        rebuild();
    }
    private void add(Component title,Component body){
        var wrapped=font.split(Component.literal(body.getString()),250);
        if(wrapped.isEmpty())wrapped=List.of(FormattedCharSequence.EMPTY);
        for(int start=0;start<wrapped.size();start+=20)
            leaves.add(new Leaf(title,List.copyOf(wrapped.subList(start,Math.min(wrapped.size(),start+20)))));
    }
    private void rebuild(){
        leaves=new ArrayList<>();
        switch(topic){
            case 1 -> {
                add(Component.translatable("guide.wt_workshop.topic.materials"),Component.translatable("guide.wt_workshop.materials"));
                for(var m:Materials.all()){
                    var body=Component.empty();
                    for(var role:PartRole.values())if(m.supports(role)){
                        body.append(Component.translatable("role.wt_workshop."+role.name().toLowerCase(Locale.ROOT))).append(": ");
                        var traits=m.traits(role);
                        if(traits.isEmpty())body.append(Component.translatable("guide.wt_workshop.no_trait"));
                        for(var entry:traits.entrySet())body.append(entry.getKey().displayName(entry.getValue())).append("\n").append(entry.getKey().description());
                        body.append("\n\n");
                    }
                    add(m.displayName(),body);
                }
            }
            case 2 -> {
                add(Component.translatable("guide.wt_workshop.topic.modifiers"),Component.translatable("guide.wt_workshop.modifiers"));
                for(var m:Modifier.values())add(m.displayName(1),Component.translatable("guide.wt_workshop.modifier_entry",
                    Component.translatable("stat.wt_workshop."+ (m.slot==Modifier.Slot.UPGRADE?"upgrades":"abilities")),m.perLevel,m.maximumLevel()).append("\n\n").append(m.description()).append(m.description(net.wtworkshop.tool.ToolType.BOW).getString().equals(m.description().getString())?Component.empty():Component.literal("\n").append(m.description(net.wtworkshop.tool.ToolType.BOW))));
            }
            case 6 -> {
                if(net.wtworkshop.api.AddonModifiers.values().isEmpty())add(Component.translatable("guide.wt_workshop.topic.bee"),Component.translatable("guide.wt_workshop.no_addon"));
                else for(var m:net.wtworkshop.api.AddonModifiers.values())add(m.displayName(1),
                    Component.translatable("guide.wt_workshop.modifier_entry",Component.translatable("stat.wt_workshop."+(m.slot()==Modifier.Slot.UPGRADE?"upgrades":"abilities")),m.pointsPerLevel(),m.maxLevel())
                    .append("\n\n").append(m.description().get()));
            }
            default -> add(Component.translatable("guide.wt_workshop.topic."+TOPICS[topic]),Component.translatable("guide.wt_workshop."+TOPICS[topic]));
        }
        if(leaves.isEmpty())add(title,Component.translatable("guide.wt_workshop.no_addon"));
        page=Math.min(page,leaves.size()-1);refresh();
    }
    private void refresh(){page=Math.max(0,Math.min(page,leaves.size()-1));previous.active=page>0;next.active=page<leaves.size()-1;}
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        g.fill(0,0,width,height,0x88000000);Gui.frame(g,x,y,390,300);
        Gui.text(g,font,title,x+14,y+10,Gui.INK);
        Gui.box(g,x+119,y+30,263,234,Gui.PANEL,Gui.PANEL_LINE);
        var leaf=leaves.get(page);
        Gui.text(g,font,font.plainSubstrByWidth(leaf.title.getString(),248),x+126,y+39,Gui.ACCENT);
        int ty=y+56;for(var line:leaf.lines){g.drawString(font,line,x+126,ty,Gui.INK,false);ty+=10;}
        g.drawString(font,(page+1)+" / "+leaves.size(),x+188,y+277,Gui.INK,false);
        super.render(g,mx,my,partial);
    }
    @Override public void renderBackground(GuiGraphics g,int mx,int my,float partial) {}
    private boolean parentValid(){return !(parent instanceof StationScreen station) || minecraft.player!=null && minecraft.player.containerMenu==station.getMenu();}
    @Override public void tick(){super.tick();if(!parentValid())minecraft.setScreen(null);}
    @Override public void onClose(){minecraft.setScreen(parentValid()?parent:null);}
    @Override public boolean isPauseScreen(){return false;}
}
