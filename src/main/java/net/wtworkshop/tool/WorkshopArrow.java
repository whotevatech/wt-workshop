package net.wtworkshop.tool;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.wtworkshop.Registration;
import org.jetbrains.annotations.Nullable;

/** Fired modular arrow. Its stats come from the arrow stack it was made from (kept as the pickup item). */
public class WorkshopArrow extends AbstractArrow {
   public WorkshopArrow(EntityType<? extends WorkshopArrow> type, Level level) {
      super(type, level);
   }

   public WorkshopArrow(Level level, LivingEntity owner, ItemStack pickup, @Nullable ItemStack weapon) {
      super(Registration.ARROW_ENTITY.get(), owner, level, pickup, weapon);
      this.setBaseDamage(WorkshopArrowItem.stats(pickup).damage());
   }

   public WorkshopArrow(Level level, double x, double y, double z, ItemStack pickup, @Nullable ItemStack weapon) {
      super(Registration.ARROW_ENTITY.get(), x, y, z, level, pickup, weapon);
      this.setBaseDamage(WorkshopArrowItem.stats(pickup).damage());
   }

   private ArrowData.Stats arrowStats() {
      return WorkshopArrowItem.stats(this.getPickupItemStackOrigin());
   }

   @Override
   public void shoot(double x, double y, double z, float velocity, float inaccuracy) {
      ArrowData.Stats s = this.arrowStats();
      super.shoot(x, y, z, velocity * s.velocity(), inaccuracy * s.spread());
   }

   @Override
   protected void onHitEntity(EntityHitResult hit) {
      super.onHitEntity(hit);
      if (this.arrowStats().blazing() && !this.level().isClientSide && hit.getEntity() instanceof LivingEntity target) {
         target.igniteForSeconds(4.0F);
      }
   }

   @Override
   protected ItemStack getDefaultPickupItem() {
      return new ItemStack(Registration.ARROW.get());
   }
}
