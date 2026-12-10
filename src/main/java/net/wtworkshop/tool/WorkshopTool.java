package net.wtworkshop.tool;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments.Mutable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbility;
import net.wtworkshop.Registration;
import net.wtworkshop.WorkshopConfig;
import net.wtworkshop.material.PartRole;
import net.wtworkshop.material.ToolMaterial;
import net.wtworkshop.material.Trait;
import net.wtworkshop.part.PartItem;
import net.wtworkshop.util.Text;
import org.jetbrains.annotations.Nullable;

public class WorkshopTool extends Item implements ModularTool {
   public final ToolType type;

   public WorkshopTool(ToolType type) {
      super(new Properties().durability(1));
      this.type = type;
   }

   public static ItemStack create(ToolType type, ToolData data) {
      ItemStack stack = new ItemStack(Registration.TOOLS.get(type).get());
      stack.set(Registration.TOOL_DATA.get(), data);
      return stack;
   }

   @Nullable
   public static ToolData data(ItemStack stack) {
      ToolData d = (ToolData)stack.get(Registration.TOOL_DATA.get());
      return d != null && d.valid() ? d : null;
   }

   @Nullable
   public static ToolStats stats(ItemStack stack) {
      ToolData d = data(stack);
      return d != null && stack.getItem() instanceof ModularTool tool ? ToolStats.of(tool.toolType(), d) : null;
   }

   public static boolean usable(ItemStack stack) {
      return data(stack) != null && stack.getDamageValue() < stack.getMaxDamage() - 1;
   }

   public static void setDataKeepWear(ItemStack stack, ToolData data) {
      double worn = stack.getMaxDamage() > 0 ? (double)stack.getDamageValue() / (double)stack.getMaxDamage() : 0.0;
      stack.set(Registration.TOOL_DATA.get(), data);
      int max = stack.getMaxDamage();
      stack.setDamageValue(Math.min(max - 1, (int)Math.ceil(worn * (double)max)));
   }

   public int getMaxDamage(ItemStack stack) {
      return ToolItemLogic.maxDamage(stack);
   }

   public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, @Nullable T entity, Consumer<Item> onBroken) {
      return ToolItemLogic.damageItem(this.type, stack, amount, entity);
   }

   public boolean isRepairable(ItemStack stack) {
      return false;
   }

   public boolean isValidRepairItem(ItemStack stack, ItemStack ingredient) {
      return false;
   }

   private boolean effectiveOn(BlockState state) {
      return state.is(this.type.mineable) || this.type == ToolType.SWORD && state.is(Blocks.COBWEB);
   }

   public float getDestroySpeed(ItemStack stack, BlockState state) {
      ToolStats s = stats(stack);
      if (s == null || !usable(stack) || !this.effectiveOn(state)) {
         return 1.0F;
      } else if (state.is(s.tier().getIncorrectBlocksForDrops())) {
         return 1.0F;
      } else if (this.type == ToolType.SWORD) {
         return state.is(Blocks.COBWEB) ? 15.0F : 1.5F;
      } else {
         return Math.max(1.0F, s.speed());
      }
   }

   public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
      ToolStats s = stats(stack);
      return s != null && usable(stack) && this.effectiveOn(state) && !state.is(s.tier().getIncorrectBlocksForDrops());
   }

   public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
      if (!level.isClientSide && state.getDestroySpeed(level, pos) != 0.0F && data(stack) != null) {
         boolean correct = this.isCorrectToolForDrops(stack, state);
         stack.hurtAndBreak(this.type == ToolType.SWORD ? 2 : 1, miner, EquipmentSlot.MAINHAND);
         if (correct && miner instanceof Player player) {
            ToolLeveling.addXp(stack, player, 1);
            if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
               ToolEvents.afterBlockBreak(serverPlayer, pos, state);
            }
         }
      }

      return true;
   }

   public boolean canPerformAction(ItemStack stack, ItemAbility ability) {
      return usable(stack) && this.type.abilities.contains(ability);
   }

   public InteractionResult useOn(UseOnContext context) {
      if (!usable(context.getItemInHand())) {
         return InteractionResult.PASS;
      } else {
         return switch (this.type) {
            case AXE, BROAD_AXE -> Items.IRON_AXE.useOn(context);
            case SHOVEL, EXCAVATOR -> Items.IRON_SHOVEL.useOn(context);
            case HOE -> Items.IRON_HOE.useOn(context);
            default -> InteractionResult.PASS;
         };
      }
   }

   public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) {
      ToolStats s = stats(stack);
      if (s != null && usable(stack)) {
         float attack = s.attack();
         int jagged = s.trait(Trait.JAGGED);
         if (jagged > 0 && stack.getMaxDamage() > 0) {
            attack += (float)jagged * 1.5F * (float)stack.getDamageValue() / (float)stack.getMaxDamage();
         }

         return ItemAttributeModifiers.builder()
            .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, (double)attack, Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
            .add(
               Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, (double)s.attackSpeed(), Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND
            )
            .build();
      } else {
         return ItemAttributeModifiers.EMPTY;
      }
   }

   public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
      return true;
   }

   public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
      ToolStats s = stats(stack);
      if (s != null && !attacker.level().isClientSide) {
         boolean wasUsable = usable(stack);
         stack.hurtAndBreak(this.type.isMelee() ? 1 : 2, attacker, EquipmentSlot.MAINHAND);
         if (wasUsable) {
            if (s.trait(Trait.BLAZING) > 0) {
               target.igniteForSeconds((float)(3 * s.trait(Trait.BLAZING)));
            }

            if (this.type.isMelee() && attacker instanceof Player player) {
               ToolLeveling.addXp(stack, player, 1);
            }
         }
      }
   }

   public boolean canDisableShield(ItemStack stack, ItemStack shield, LivingEntity entity, LivingEntity attacker) {
      return (this.type == ToolType.AXE || this.type == ToolType.BROAD_AXE) && usable(stack);
   }

   public boolean isEnchantable(ItemStack stack) {
      return false;
   }

   public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
      return false;
   }

   public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
      return false;
   }

   public boolean isPrimaryItemFor(ItemStack stack, Holder<Enchantment> enchantment) {
      return false;
   }

   public int getEnchantmentLevel(ItemStack stack, Holder<Enchantment> enchantment) {
      return ToolItemLogic.enchantmentLevel(this.type, stack, enchantment);
   }

   public ItemEnchantments getAllEnchantments(ItemStack stack, RegistryLookup<Enchantment> lookup) {
      return ToolItemLogic.allEnchantments(this.type, stack, lookup);
   }

   public boolean canBeHurtBy(ItemStack stack, DamageSource source) {
      return !ToolItemLogic.fireproofAgainst(this.type, stack, source) && super.canBeHurtBy(stack, source);
   }

   public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
      return slotChanged || !oldStack.is(newStack.getItem());
   }

   public boolean shouldCauseBlockBreakReset(ItemStack oldStack, ItemStack newStack) {
      return !newStack.is(oldStack.getItem());
   }

   public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
      if (!level.isClientSide) {
         if (!stack.has(Registration.TOOL_DATA.get())) {
            this.migrateLegacy(stack);
         } else {
            ToolItemLogic.inventoryTick(stack, level, slot);
         }
      }
   }

   public void migrateLegacy(ItemStack stack) {
      CustomData custom = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
      if (custom != null) {
         CompoundTag t = custom.copyTag();
         if (t.getBoolean("assembled")) {
            int oldMax = stack.has(DataComponents.MAX_DAMAGE) ? Math.max(1, stack.getOrDefault(DataComponents.MAX_DAMAGE, 1)) : 1;
            double worn = (double)stack.getOrDefault(DataComponents.DAMAGE, 0) / oldMax;
            ToolData d = ToolData.of(t.getString("head"), t.getString("handle"), t.getString("binding"));

            for (int i = 0; i < Math.min(5, t.getInt("redstone")); i++) {
               d = d.withModifierAdded(Modifier.HASTE);
            }

            if (t.getInt("diamond") > 0) {
               d = d.withModifierAdded(Modifier.DIAMOND);
            }

            for (int i = 0; i < Math.min(3, t.getInt("lapis")); i++) {
               d = d.withModifierAdded(Modifier.LUCK);
            }

            if (t.getInt("silk") > 0) {
               d = d.withModifierAdded(Modifier.SILKY);
            }

            d = d.withXp(t.getInt("level"), t.getLong("xp"));

            for (String key : List.of("assembled", "head", "handle", "binding", "redstone", "diamond", "lapis", "silk", "level", "xp")) {
               t.remove(key);
            }

            if (t.isEmpty()) {
               stack.remove(DataComponents.CUSTOM_DATA);
            } else {
               stack.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
            }

            stack.remove(DataComponents.ENCHANTMENTS);
            stack.remove(DataComponents.MAX_DAMAGE);
            stack.set(Registration.TOOL_DATA.get(), d);
            int max = stack.getMaxDamage();
            stack.setDamageValue(Math.min(max - 1, (int)Math.ceil(worn * (double)max)));
         }
      }
   }

   public Component getName(ItemStack stack) {
      return ToolItemLogic.name(stack, super.getName(stack));
   }

   public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
      ToolItemLogic.hoverText(this.type, stack, lines);
   }

   @Override
   public ToolType toolType() {
      return this.type;
   }
}
