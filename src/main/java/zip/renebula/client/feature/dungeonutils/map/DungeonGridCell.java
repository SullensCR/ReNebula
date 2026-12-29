package zip.renebula.client.feature.dungeonutils.map;



import zip.renebula.client.feature.dungeonutils.room.DungeonRoomCheckmark;
public interface DungeonGridCell {
   DungeonRoomCheckmark getCheckmark();

   void setCheckmark(DungeonRoomCheckmark dungeonRoomCheckmark);

   int getGridZ();

   int getGridX();
}
