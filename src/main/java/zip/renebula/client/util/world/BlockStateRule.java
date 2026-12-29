package zip.renebula.client.util.world;

import net.minecraft.world.level.block.state.BlockState;

public interface BlockStateRule {
   boolean matchesState(BlockState blockState);
}
