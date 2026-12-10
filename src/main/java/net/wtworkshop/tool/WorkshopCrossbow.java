package net.wtworkshop.tool;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** A modular crossbow: the prod (limb) sets power and bolt speed; Haste charges it faster (as Quick Charge). */
public class WorkshopCrossbow extends CrossbowItem implements ModularTool {
   public WorkshopCrossbow() {
      super(new Item.Properties().durability(1));
   }

   @Override
   public ToolType toolType() {
      return ToolType.CROSSBOW;
   }

   @Override
   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      return WorkshopTool.usable(stack) ? super.use(level, player, hand) : InteractionResultHolder.fail(stack);
   }

   @Override
   public void performShooting(Level level, LivingEntity shooter, InteractionHand hand, ItemStack weapon, float velocity, float inaccuracy, @Nullable LivingEntity target) {
      ToolStats s = WorkshopTool.stats(weapon);
      // Vanilla fires arrows at 3.15; scale that by this crossbow's own bolt speed.
      float scaled = s == null ? velocity : velocity * s.velocity() / 3.15F;
      boolean loaded = isCharged(weapon);
      super.performShooting(level, shooter, hand, weapon, scaled, inaccuracy, target);
      if (loaded && !level.isClientSide && shooter instanceof Player player) {
         ToolLeveling.addXp(weapon, player, 1);
      }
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
      super.appendHoverText(stack, context, lines, flag);
      ToolItemLogic.hoverText(this.toolType(), stack, lines);
   }
}
