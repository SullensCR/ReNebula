package zip.renebula.client.util.pathfinding.grid;

public interface BlockPassabilityGrid {
   boolean isPassable(int idx, int index, int offset);
}
