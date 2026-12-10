package net.wtworkshop.station;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.BlockHitResult;

public class StationBlock extends Block {
   public StationBlock(Properties properties) {
      super(properties.noOcclusion());
   }


   private static final net.minecraft.world.phys.shapes.VoxelShape SHAPE = net.minecraft.world.phys.shapes.Shapes.or(
   Block.box(0,12,0,16,14,16),
   Block.box(1,0,1,4,12,4), Block.box(12,0,1,15,12,4),
   Block.box(1,0,12,4,12,15), Block.box(12,0,12,15,12,15),
   Block.box(2,10,2,14,12,4),Block.box(2,10,12,14,12,14),
   Block.box(2,10,2,4,12,14),Block.box(12,10,2,14,12,14),
   Block.box(2,3,2,14,4,4),Block.box(2,3,12,14,4,14),
   Block.box(8,14,3.5,14,16,9.5), // base plate + both jaws
   Block.box(5.25,14.875,3.5,9,15.625,9.5) // screw + T-handle
);
   @Override protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state,net.minecraft.world.level.BlockGetter level,BlockPos pos,net.minecraft.world.phys.shapes.CollisionContext context){return SHAPE;}

   protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
      if (!level.isClientSide) {
         player.openMenu(
            new SimpleMenuProvider(
               (id, inventory, p) -> new StationMenu(id, inventory, ContainerLevelAccess.create(level, pos)),
               Component.translatable("block.wt_workshop.tool_station")
            )
         );
      }

      return InteractionResult.sidedSuccess(level.isClientSide);
   }
}
