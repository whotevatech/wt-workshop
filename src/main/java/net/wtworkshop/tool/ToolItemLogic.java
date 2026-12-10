package net.wtworkshop.tool;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Unit;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.wtworkshop.WorkshopConfig;
import net.wtworkshop.material.PartRole;
import net.wtworkshop.material.ToolMaterial;
import net.wtworkshop.material.Trait;
import net.wtworkshop.part.PartItem;
import net.wtworkshop.util.Text;
import org.jetbrains.annotations.Nullable;

/**
 * Behaviour shared by every modular tool item, whatever vanilla class it extends ({@link WorkshopTool},
 * {@link WorkshopBow}, {@link WorkshopCrossbow}). Each item class delegates to these.
 */
public final class ToolItemLogic {
   /** Enchantments the tools report from their modifiers, so vanilla mechanics pick them up. */
   private static final List<ResourceKey<Enchantment>> VIRTUAL = List.of(
      Enchantments.FORTUNE, Enchantments.LOOTING, Enchantments.SILK_TOUCH, Enchantments.FIRE_ASPECT, Enchantments.KNOCKBACK,
      Enchantments.FLAME, Enchantments.PUNCH, Enchantments.INFINITY, Enchantments.MULTISHOT, Enchantments.PIERCING, Enchantments.QUICK_CHARGE
   );

   private ToolItemLogic() {
   }

   public static int maxDamage(ItemStack stack) {
      ToolStats s = WorkshopTool.stats(stack);
      return s == null ? 1 : s.durability();
   }

   /** Applies saving chances and never lets a modular tool break: it stops at 1 durability ("worn"). */
   public static int damageItem(ToolType type, ItemStack stack, int amount, @Nullable LivingEntity entity) {
      ToolData d = WorkshopTool.data(stack);
      if (d == null) {
         return 0;
      }

      if (entity != null && amount > 0) {
         float spare = ToolStats.of(type, d).spareChance(d);
         int kept = 0;
         for (int i = 0; i < amount; i++) {
            if (entity.getRandom().nextFloat() < spare) {
               kept++;
            }
         }

         amount -= kept;
      }

      return Math.max(0, Math.min(amount, stack.getMaxDamage() - 1 - stack.getDamageValue()));
   }

   private static int virtualLevel(ToolType type, ToolData d, ResourceKey<Enchantment> key) {
      boolean ranged = type.isRanged();
      if (key == Enchantments.FORTUNE) {
         return type.isMelee() || ranged ? 0 : d.modifierLevel(Modifier.LUCK);
      } else if (key == Enchantments.LOOTING) {
         return d.modifierLevel(Modifier.LUCK);
      } else if (key == Enchantments.SILK_TOUCH) {
         return d.modifierLevel(Modifier.SILKY);
      } else if (key == Enchantments.FIRE_ASPECT) {
         return ranged ? 0 : d.modifierLevel(Modifier.FIERY);
      } else if (key == Enchantments.KNOCKBACK) {
         return ranged ? 0 : d.modifierLevel(Modifier.KNOCKBACK);
      } else if (key == Enchantments.FLAME) {
         return ranged ? Math.min(1, d.modifierLevel(Modifier.FIERY)) : 0;
      } else if (key == Enchantments.PUNCH) {
         return ranged ? d.modifierLevel(Modifier.KNOCKBACK) : 0;
      } else if (key == Enchantments.INFINITY) {
         return type == ToolType.BOW ? d.modifierLevel(Modifier.INFINITY) : 0;
      } else if (key == Enchantments.MULTISHOT) {
         return type == ToolType.CROSSBOW ? d.modifierLevel(Modifier.MULTISHOT) : 0;
      } else if (key == Enchantments.PIERCING) {
         return type == ToolType.CROSSBOW ? d.modifierLevel(Modifier.PIERCING) : 0;
      } else if (key == Enchantments.QUICK_CHARGE) {
         // Crossbows charge faster with Haste: levels 1-5 give Quick Charge I, I, II, II, III.
         return type == ToolType.CROSSBOW ? Math.min(3, (d.modifierLevel(Modifier.HASTE) + 1) / 2) : 0;
      } else {
         return 0;
      }
   }

   public static int enchantmentLevel(ToolType type, ItemStack stack, Holder<Enchantment> enchantment) {
      ToolData d = WorkshopTool.data(stack);
      if (d == null || !WorkshopTool.usable(stack)) {
         return 0;
      }

      for (ResourceKey<Enchantment> key : VIRTUAL) {
         if (enchantment.is(key)) {
            return virtualLevel(type, d, key);
         }
      }

      return 0;
   }

   public static ItemEnchantments allEnchantments(ToolType type, ItemStack stack, RegistryLookup<Enchantment> lookup) {
      ToolData d = WorkshopTool.data(stack);
      if (d == null || !WorkshopTool.usable(stack)) {
         return ItemEnchantments.EMPTY;
      }

      ItemEnchantments.Mutable out = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
      for (ResourceKey<Enchantment> key : VIRTUAL) {
         int level = virtualLevel(type, d, key);
         if (level > 0) {
            lookup.get(key).ifPresent(h -> out.set(h, level));
         }
      }

      return out.toImmutable();
   }

   /** False when fire would hurt a fireproof tool; null means "use the item's normal rule". */
   public static boolean fireproofAgainst(ToolType type, ItemStack stack, DamageSource source) {
      ToolData d = WorkshopTool.data(stack);
      return d != null && source.is(DamageTypeTags.IS_FIRE) && ToolStats.of(type, d).fireproof(d);
   }

   /** Keeps the fire-resistant component in sync and runs Ecological self-repair. Server side only. */
   public static void inventoryTick(ItemStack stack, Level level, int slot) {
      ToolStats s = WorkshopTool.stats(stack);
      ToolData d = WorkshopTool.data(stack);
      boolean fireproof = s != null && s.fireproof(d);
      if (fireproof != stack.has(DataComponents.FIRE_RESISTANT)) {
         if (fireproof) {
            stack.set(DataComponents.FIRE_RESISTANT, Unit.INSTANCE);
         } else {
            stack.remove(DataComponents.FIRE_RESISTANT);
         }
      }

      if (s != null
         && s.trait(Trait.ECOLOGICAL) > 0
         && stack.isDamaged()
         && level.getGameTime() % 200L == (long)slot * 7L % 200L
         && level.random.nextInt(3) < s.trait(Trait.ECOLOGICAL)) {
         stack.setDamageValue(stack.getDamageValue() - 1);
      }
   }

   public static Component name(ItemStack stack, Component baseName) {
      ToolData d = WorkshopTool.data(stack);
      ToolMaterial head = d == null ? null : d.material(PartRole.HEAD);
      return head == null ? baseName : Component.translatable("item.wt_workshop.tool_with_material", head.displayName(), baseName);
   }

   public static void hoverText(ToolType type, ItemStack stack, List<Component> lines) {
      ToolData d = WorkshopTool.data(stack);
      if (d == null) {
         lines.add(Component.translatable("tooltip.wt_workshop.tool.unassembled").withStyle(ChatFormatting.GRAY));
         return;
      }

      ToolStats s = ToolStats.of(type, d);
      if (!WorkshopTool.usable(stack)) {
         lines.add(Component.translatable("tooltip.wt_workshop.tool.worn").withStyle(ChatFormatting.RED));
      }

      int maxLevel = WorkshopConfig.maxLevel();
      Component xp = d.level() >= maxLevel
         ? Component.translatable("tooltip.wt_workshop.tool.max_level")
         : Component.literal(d.xp() + " / " + ToolLeveling.xpNeeded(d.level()));
      lines.add(Component.translatable("tooltip.wt_workshop.tool.level", d.level(), xp).withStyle(ChatFormatting.AQUA));
      lines.add(Text.stat("durability", stack.getMaxDamage() - stack.getDamageValue() + " / " + stack.getMaxDamage()));
      if (type.isRanged()) {
         lines.add(Text.stat(type == ToolType.CROSSBOW ? "charge_time" : "draw_time", Text.number(s.drawTicks() / 20.0) + "s"));
         lines.add(Text.stat("projectile_speed", Text.number(s.velocity())));
         lines.add(Text.stat("projectile_damage", Text.multiplier(s.power())));
      } else {
         if (type != ToolType.SWORD) {
            lines.add(Text.stat("mining_speed", Text.number(s.speed())));
         }

         lines.add(Text.stat("tier", PartItem.tierName(s.tier())));
      }

      lines.add(
         Component.translatable("tooltip.wt_workshop.tool.slots", s.freeUpgrades(), s.upgradeSlots(), s.freeAbilities(), s.abilitySlots())
            .withStyle(ChatFormatting.GOLD)
      );
      lines.add(Component.translatable("tooltip.wt_workshop.expansion_count", d.expansionTier()).withStyle(ChatFormatting.GOLD));
      boolean details = Text.shiftDown();
      for (Modifier m : Modifier.values()) {
         int level = d.modifierLevel(m);
         int progress = d.progressOf(m);
         if (level > 0) {
            lines.add(m.displayName(level));
            if (details) {
               lines.add(Text.indent(m.description(type)));
            }
         }

         if (progress > 0) {
            lines.add(
               Component.translatable("tooltip.wt_workshop.tool.progress", m.displayName(level + 1), progress, m.perLevel).withStyle(ChatFormatting.DARK_GRAY)
            );
         }
      }

      lines.addAll(net.wtworkshop.api.AddonModifiers.tooltip(d, details));
      s.traits().forEach((t, l) -> {
         lines.add(t.displayName(l));
         if (details) {
            lines.add(Text.indent(t.description()));
         }
      });
      if (details) {
         for (PartRole role : PartRole.values()) {
            ToolMaterial m = d.material(role);
            if (m != null) {
               lines.add(
                  Component.translatable("tooltip.wt_workshop.tool.part", type.parts().get(role.ordinal()).displayName(), m.displayName())
                     .withStyle(ChatFormatting.DARK_GRAY)
               );
            }
         }
      } else {
         lines.add(Text.holdShift());
      }
   }
}
