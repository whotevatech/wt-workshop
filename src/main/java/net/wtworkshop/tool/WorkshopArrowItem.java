package net.wtworkshop.tool;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.wtworkshop.Registration;
import net.wtworkshop.part.PartType;
import net.wtworkshop.util.Text;
import org.jetbrains.annotations.Nullable;

/** Modular arrows made at the Tool Station from an arrow head, shaft and fletching. Work in any bow or crossbow. */
public class WorkshopArrowItem extends ArrowItem {
   /** Arrows made per head + shaft + fletching. Matches vanilla's 4 arrows per flint, stick and feather. */
   public static final int PER_CRAFT = 4;

   public WorkshopArrowItem() {
      super(new Item.Properties());
   }

   public static ItemStack create(ArrowData data, int count) {
      ItemStack stack = new ItemStack(Registration.ARROW.get(), count);
      stack.set(Registration.ARROW_DATA.get(), data);
      return stack;
   }

   @Nullable
   public static ArrowData data(ItemStack stack) {
      ArrowData d = stack.get(Registration.ARROW_DATA.get());
      return d != null && d.valid() ? d : null;
   }

   public static ArrowData.Stats stats(ItemStack stack) {
      ArrowData d = data(stack);
      return d == null ? ArrowData.Stats.VANILLA : d.stats();
   }

   @Override
   public AbstractArrow createArrow(Level level, ItemStack ammo, LivingEntity shooter, @Nullable ItemStack weapon) {
      return new WorkshopArrow(level, shooter, ammo.copyWithCount(1), weapon);
   }

   @Override
   public Projectile asProjectile(Level level, Position pos, ItemStack stack, Direction direction) {
      WorkshopArrow arrow = new WorkshopArrow(level, pos.x(), pos.y(), pos.z(), stack.copyWithCount(1), null);
      arrow.pickup = AbstractArrow.Pickup.ALLOWED;
      return arrow;
   }

   @Override
   public Component getName(ItemStack stack) {
      ArrowData d = data(stack);
      return d == null ? super.getName(stack) : Component.translatable("item.wt_workshop.arrow_with_material", d.headMaterial().displayName());
   }

   @Override
   public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
      ArrowData d = data(stack);
      if (d == null) {
         lines.add(Component.translatable("tooltip.wt_workshop.tool.unassembled").withStyle(ChatFormatting.GRAY));
         return;
      }

      ArrowData.Stats s = d.stats();
      lines.add(Text.stat("arrow_damage", Text.number(s.damage())));
      lines.add(Text.stat("arrow_speed", Text.multiplier(s.velocity())));
      lines.add(Text.stat("arrow_spread", Text.multiplier(s.spread())));
      if (s.blazing()) {
         lines.add(Component.translatable("tooltip.wt_workshop.arrow.blazing").withStyle(ChatFormatting.GOLD));
      }

      if (Text.shiftDown()) {
         lines.add(Component.translatable("tooltip.wt_workshop.tool.part", PartType.ARROW_HEAD.displayName(), d.headMaterial().displayName()).withStyle(ChatFormatting.DARK_GRAY));
         lines.add(Component.translatable("tooltip.wt_workshop.tool.part", PartType.ARROW_SHAFT.displayName(), d.shaftMaterial().displayName()).withStyle(ChatFormatting.DARK_GRAY));
         lines.add(Component.translatable("tooltip.wt_workshop.tool.part", PartType.FLETCHING.displayName(), d.fletchingMaterial().displayName()).withStyle(ChatFormatting.DARK_GRAY));
      } else {
         lines.add(Text.holdShift());
      }
   }
}
