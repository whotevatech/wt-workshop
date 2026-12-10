package net.wtworkshop.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.wtworkshop.station.StationLogic;
import net.wtworkshop.station.StationMenu;
import net.wtworkshop.tool.ToolData;
import net.wtworkshop.tool.ToolStats;
import net.wtworkshop.tool.WorkshopTool;
import net.wtworkshop.util.Text;

public class StationScreen extends AbstractContainerScreen<StationMenu> {
   private net.minecraft.client.gui.components.EditBox nameField;
   private net.minecraft.client.gui.components.Button renameButton;
   private ItemStack lastTool = ItemStack.EMPTY;
   private boolean comparison;

   public StationScreen(StationMenu menu, Inventory inventory, Component title) {
      super(menu, inventory, title);
      this.imageWidth = 402;
      this.imageHeight = 266;
      this.inventoryLabelY = 170;
   }

   @Override protected void init() {
      super.init();
      nameField = addRenderableWidget(new net.minecraft.client.gui.components.EditBox(font,leftPos+12,topPos+140,116,18,Component.translatable("screen.wt_workshop.rename")));
      nameField.setMaxLength(100);
      nameField.setHint(Component.translatable("screen.wt_workshop.rename.hint"));
      renameButton=addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Component.translatable("screen.wt_workshop.rename.apply"),b->rename()).bounds(leftPos+132,topPos+139,42,20).build());
      addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Component.translatable("screen.wt_workshop.compare"),b->{comparison=!comparison;}).bounds(leftPos+323,topPos+32,63,18).build());
      addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Component.translatable("screen.wt_workshop.guide"),b->ClientHooks.openGuide(this)).bounds(leftPos+318,topPos+240,68,20).build());
      lastTool=ItemStack.EMPTY;syncName();
   }
   private void rename() {
      if(renameButton.active)net.neoforged.neoforge.network.PacketDistributor.sendToServer(new net.wtworkshop.network.RenameToolPayload(menu.containerId,nameField.getValue()));
   }
   private void syncName(){
      ItemStack tool=menu.tool();
      if(!ItemStack.isSameItemSameComponents(lastTool,tool)) {
         var name=tool.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME);
         nameField.setValue(name==null?"":name.getString());lastTool=tool.copy();
      }
      boolean empty=true;for(int i=0;i<5;i++)if(i!=3&&!menu.inputList().get(i).isEmpty())empty=false;
      renameButton.active=WorkshopTool.data(tool)!=null&&empty;
      nameField.setEditable(renameButton.active);
   }
   @Override protected void containerTick(){super.containerTick();syncName();}
   @Override public boolean keyPressed(int key,int scan,int modifiers){
      if(nameField.isFocused()&&key!=256){if(key==257||key==335){rename();return true;}return nameField.keyPressed(key,scan,modifiers)||nameField.canConsumeInput();}
      return super.keyPressed(key,scan,modifiers);
   }

   protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
      int x = this.leftPos;
      int y = this.topPos;
      Gui.frame(g, x, y, this.imageWidth, this.imageHeight);
      Gui.box(g, x + 8, y + 28, 166, 136, -1384507, -6651554);
      Gui.box(g, x + 184, y + 28, 210, 232, -2109523, -6651554);

      for (Slot slot : ((StationMenu)this.menu).slots) {
         Gui.slot(g, x + slot.x, y + slot.y, slot.index == 0);
      }
   }

   protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
      Gui.text(g, this.font, Component.translatable("block.wt_workshop.tool_station").getString().toUpperCase(Locale.ROOT), 16, 10, -10338273);
      Gui.text(g, this.font, Component.translatable("screen.wt_workshop.station.subtitle"), 286, 10, -9412532);
      Gui.text(g, this.font, Component.translatable("screen.wt_workshop.slot.head"), 21, 38, -13161440);
      Gui.text(g, this.font, Component.translatable("screen.wt_workshop.slot.handle"), 68, 38, -13161440);
      Gui.text(g, this.font, Component.translatable("screen.wt_workshop.slot.binding"), 116, 38, -13161440);
      Gui.text(g, this.font, Component.translatable("screen.wt_workshop.station.refit"), 14, 75, -9412532);
      Gui.text(g, this.font, Component.translatable("screen.wt_workshop.slot.tool"), 23, 90, -13161440);
      Gui.text(g, this.font, Component.translatable("screen.wt_workshop.slot.material"), 64, 90, -13161440);
      Gui.text(g, this.font, Component.translatable("screen.wt_workshop.slot.result"), 138, 90, -10338273);
      Gui.text(g, this.font, ">", 116, 106, -10338273);
      Gui.text(g, this.font, this.playerInventoryTitle, 10, this.inventoryLabelY, -13161440);
      Gui.text(g,font,Component.translatable("screen.wt_workshop.rename"),12,128,Gui.MUTED);
      ItemStack before = ((StationMenu)this.menu).tool();
      ItemStack after = ((StationMenu)this.menu).preview();
      ItemStack shown = WorkshopTool.data(after) != null ? after : before;
      StationLogic.Outcome outcome = StationLogic.compute(((StationMenu)this.menu).inputList(), ((StationMenu)this.menu).player().level());
      int px = 192;
      if(comparison){
         Gui.text(g,font,Component.translatable("screen.wt_workshop.compare.title"),px,37,Gui.ACCENT);
         int cy=55;
         for(var line:net.wtworkshop.station.StationComparison.lines(before,after)){
            if(cy>199)break;cy=Gui.paragraph(g,font,line,px,cy,194,Gui.INK,212)+3;
         }
         Gui.text(g,font,Component.translatable("screen.wt_workshop.preview.hover"),px,216,Gui.MUTED);
         return;
      }
      Gui.text(g, this.font, Component.translatable("screen.wt_workshop.station.preview"), px, 37, -10338273);
      if (net.wtworkshop.tool.WorkshopArrowItem.data(after) != null) {
         var arrow = net.wtworkshop.tool.WorkshopArrowItem.stats(after);
         Gui.text(g, this.font, this.font.plainSubstrByWidth(after.getCount() + " × " + after.getHoverName().getString(), 194), px, 51, -13161440);
         int y = 68;
         for (var line : List.of(
               Component.translatable("stat.wt_workshop.arrow_damage").append(": " + Text.number(arrow.damage())),
               Component.translatable("stat.wt_workshop.arrow_speed").append(": ×" + Text.number(arrow.velocity())),
               Component.translatable("stat.wt_workshop.arrow_spread").append(": ×" + Text.number(arrow.spread())))) {
            Gui.text(g, this.font, line, px, y, -13161440);
            y += 11;
         }
         g.fill(px, y + 2, 394, y + 3, -11445673);
         Gui.paragraph(g, this.font, Component.translatable("screen.wt_workshop.station.arrow_tip"), px, y + 10, 194, -9412532, 210);
         return;
      }
      if (WorkshopTool.data(shown) == null) {
         Component hint = (outcome.message() != null ? outcome.message() : Component.translatable("screen.wt_workshop.station.hint"));
         int y = Gui.paragraph(g, this.font, hint, px, 55, 194, outcome.message() != null ? -6670292 : -9412532, 210);
         Gui.paragraph(g, this.font, Component.translatable("screen.wt_workshop.station.tip"), px, y + 10, 150, -9412532, 220);
      } else {
         Gui.text(g, this.font, this.font.plainSubstrByWidth(shown.getHoverName().getString(), 194), px, 51, -13161440);
         Gui.text(g, this.font, Component.translatable("screen.wt_workshop.now"), 300, 64, -9412532);
         Gui.text(g, this.font, Component.translatable("screen.wt_workshop.after"), 350, 64, -10338273);
         int y = 76;

         for (StationScreen.Row row : this.rows(before, after)) {
            Gui.text(g, this.font, row.label, px, y, -9412532);
            Gui.text(g, this.font, row.before, 300, y, -13161440);
            Gui.text(g, this.font, row.after, 350, y, row.changed ? -13995976 : -13161440);
            y += 11;
         }

         g.fill(px, y + 2, 394, y + 3, -11445673);
         y += 8;
         var details = net.wtworkshop.station.StationDetails.lines(((StationMenu)this.menu).inputList(),outcome);
         if(details.isEmpty()){
            ToolData data=WorkshopTool.data(shown);
            details=List.of(data.level()>=net.wtworkshop.WorkshopConfig.maxLevel()?Component.translatable("screen.wt_workshop.preview.maximum"):Component.translatable("screen.wt_workshop.preview.xp",data.xp(),net.wtworkshop.tool.ToolLeveling.xpNeeded(data.level())),Component.translatable("screen.wt_workshop.preview.insert"));
         }
         for(var line:details){if(y>202)break;y=Gui.paragraph(g,this.font,line,px,y,194,outcome.success()?-13995976:-9412532,202);y+=3;}
         Gui.text(g,this.font,Component.translatable("screen.wt_workshop.preview.hover"),px,216,-9412532);
      }
   }

   private List<StationScreen.Row> rows(ItemStack before, ItemStack after) {
      ToolStats b = WorkshopTool.stats(before);
      ToolStats a = WorkshopTool.stats(after);
      ToolData bd = WorkshopTool.data(before);
      ToolData ad = WorkshopTool.data(after);
      List<StationScreen.Row> rows = new ArrayList<>();
      rows.add(
         this.row(
            "durability",
            b == null ? "--" : before.getMaxDamage() - before.getDamageValue() + "",
            a == null ? "--" : after.getMaxDamage() - after.getDamageValue() + ""
         )
      );
      var type = after.getItem() instanceof net.wtworkshop.tool.ModularTool m ? m.toolType()
         : before.getItem() instanceof net.wtworkshop.tool.ModularTool m2 ? m2.toolType() : null;
      if (type != null && type.isRanged()) {
         rows.add(this.row(type == net.wtworkshop.tool.ToolType.CROSSBOW ? "charge_time" : "draw_time", b == null ? "--" : Text.number(b.drawTicks() / 20.0) + "s", a == null ? "--" : Text.number(a.drawTicks() / 20.0) + "s"));
         rows.add(this.row("projectile_speed", b == null ? "--" : Text.number(b.velocity()), a == null ? "--" : Text.number(a.velocity())));
         rows.add(this.row("projectile_damage", b == null ? "--" : "×" + Text.number(b.power()), a == null ? "--" : "×" + Text.number(a.power())));
      } else {
      rows.add(this.row("mining_speed", b == null ? "--" : Text.number((double)b.speed()), a == null ? "--" : Text.number((double)a.speed())));
      rows.add(this.row("attack", b == null ? "--" : Text.number((double)(b.attack() + 1.0F)), a == null ? "--" : Text.number((double)(a.attack() + 1.0F))));
      }
      rows.add(this.row("upgrades", b == null ? "--" : b.usedUpgrades() + "/" + b.upgradeSlots(), a == null ? "--" : a.usedUpgrades() + "/" + a.upgradeSlots()));
      rows.add(
         this.row("abilities", b == null ? "--" : b.usedAbilities() + "/" + b.abilitySlots(), a == null ? "--" : a.usedAbilities() + "/" + a.abilitySlots())
      );
      rows.add(this.row("level", bd == null ? "--" : Integer.toString(bd.level()), ad == null ? "--" : Integer.toString(ad.level())));
      return rows;
   }

   private StationScreen.Row row(String key, String before, String after) {
      return new StationScreen.Row(Component.translatable("stat.wt_workshop." + key), before, after, !after.equals("--") && !before.equals(after));
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
      super.render(g, mouseX, mouseY, partial);
      this.renderTooltip(g, mouseX, mouseY);
      if(mouseX>=leftPos+184&&mouseX<leftPos+394&&mouseY>=topPos+55&&mouseY<topPos+233){
         var outcome=StationLogic.compute(menu.inputList(),menu.player().level());var details=comparison?net.wtworkshop.station.StationComparison.lines(menu.tool(),menu.preview()):net.wtworkshop.station.StationDetails.lines(menu.inputList(),outcome);
         if(!details.isEmpty())g.renderComponentTooltip(font,details,mouseX,mouseY);
      }
   }

   private static record Row(Component label, String before, String after, boolean changed) {
   }
}
