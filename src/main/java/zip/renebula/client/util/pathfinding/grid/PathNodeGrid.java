package zip.renebula.client.util.pathfinding.grid;


public interface PathNodeGrid {
   PathBlockInfo getNodeState(int idx, int index, int offset);
}
