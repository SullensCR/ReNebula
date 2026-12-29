package zip.renebula.client.feature.dungeonutils.route;

import java.util.List;

public interface DungeonRouteSegmentProvider {
   List buildPathSegments();

   boolean isPathAvailable();
}
