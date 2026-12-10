package net.wtworkshop.client;

import net.minecraft.client.gui.screens.Screen;

public final class ClientHooks {
   private ClientHooks() {
   }

   public static void openGuide(Screen parent) { net.minecraft.client.Minecraft.getInstance().setScreen(new GuideScreen(parent)); }

   public static boolean shiftDown() {
      return Screen.hasShiftDown();
   }
}
