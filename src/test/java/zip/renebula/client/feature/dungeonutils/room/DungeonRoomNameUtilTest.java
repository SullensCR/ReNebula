package zip.renebula.client.feature.dungeonutils.room;

import kotlin.Pair;
import org.junit.jupiter.api.Test;
import zip.renebula.client.feature.dungeonutils.map.DungeonScannerFeature;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DungeonRoomNameUtilTest {
    @Test
    void verticalRoomKeepsItsColumnAndCentersBetweenRows() {
        RoomData data = RoomData.COMPANION.resolveUnknown(DungeonRoomCategory.NORMAL);
        DungeonRoomNameUtil room = new DungeonRoomNameUtil(4, 0, new DungeonRoom(4, 0, data));
        try {
            room.applyCountSecondary(4, 2, new DungeonRoom(4, 2, data));

            assertEquals(new Pair<>(4, 1), room.getPairPrimary());
        } finally {
            DungeonScannerFeature.CannotRenameState.INSTANCE.prunePrintDungeon(room);
        }
    }
}
