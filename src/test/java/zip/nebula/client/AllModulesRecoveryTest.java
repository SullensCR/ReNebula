package zip.nebula.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class AllModulesRecoveryTest {

    @Test
    void glacialCaveModuleAndFeatureFilesAreCompletelyRemoved() throws IOException {
        Path mainJava = Path.of("src/main/java");
        assertFalse(Files.exists(mainJava.resolve("zip/nebula/client/feature/glacialcave")));
        assertFalse(Files.exists(mainJava.resolve("zip/nebula/client/module/mining/GlacialCaveModule.java")));

        Pattern glacialRef = Pattern.compile("\\b(GlacialCaveModule|FrozenTreasureMacroFeature|FrozenTreasureEspFeature)\\b");
        try (Stream<Path> walk = Files.walk(mainJava)) {
            List<String> hits = walk
                .filter(p -> p.toString().endsWith(".java"))
                .filter(p -> {
                    try {
                        return glacialRef.matcher(Files.readString(p)).find();
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                })
                .map(Path::toString)
                .toList();
            assertTrue(hits.isEmpty(), "Stale Glacial Cave references found in: " + hits);
        }
    }

    @Test
    void noVineflowerThisSlotReuseCastBugsRemainInMainSources() throws IOException {
        Pattern breakAssign = Pattern.compile("(\\w+)\\s*=\\s*\\(([A-Z][A-Za-z0-9_.$]+)\\)\\s*(\\w+);\\s*\\n\\s*break\\s+label\\d+;");
        Path mainJava = Path.of("src/main/java");
        try (Stream<Path> walk = Files.walk(mainJava)) {
            List<String> offending = walk
                .filter(p -> p.toString().endsWith(".java"))
                .filter(p -> {
                    try {
                        String src = Files.readString(p);
                        var m = breakAssign.matcher(src);
                        while (m.find()) {
                            String var = m.group(1);
                            String after = src.substring(m.end(), Math.min(src.length(), m.end() + 600));
                            if (after.contains("Object ") && after.contains("= " + var + ";") && after.contains(var + " = this;")) {
                                return true;
                            }
                        }
                        return false;
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                })
                .map(Path::toString)
                .toList();
            assertTrue(offending.isEmpty(), "Found Vineflower this-slot-reuse cast bug in: " + offending);
        }
    }

    @Test
    void noForbiddenLeakStringsPresentInMainSources() throws IOException {
        Pattern leak = Pattern.compile("(salomaohash|salomaogb31|/home/sal|obliqa)", Pattern.CASE_INSENSITIVE);
        Path mainJava = Path.of("src/main/java");
        try (Stream<Path> walk = Files.walk(mainJava)) {
            List<String> hits = walk
                .filter(p -> p.toString().endsWith(".java"))
                .filter(p -> {
                    try {
                        return leak.matcher(Files.readString(p)).find();
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                })
                .map(Path::toString)
                .toList();
            assertTrue(hits.isEmpty(), "Found forbidden leak string in: " + hits);
        }
    }

    @Test
    void moduleRegistryExcludesGlacialCaveAndUnregistersInReverse() throws IOException {
        String src = Files.readString(Path.of("src/main/java/zip/nebula/client/module/ModuleRegistry.java"));
        assertFalse(src.contains("GlacialCaveModule"));
        assertTrue(src.contains("CollectionsKt.reversed(REGISTERED_MODULES)"));
        assertTrue(src.contains("unregisterFeatures()"));
    }

    @Test
    void recoveredNativeThresholdsAndGuardsMatchDllParity() throws IOException {
        String fruitSrc = Files.readString(Path.of("src/main/java/zip/nebula/client/feature/carnival/FruitDiggingSession.java"));
        assertTrue(fruitSrc.contains("100.0"));
        assertTrue(fruitSrc.contains("FruitDiggingTileType.ANCHOR"));
        assertTrue(fruitSrc.contains("FruitDiggingTileType.MINES"));

        String veinSrc = Files.readString(Path.of("src/main/java/zip/nebula/client/feature/mining/VeinTargetSelector.java"));
        assertTrue(veinSrc.contains("250L"));

        String infernoSrc = Files.readString(Path.of("src/main/java/zip/nebula/client/feature/slayer/InfernoSlayerFeature.java"));
        assertTrue(infernoSrc.contains("!this.verifyCombatSetup()"));

        String clientSrc = Files.readString(Path.of("src/main/java/zip/nebula/client/NebulaClient.java"));
        assertTrue(clientSrc.contains("ComposePlatformInit.INSTANCE.drawPlatformInit()"));
        assertTrue(clientSrc.contains("ClientBootstrap.updateState()"));
    }

    @Test
    void liveBugRegressionGuardsHold() throws IOException {
        String runtimeSrc = Files.readString(Path.of("src/main/java/zip/nebula/client/core/NebulaRuntime.java"));
        assertFalse(runtimeSrc.contains("builder.certificatePinner("), "Stale certificate pinner must be removed");

        String platformSrc = Files.readString(Path.of("src/main/java/zip/nebula/client/ui/compose/bridge/NebulaPlatformContext.java"));
        assertTrue(platformSrc.contains("class NebulaWindowInfo extends WindowInfoAdapter"), "NebulaWindowInfo must extend WindowInfoAdapter so Compose popups receive containerSize");

        String profileSrc = Files.readString(Path.of("src/main/java/zip/nebula/client/skyblock/scoreboard/SkyBlockProfileTracker.java"));
        assertFalse(profileSrc.contains("item2 = ex3;"), "ProfilesTask must not overwrite Result with Throwable");
        assertTrue(profileSrc.contains("updateProfileNameFromTab()"), "SkyBlockProfileTracker must parse Profile from TAB");

        String fairySrc = Files.readString(Path.of("src/main/java/zip/nebula/client/feature/qol/fairysoul/FairySoulFoundStore.java"));
        assertTrue(fairySrc.contains("resolveProfileIdentifier()"), "FairySoulFoundStore must fall back to TAB/profile name");

        String walkSrc = Files.readString(Path.of("src/main/java/zip/nebula/client/util/pathfinding/hyperlane/search/WalkGraphSearch.java"));
        assertTrue(walkSrc.contains("getWalkGraphEdgesCached"), "WalkGraphSearch must use per-search cached surfaces");
        assertTrue(walkSrc.contains("visitedDirect.size() < 8"), "WalkGraphSearch must gate parkour expansion to edges");
        assertTrue(walkSrc.contains("Pass 1: fast walk-only A*"), "WalkGraphSearch must run walk-only pass before parkour fallback");

        String parkourSrc = Files.readString(Path.of("src/main/java/zip/nebula/client/util/pathfinding/hyperlane/search/ParkourSimulator.java"));
        assertTrue(parkourSrc.contains("int supportY = fromBlock.getY();"), "ParkourSimulator.hasGapBetween must probe support block Y, not feet air Y");
        assertFalse(parkourSrc.contains("int floorY = (int) Math.floor(fromY);"), "ParkourSimulator must not probe air block Y as floor");

        String surfSrc = Files.readString(Path.of("src/main/java/zip/nebula/client/util/pathfinding/hyperlane/world/HyperlaneSurfaceEvaluator.java"));
        assertTrue(surfSrc.contains("FLAG_FULL_TOP"), "HyperlaneSurfaceEvaluator must include O(1) full-block standing fast-path");

        // Verify WindowInfoAdapter exposes real non-zero IntSize through Compose's WindowInfo contract
        zip.nebula.client.ui.compose.adapter.WindowInfoAdapter adapter = new zip.nebula.client.ui.compose.adapter.WindowInfoAdapter() {
            @Override public boolean isWindowFocused() { return true; }
            @Override public long getContainerSize_YbymL2g() { return ((long) 1920 << 32) | 1080L; }
            @Override public int getKeyboardModifiers_k7X9c1A() { return 0; }
        };
        androidx.compose.ui.window.PopupPositionProvider dropdown = new zip.nebula.client.ui.widget.input.NebulaDropdownMenu.DropdownPopupPositionProvider(0L, 4);
        long pos = ((zip.nebula.client.ui.compose.adapter.PopupPositionProviderAdapter) dropdown).calculatePosition_llwVHH4(
            new androidx.compose.ui.unit.IntRect(1200, 600, 1400, 640),
            adapter.getContainerSize_YbymL2g(),
            androidx.compose.ui.unit.LayoutDirection.Ltr,
            ((long) 200 << 32) | 120L
        );
        int px = (int) (pos >> 32);
        int py = (int) (pos & 0xFFFFFFFFL);
        assertEquals(1200, px, "Dropdown X must anchor to widget left, not clamp to top-left");
        assertEquals(640, py, "Dropdown Y must anchor below widget bottom, not clamp to top-left");
    }
}
