package net.wtworkshop.part;

import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.wtworkshop.material.PartRole;

public enum PartType {
   PICKAXE_HEAD(PartRole.HEAD, 3),
   AXE_HEAD(PartRole.HEAD, 3),
   SHOVEL_HEAD(PartRole.HEAD, 1),
   HOE_HEAD(PartRole.HEAD, 2),
   SWORD_BLADE(PartRole.HEAD, 2),
   HAMMER_HEAD(PartRole.HEAD, 8),
   EXCAVATOR_HEAD(PartRole.HEAD, 8),
   BROAD_AXE_HEAD(PartRole.HEAD, 8),
   HANDLE(PartRole.HANDLE, 1),
   TOUGH_HANDLE(PartRole.HANDLE, 3),
   BINDING(PartRole.BINDING, 1),
   GUARD(PartRole.BINDING, 1),
   TOUGH_BINDING(PartRole.BINDING, 3),
   BOW_LIMB(PartRole.HEAD, 3),
   BOWSTRING(PartRole.BINDING, 2),
   ARROW_HEAD(PartRole.HEAD, 1),
   ARROW_SHAFT(PartRole.HANDLE, 1),
   FLETCHING(PartRole.BINDING, 1);

   public final PartRole role;
   public final int cost;

   private PartType(PartRole role, int cost) {
      this.role = role;
      this.cost = cost;
   }

   /** Whether this part can be made from the material. Strings and fletchings only take suitable soft materials. */
   public boolean accepts(net.wtworkshop.material.ToolMaterial m) {
      if (m == null || !m.supports(this.role)) {
         return false;
      }

      return switch (this) {
         case BOWSTRING -> net.wtworkshop.material.Materials.BOWSTRING.contains(m.id());
         case FLETCHING -> net.wtworkshop.material.Materials.FLETCHING.contains(m.id());
         case BINDING, GUARD, TOUGH_BINDING -> !net.wtworkshop.material.Materials.FLETCHING_ONLY.contains(m.id());
         default -> true;
      };
   }

   /** Parts used for arrows rather than tools. */
   public boolean isArrowPart() {
      return this == ARROW_HEAD || this == ARROW_SHAFT || this == FLETCHING;
   }

   public String id() {
      return this.name().toLowerCase(Locale.ROOT);
   }

   public Component displayName() {
      return Component.translatable("item.wt_workshop." + this.id());
   }

   public int castAmount() {
      return this.cost * 90;
   }

   public static PartType byId(String id) {
      for (PartType t : values()) {
         if (t.id().equals(id)) {
            return t;
         }
      }

      return null;
   }
}
