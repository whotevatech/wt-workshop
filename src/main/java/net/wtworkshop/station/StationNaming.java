package net.wtworkshop.station;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.wtworkshop.tool.WorkshopTool;

/** Naming is cosmetic; do not rebuild or replace the tool's other components. */
public final class StationNaming {
    public static final int LIMIT = 50;
    private StationNaming() {}
    public static String clean(String input) {
        String plain = ChatFormatting.stripFormatting(input);
        if (plain == null) return "";
        int[] points = plain.codePoints().filter(c -> !Character.isISOControl(c) && c != 0xA7).limit(LIMIT).toArray();
        return new String(points, 0, points.length).strip();
    }
    public static boolean rename(ItemStack stack, String input) {
        if (!(stack.getItem() instanceof net.wtworkshop.tool.ModularTool) || WorkshopTool.data(stack) == null) return false;
        String name=clean(input);
        if (name.isEmpty()) stack.remove(DataComponents.CUSTOM_NAME);
        else stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return true;
    }
}
