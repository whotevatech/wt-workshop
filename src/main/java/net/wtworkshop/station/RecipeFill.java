package net.wtworkshop.station;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.wtworkshop.Registration;
import net.wtworkshop.builder.PartBuilderMenu;

/**
 * Server-side "fill this recipe" logic shared by the JEI and EMI transfer buttons.
 *
 * <p>Each {@link Entry} names one input slot of the open Tool Station or Part Builder, how many items it wants
 * and which items are acceptable. Filling first returns whatever is already in the input slots to the player's
 * inventory, then moves matching items out of the inventory. Items are only ever moved, never created.
 */
public final class RecipeFill {
   /** Upper bounds that keep a malicious or broken packet cheap to process. */
   public static final int MAX_ENTRIES = 5;
   public static final int MAX_OPTIONS = 128;

   private RecipeFill() {
   }

   /** One input slot to fill: {@code slot} is the index into the menu's input slots (station 0-4, builder 0-1). */
   public record Entry(int slot, int count, List<ItemStack> options) {
      public static final StreamCodec<RegistryFriendlyByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
         ByteBufCodecs.VAR_INT, Entry::slot,
         ByteBufCodecs.VAR_INT, Entry::count,
         ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_OPTIONS)), Entry::options,
         Entry::new
      );
   }

   /** Number of input slots for a supported menu, or 0 if the menu can't be filled. Inputs are menu slots 1..n. */
   public static int inputCount(AbstractContainerMenu menu) {
      if (menu instanceof StationMenu) {
         return StationLogic.SIZE;
      } else {
         return menu instanceof PartBuilderMenu ? 2 : 0;
      }
   }

   /** Whether {@code stack} satisfies {@code option}. Parts must match material; tools and other items match by item. */
   public static boolean matches(ItemStack option, ItemStack stack) {
      if (option.isEmpty() || stack.isEmpty() || !stack.is(option.getItem())) {
         return false;
      }

      String material = option.get(Registration.PART_MATERIAL.get());
      return material == null || material.equals(stack.get(Registration.PART_MATERIAL.get()));
   }

   private static boolean matchesAny(List<ItemStack> options, ItemStack stack) {
      for (ItemStack option : options) {
         if (matches(option, stack)) {
            return true;
         }
      }

      return false;
   }

   private static boolean valid(AbstractContainerMenu menu, List<Entry> entries) {
      int inputs = inputCount(menu);
      if (inputs == 0 || entries.isEmpty() || entries.size() > MAX_ENTRIES) {
         return false;
      }

      for (Entry e : entries) {
         if (e.slot() < 0 || e.slot() >= inputs || e.count() < 1 || e.count() > 64 || e.options().isEmpty() || e.options().size() > MAX_OPTIONS) {
            return false;
         }
      }

      return true;
   }

   /**
    * Indices of entries the player can't currently satisfy, counting both the inventory and what already sits in
    * the menu's input slots (those are returned before filling). Used by the viewers to grey out the button.
    */
   public static List<Integer> missing(Player player, AbstractContainerMenu menu, List<Entry> entries) {
      List<Integer> out = new ArrayList<>();
      if (!valid(menu, entries)) {
         for (int i = 0; i < entries.size(); i++) {
            out.add(i);
         }

         return out;
      }

      List<ItemStack> pool = new ArrayList<>();
      for (ItemStack s : player.getInventory().items) {
         if (!s.isEmpty()) {
            pool.add(s.copy());
         }
      }

      for (int i = 0; i < inputCount(menu); i++) {
         ItemStack s = menu.getSlot(1 + i).getItem();
         if (!s.isEmpty()) {
            pool.add(s.copy());
         }
      }

      for (int i = 0; i < entries.size(); i++) {
         Entry e = entries.get(i);
         int need = e.count();
         for (ItemStack s : pool) {
            if (need > 0 && matchesAny(e.options(), s)) {
               int take = Math.min(need, s.getCount());
               s.shrink(take);
               need -= take;
            }
         }

         if (need > 0) {
            out.add(i);
         }
      }

      return out;
   }

   /**
    * Fills the open menu. Returns true when every entry was satisfied. With {@code max} set, stackable inputs take as
    * many matching items as fit in the slot instead of just the recipe amount.
    */
   public static boolean fill(Player player, AbstractContainerMenu menu, List<Entry> entries, boolean max) {
      if (!valid(menu, entries)) {
         return false;
      }

      Inventory inventory = player.getInventory();
      // 1. Hand back whatever is in the inputs. Stop (without losing anything) if the inventory is full.
      for (int i = 0; i < inputCount(menu); i++) {
         Slot slot = menu.getSlot(1 + i);
         ItemStack current = slot.getItem();
         if (!current.isEmpty()) {
            ItemStack moving = current.copy();
            inventory.add(moving);
            slot.set(moving);
            if (!moving.isEmpty()) {
               menu.broadcastChanges();
               return false;
            }
         }
      }

      // 2. Pull matching items out of the main inventory (hotbar + storage, not armour or offhand).
      boolean complete = true;
      for (Entry e : entries) {
         Slot slot = menu.getSlot(1 + e.slot());
         ItemStack placed = ItemStack.EMPTY;
         int want = e.count();
         for (int i = 0; i < inventory.items.size() && (placed.isEmpty() || placed.getCount() < want); i++) {
            ItemStack source = inventory.items.get(i);
            if (!matchesAny(e.options(), source) || !slot.mayPlace(source)) {
               continue;
            }

            if (placed.isEmpty()) {
               int limit = slot.getMaxStackSize(source);
               want = Math.min(max ? limit : e.count(), limit);
               placed = source.split(Math.min(want, source.getCount()));
            } else if (ItemStack.isSameItemSameComponents(placed, source)) {
               int take = Math.min(want - placed.getCount(), source.getCount());
               source.shrink(take);
               placed.grow(take);
            }
         }

         if (!placed.isEmpty()) {
            slot.set(placed);
         }

         if (placed.getCount() < e.count()) {
            complete = false;
         }
      }

      menu.slotsChanged(menu.getSlot(1).container);
      menu.broadcastChanges();
      return complete;
   }
}
