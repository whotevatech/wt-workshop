package net.wtworkshop.tool;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** A modular bow: limbs set power and draw weight, the grip and string tune the draw time. */
public class WorkshopBow extends BowItem implements ModularTool {
   public WorkshopBow() {
      super(new Item.Properties().durability(1));
   }

   @Override
   public ToolType toolType() {
      return ToolType.BOW;
   }

   /** Ticks to reach full draw for this bow (vanilla bows take 20). */
   public static float drawTicks(ItemStack stack) {
      ToolStats s = WorkshopTool.stats(stack);
      return s == null || s.drawTicks() <= 0 ? 20.0F : s.drawTicks();
   }

   /** 0..1 draw progress, as used by the bow's pull animation and its shot power. */
   public static float pull(ItemStack stack, int ticksUsed) {
      return BowItem.getPowerForTime(Math.round(ticksUsed * 20.0F / drawTicks(stack)));
   }

   @Override
   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      return WorkshopTool.usable(stack) ? super.use(level, player, hand) : InteractionResultHolder.fail(stack);
   }

   @Override
   public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
      if (!(entity instanceof Player player) || !WorkshopTool.usable(stack)) {
         return;
      }

      ItemStack ammo = player.getProjectile(stack);
      if (ammo.isEmpty()) {
         return;
      }

      int used = this.getUseDuration(stack, entity) - timeLeft;
      used = net.neoforged.neoforge.event.EventHooks.onArrowLoose(stack, level, player, used, true);
      if (used < 0) {
         return;
      }

      float f = pull(stack, used);
      if (f < 0.1F) {
         return;
      }

      ToolStats s = WorkshopTool.stats(stack);
      List<ItemStack> projectiles = draw(stack, ammo, player);
      if (level instanceof ServerLevel server && !projectiles.isEmpty()) {
         this.shoot(server, player, player.getUsedItemHand(), stack, projectiles, f * (s == null ? 3.0F : s.velocity()), 1.0F, f == 1.0F, null);
         if (f == 1.0F) {
            ToolLeveling.addXp(stack, player, 1);
         }
      }

      level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0F,
         1.0F / (level.getRandom().nextFloat() * 0.4F + 1.2F) + f * 0.5F);
      player.awardStat(Stats.ITEM_USED.get(this));
   }

   @Override
   protected Projectile createProjectile(Level level, LivingEntity shooter, ItemStack weapon, ItemStack ammo, boolean crit) {
      Projectile projectile = super.createProjectile(level, shooter, weapon, ammo, crit);
      ToolStats s = WorkshopTool.stats(weapon);
      if (projectile instanceof AbstractArrow arrow && s != null) {
         arrow.setBaseDamage(arrow.getBaseDamage() * s.power());
      }

      return projectile;
   }

   // ---- shared modular-tool behaviour ----

   @Override
   public int getMaxDamage(ItemStack stack) {
      return ToolItemLogic.maxDamage(stack);
   }

   @Override
   public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, @Nullable T entity, Consumer<Item> onBroken) {
      return ToolItemLogic.damageItem(this.toolType(), stack, amount, entity);
   }

   @Override
   public boolean isRepairable(ItemStack stack) {
      return false;
   }

   @Override
   public boolean isValidRepairItem(ItemStack stack, ItemStack ingredient) {
      return false;
   }

   @Override
   public boolean isEnchantable(ItemStack stack) {
      return false;
   }

   @Override
   public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
      return false;
   }

   @Override
   public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
      return false;
   }

   @Override
   public boolean isPrimaryItemFor(ItemStack stack, Holder<Enchantment> enchantment) {
      return false;
   }

   @Override
   public int getEnchantmentLevel(ItemStack stack, Holder<Enchantment> enchantment) {
      return ToolItemLogic.enchantmentLevel(this.toolType(), stack, enchantment);
   }

   @Override
   public ItemEnchantments getAllEnchantments(ItemStack stack, RegistryLookup<Enchantment> lookup) {
      return ToolItemLogic.allEnchantments(this.toolType(), stack, lookup);
   }

   @Override
   public boolean canBeHurtBy(ItemStack stack, DamageSource source) {
      return !ToolItemLogic.fireproofAgainst(this.toolType(), stack, source) && super.canBeHurtBy(stack, source);
   }

   @Override
   public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
      return slotChanged || !oldStack.is(newStack.getItem());
   }

   @Override
   public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
      if (!level.isClientSide && stack.has(net.wtworkshop.Registration.TOOL_DATA.get())) {
         ToolItemLogic.inventoryTick(stack, level, slot);
      }
   }

   @Override
   public Component getName(ItemStack stack) {
      return ToolItemLogic.name(stack, super.getName(stack));
   }

   @Override
   public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
      ToolItemLogic.hoverText(this.toolType(), stack, lines);
   }
}
