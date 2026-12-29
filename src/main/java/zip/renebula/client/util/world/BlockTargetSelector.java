package zip.renebula.client.util.world;

import net.minecraft.core.BlockPos;

public interface BlockTargetSelector {
   BlockPos selectBestTarget();

   BlockPos selectNextTarget(BlockPos pos);
}
