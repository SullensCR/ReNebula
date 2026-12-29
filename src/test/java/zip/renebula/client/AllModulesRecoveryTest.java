package zip.renebula.client;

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
        assertFalse(Files.exists(mainJava.resolve("zip/renebula/client/feature/glacialcave")));
        assertFalse(Files.exists(mainJava.resolve("zip/renebula/client/module/mining/GlacialCaveModule.java")));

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
        String src = Files.readString(Path.of("src/main/java/zip/renebula/client/module/ModuleRegistry.java"));
        assertFalse(src.contains("GlacialCaveModule"));
        assertTrue(src.contains("CollectionsKt.reversed(REGISTERED_MODULES)"));
        assertTrue(src.contains("unregisterFeatures()"));
    }

    @Test
    void recoveredNativeThresholdsAndGuardsMatchDllParity() throws IOException {
        String fruitSrc = Files.readString(Path.of("src/main/java/zip/renebula/client/feature/carnival/FruitDiggingSession.java"));
        assertTrue(fruitSrc.contains("100.0"));
        assertTrue(fruitSrc.contains("FruitDiggingTileType.ANCHOR"));
        assertTrue(fruitSrc.contains("FruitDiggingTileType.MINES"));

        String veinSrc = Files.readString(Path.of("src/main/java/zip/renebula/client/feature/mining/VeinTargetSelector.java"));
        assertTrue(veinSrc.contains("250L"));

        String infernoSrc = Files.readString(Path.of("src/main/java/zip/renebula/client/feature/slayer/InfernoSlayerFeature.java"));
        assertTrue(infernoSrc.contains("!this.verifyCombatSetup()"));

        String clientSrc = Files.readString(Path.of("src/main/java/zip/renebula/client/NebulaClient.java"));
        assertTrue(clientSrc.contains("ComposePlatformInit.INSTANCE.drawPlatformInit()"));
        assertTrue(clientSrc.contains("ClientBootstrap.updateState()"));
    }

    @Test
    void liveBugRegressionGuardsHold() throws IOException {
        String runtimeSrc = Files.readString(Path.of("src/main/java/zip/renebula/client/core/NebulaRuntime.java"));
        assertFalse(runtimeSrc.contains("builder.certificatePinner("), "Stale certificate pinner must be removed");

        String platformSrc = Files.readString(Path.of("src/main/java/zip/renebula/client/ui/compose/bridge/NebulaPlatformContext.java"));
        assertTrue(platformSrc.contains("class NebulaWindowInfo extends WindowInfoAdapter"), "NebulaWindowInfo must extend WindowInfoAdapter so Compose popups receive containerSize");

        String profileSrc = Files.readString(Path.of("src/main/java/zip/renebula/client/skyblock/scoreboard/SkyBlockProfileTracker.java"));
        assertFalse(profileSrc.contains("item2 = ex3;"), "ProfilesTask must not overwrite Result with Throwable");
        assertTrue(profileSrc.contains("updateProfileNameFromTab()"), "SkyBlockProfileTracker must parse Profile from TAB");

        String fairySrc = Files.readString(Path.of("src/main/java/zip/renebula/client/feature/qol/fairysoul/FairySoulFoundStore.java"));
        assertTrue(fairySrc.contains("resolveProfileIdentifier()"), "FairySoulFoundStore must fall back to TAB/profile name");

        String walkSrc = Files.readString(Path.of("src/main/java/zip/renebula/client/util/pathfinding/hyperlane/search/WalkGraphSearch.java"));
        assertTrue(walkSrc.contains("getWalkGraphEdgesCached"), "WalkGraphSearch must use per-search cached surfaces");
        assertTrue(walkSrc.contains("visitedDirect.size() < 8"), "WalkGraphSearch must gate parkour expansion to edges");
        assertTrue(walkSrc.contains("Pass 1: fast walk-only A*"), "WalkGraphSearch must run walk-only pass before parkour fallback");

        String parkourSrc = Files.readString(Path.of("src/main/java/zip/renebula/client/util/pathfinding/hyperlane/search/ParkourSimulator.java"));
        assertTrue(parkourSrc.contains("int supportY = fromBlock.getY();"), "ParkourSimulator.hasGapBetween must probe support block Y, not feet air Y");
        assertFalse(parkourSrc.contains("int floorY = (int) Math.floor(fromY);"), "ParkourSimulator must not probe air block Y as floor");

        String surfSrc = Files.readString(Path.of("src/main/java/zip/renebula/client/util/pathfinding/hyperlane/world/HyperlaneSurfaceEvaluator.java"));
        assertTrue(surfSrc.contains("FLAG_FULL_TOP"), "HyperlaneSurfaceEvaluator must include O(1) full-block standing fast-path");

        String farmingSyncSrc = Files.readString(Path.of("src/main/java/zip/renebula/client/feature/farming/route/FarmingRouteStoreSyncRenderer.java"));
        assertFalse(farmingSyncSrc.contains("BackendRpcClient.INSTANCE.sendRpcRequest"), "FarmingRouteStoreSyncRenderer must persist locally offline instead of blocking on backend RPC");
        assertTrue(farmingSyncSrc.contains("resolveProfileKey()"), "FarmingRouteStoreSyncRenderer must resolve profile key with offline fallback");

        String chunkStoreSrc = Files.readString(Path.of("src/main/java/zip/renebula/client/util/pathfinding/hyperlane/world/HyperlaneChunkStore.java"));
        assertFalse(chunkStoreSrc.contains("populateSmallChunkRect"), "handleListCachedChunksInRect must be a pure read like native hyperlane.dll");

        String worldStateSrc = Files.readString(Path.of("src/main/java/zip/renebula/client/util/pathfinding/hyperlane/world/HyperlaneWorldState.java"));
        assertFalse(worldStateSrc.contains("Failed to probe player chunk"), "getLoadedChunkCount must not scrape live chunks during world transitions");

        String mapCacheIoSrc = Files.readString(Path.of("src/main/java/zip/renebula/client/util/pathfinding/hyperlane/world/HyperlaneMapCacheIo.java"));
        assertTrue(mapCacheIoSrc.contains("CODEC_DEFLATE"), "HyperlaneMapCacheIo must support DEFLATE-compressed HLW3 sections");

        String aimSamplerSrc = Files.readString(Path.of("src/main/java/zip/renebula/client/util/rotation/human/AimPointSampler.java"));
        assertFalse(aimSamplerSrc.contains("sequence = (Sequence)"), "AimPointSampler must not cast Vec3 to Sequence on slot reuse");

        String weirdosSrc = Files.readString(Path.of("src/main/java/zip/renebula/client/feature/dungeonsolvers/puzzle/ThreeWeirdosSolverFeature.java"));
        assertFalse(weirdosSrc.contains("component = (Component) obj"), "ThreeWeirdosSolverFeature must not cast ArmorStand to Component");
        assertFalse(weirdosSrc.contains("component = (Component) item"), "ThreeWeirdosSolverFeature must not cast BlockPos to Component");

        String partyScanSrc = Files.readString(Path.of("src/main/java/zip/renebula/client/feature/dungeonutils/map/DungeonPartyScanner.java"));
        assertFalse(partyScanSrc.contains("list3 = (List) item4"), "DungeonPartyScanner must not cast AbstractClientPlayer to List");

        String fairyDigSrc = Files.readString(Path.of("src/main/java/zip/renebula/client/feature/qol/fairysoul/FairySoulDigStep.java"));
        assertFalse(fairyDigSrc.contains("iterable2 = (Iterable)obj"), "FairySoulDigStep must not cast BlockPos to Iterable");

        // Ensure no uncast Kotlin varargs-null calls like CollectionsKt.listOf(null) exist in main sources
        Pattern kotlinNullVarargs = Pattern.compile("\\b(CollectionsKt|SetsKt|MapsKt|SequencesKt|ArraysKt)\\.\\w+\\s*\\(\\s*null\\s*\\)");
        try (Stream<Path> walk = Files.walk(Path.of("src/main/java"))) {
            List<String> badVarargs = walk
                .filter(p -> p.toString().endsWith(".java"))
                .filter(p -> {
                    try {
                        return kotlinNullVarargs.matcher(Files.readString(p)).find();
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                })
                .map(Path::toString)
                .toList();
            assertTrue(badVarargs.isEmpty(), "Found uncast Kotlin varargs-null calls in: " + badVarargs);
        }
        assertEquals(1, kotlin.collections.CollectionsKt.listOf((Object) null).size());

        String pestTasksSrc = Files.readString(Path.of("src/main/java/zip/renebula/client/feature/farming/pest/PestVacuumTasks.java"));
        assertFalse(pestTasksSrc.contains("Entity entity3 = ((LocalPlayer) player)"), "PestVacuumTasks must not cast unreachable Entity to LocalPlayer");

        String flightPlannerSrc = Files.readString(Path.of("src/main/java/zip/renebula/client/util/pathfinding/hyperlane/search/FlightPathPlanner.java"));
        assertTrue(flightPlannerSrc.contains("hasImmediateAdjacentObstacle"), "FlightPathPlanner must use fast 6-neighbor clearance instead of 343-block scan in A* loop");
        assertTrue(flightPlannerSrc.contains("margin = 0.05;"), "FlightPathPlanner must fall back to tight clearance for blocked pest approaches");

        String pestNavSrc = Files.readString(Path.of("src/main/java/zip/renebula/client/feature/farming/pest/PestVacuumNavigationHelper.java"));
        assertTrue(pestNavSrc.contains("clearAllOverrides()"), "PestVacuumNavigationHelper.stopAndReset must release movement overrides");

        String lifecycleSrc = Files.readString(Path.of("src/main/java/zip/renebula/client/core/MacroLifecycleManager.java"));
        assertTrue(lifecycleSrc.contains("clearAllOverrides()"), "MacroLifecycleManager.scheduleMacroTransition must clear movement overrides on macro stop");

        // Verify WindowInfoAdapter exposes real non-zero IntSize through Compose's WindowInfo contract
        zip.renebula.client.ui.compose.adapter.WindowInfoAdapter adapter = new zip.renebula.client.ui.compose.adapter.WindowInfoAdapter() {
            @Override public boolean isWindowFocused() { return true; }
            @Override public long getContainerSize_YbymL2g() { return ((long) 1920 << 32) | 1080L; }
            @Override public int getKeyboardModifiers_k7X9c1A() { return 0; }
        };
        androidx.compose.ui.window.PopupPositionProvider dropdown = new zip.renebula.client.ui.widget.input.NebulaDropdownMenu.DropdownPopupPositionProvider(0L, 4);
        long pos = ((zip.renebula.client.ui.compose.adapter.PopupPositionProviderAdapter) dropdown).calculatePosition_llwVHH4(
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

    @Test
    void hyperlaneMapCacheIoCompressesAndRoundTripsHlw3() throws IOException {
        zip.renebula.client.util.pathfinding.hyperlane.world.HyperlaneWorldState state =
            zip.renebula.client.util.pathfinding.hyperlane.world.HyperlaneWorldState.INSTANCE;
        zip.renebula.client.util.pathfinding.hyperlane.world.HyperlaneBinaryCodec.Writer pal =
            new zip.renebula.client.util.pathfinding.hyperlane.world.HyperlaneBinaryCodec.Writer(256);
        // 2 shapes: shape 0 = empty, shape 1 = full cube 0..1
        pal.writeI32(2);
        pal.writeU16(0);
        pal.writeU16(1)
            .writeF64(0.0).writeF64(0.0).writeF64(0.0)
            .writeF64(1.0).writeF64(1.0).writeF64(1.0);
        // 2 states: state 0 = air (shape 0), state 1 = stone (shape 1)
        pal.writeI32(2);
        pal.writeI32(0).writeU8(0).writeU8(0).writeI32(0).writeU8(0).writeF32(0f).writeU8(0)
            .writeF32(0f).writeF32(0f).writeF32(0f).writeF32(0f).writeF32(0f).writeF32(0f).writeUtf8("minecraft:air");
        pal.writeI32(0).writeU8(1).writeU8(16).writeI32(1).writeU8(0).writeF32(0f).writeU8(0)
            .writeF32(0f).writeF32(0f).writeF32(0f).writeF32(1f).writeF32(1f).writeF32(1f).writeUtf8("minecraft:stone");
        pal.writeU16(0); // airStateId = 0
        state.handleLoadPaletteOpcode(pal.toByteArray());
        assertTrue(state.isPaletteLoaded(), "Synthetic palette must load cleanly");
        state.resetWorldForMapLoad("garden");

        short[] secBlocks = new short[4096];
        secBlocks[0] = 1;
        secBlocks[17] = 1;
        secBlocks[4095] = 1;
        zip.renebula.client.util.pathfinding.hyperlane.world.HyperlaneChunkStore.SectionData[] secs = {
            zip.renebula.client.util.pathfinding.hyperlane.world.HyperlaneChunkStore.SectionData.ofArray(secBlocks)
        };
        state.getChunkStore().putChunkColumn(
            new zip.renebula.client.util.pathfinding.hyperlane.world.HyperlaneChunkStore.ChunkColumn(2, -3, 4, secs)
        );

        Path tmpFile = Files.createTempFile("opennebula-hlw3-test-", ".hlw");
        try {
            byte[] saveReq = new zip.renebula.client.util.pathfinding.hyperlane.world.HyperlaneBinaryCodec.Writer(64)
                .writeUtf8(tmpFile.toString()).toByteArray();
            byte[] saveResp = zip.renebula.client.util.pathfinding.hyperlane.world.HyperlaneMapCacheIo.handleSaveMapCacheFile(saveReq, state);
            int saved = new zip.renebula.client.util.pathfinding.hyperlane.world.HyperlaneBinaryCodec.Reader(saveResp).readI32();
            assertEquals(1, saved, "Expected 1 chunk saved");
            assertTrue(Files.size(tmpFile) < 1024L, "DEFLATE-compressed single sparse section should be well under 1 KB");

            byte[] verResp = zip.renebula.client.util.pathfinding.hyperlane.world.HyperlaneMapCacheIo.handleQueryMapFileVersion(saveReq);
            var vr = new zip.renebula.client.util.pathfinding.hyperlane.world.HyperlaneBinaryCodec.Reader(verResp);
            assertTrue(vr.readBool(), "Saved HLW3 header must validate");
            assertEquals(zip.renebula.client.util.pathfinding.hyperlane.world.HyperlaneMapCacheIo.MAP_VERSION, vr.readI32());

            state.resetWorldForMapLoad("empty");
            assertEquals(0, state.getLoadedChunkCount());

            byte[] loadReq = new zip.renebula.client.util.pathfinding.hyperlane.world.HyperlaneBinaryCodec.Writer(64)
                .writeUtf8("garden").writeUtf8(tmpFile.toString()).toByteArray();
            byte[] loadResp = zip.renebula.client.util.pathfinding.hyperlane.world.HyperlaneMapCacheIo.handleLoadMapCacheFile(loadReq, state);
            var lr = new zip.renebula.client.util.pathfinding.hyperlane.world.HyperlaneBinaryCodec.Reader(loadResp);
            assertTrue(lr.readBool(), "Compressed HLW3 file must load cleanly");
            assertEquals(1, lr.readI32());
            assertEquals(1, state.getBlockStateId(32, 64, -48));
            assertEquals(0, state.getBlockStateId(33, 64, -48));
            assertEquals(1, state.getBlockStateId(47, 79, -33));
        } finally {
            Files.deleteIfExists(tmpFile);
            state.resetWorldForMapLoad("");
        }
    }

    @Test
    void flightPathPlannerRoutesAroundObstacleFast() {
        zip.renebula.client.util.pathfinding.hyperlane.world.HyperlaneWorldState state =
            zip.renebula.client.util.pathfinding.hyperlane.world.HyperlaneWorldState.INSTANCE;
        zip.renebula.client.util.pathfinding.hyperlane.world.HyperlaneBinaryCodec.Writer pal =
            new zip.renebula.client.util.pathfinding.hyperlane.world.HyperlaneBinaryCodec.Writer(256);
        pal.writeI32(2);
        pal.writeU16(0);
        pal.writeU16(1)
            .writeF64(0.0).writeF64(0.0).writeF64(0.0)
            .writeF64(1.0).writeF64(1.0).writeF64(1.0);
        pal.writeI32(2);
        pal.writeI32(0).writeU8(0).writeU8(0).writeI32(0).writeU8(0).writeF32(0f).writeU8(0)
            .writeF32(0f).writeF32(0f).writeF32(0f).writeF32(0f).writeF32(0f).writeF32(0f).writeUtf8("minecraft:air");
        pal.writeI32(0).writeU8(1).writeU8(16).writeI32(1).writeU8(0).writeF32(0f).writeU8(0)
            .writeF32(0f).writeF32(0f).writeF32(0f).writeF32(1f).writeF32(1f).writeF32(1f).writeUtf8("minecraft:stone");
        pal.writeU16(0);
        state.handleLoadPaletteOpcode(pal.toByteArray());
        state.resetWorldForMapLoad("garden");
        try {
            // Load 3x3 chunks around (0, 0) with a solid wall at x=8, y=64..77, z=0..15
            for (int cx = -1; cx <= 1; cx++) {
                for (int cz = -1; cz <= 1; cz++) {
                    short[] sec = new short[4096];
                    if (cx == 0 && cz == 0) {
                        for (int y = 0; y < 14; y++) {
                            for (int z = 0; z < 16; z++) {
                                sec[(y << 8) | (z << 4) | 8] = 1;
                            }
                        }
                    }
                    zip.renebula.client.util.pathfinding.hyperlane.world.HyperlaneChunkStore.SectionData[] secs = {
                        zip.renebula.client.util.pathfinding.hyperlane.world.HyperlaneChunkStore.SectionData.ofArray(sec),
                        zip.renebula.client.util.pathfinding.hyperlane.world.HyperlaneChunkStore.SectionData.ofUniform(0)
                    };
                    state.getChunkStore().putChunkColumn(
                        new zip.renebula.client.util.pathfinding.hyperlane.world.HyperlaneChunkStore.ChunkColumn(cx, cz, 4, secs)
                    );
                }
            }
            var session = zip.renebula.client.util.pathfinding.hyperlane.search.SearchProgressTracker.startSession(
                new zip.renebula.client.util.pathfinding.search.SearchBudget(0, 50_000, 3000),
                "flight test"
            );
            long t0 = System.nanoTime();
            var leg = zip.renebula.client.util.pathfinding.hyperlane.search.FlightPathPlanner.planFlight(
                new net.minecraft.world.phys.Vec3(2.5, 70.0, 8.5),
                new net.minecraft.world.phys.Vec3(13.5, 70.0, 8.5),
                false,
                false,
                0.5,
                2.0F,
                null,
                1.0F,
                java.util.Collections.emptyList(),
                java.util.Collections.emptySet(),
                session,
                state
            );
            long elapsedMs = (System.nanoTime() - t0) / 1_000_000L;
            assertTrue(leg != null, "FlightPathPlanner must route over/around the wall (expanded=" + session.getExpandedCount() + ")");
            assertTrue(elapsedMs < 250L, "FlightPathPlanner must complete fast around obstacles, took " + elapsedMs + " ms (expanded=" + session.getExpandedCount() + ")");
        } finally {
            state.resetWorldForMapLoad("");
        }
    }

    @Test
    void publicMarketPricingAndVisitorPestGuardsHold() throws Exception {
        String bzJson = "{\"success\":true,\"products\":{\"ENCHANTED_SUGAR_CANE\":{\"product_id\":\"ENCHANTED_SUGAR_CANE\",\"quick_status\":{\"buyPrice\":51234.5,\"sellPrice\":49876.0}}}}";
        var bzMap = zip.renebula.client.network.http.BazaarPriceServiceHttpTask.parseHypixelBazaarJson(bzJson);
        assertTrue(bzMap.containsKey("ENCHANTED_SUGAR_CANE"), "Hypixel v2 bazaar JSON must parse product IDs");
        assertEquals(51234.5, bzMap.get("ENCHANTED_SUGAR_CANE").getBuyPrice(), 0.01);
        assertEquals(49876.0, bzMap.get("ENCHANTED_SUGAR_CANE").getSellPrice(), 0.01);

        String lbinJson = "{\"OVERGROWN_GRASS\":42500000,\"green_bandana\":1250000.4}";
        var lbinMap = zip.renebula.client.network.http.SecondaryHttpTask.parseLowestBinJson(lbinJson);
        assertEquals(42500000L, lbinMap.get("OVERGROWN_GRASS"));
        assertEquals(1250000L, lbinMap.get("GREEN_BANDANA"));

        assertEquals(
            "ENCHANTED_SUGAR_CANE",
            zip.renebula.client.feature.farming.visitor.VisitorMenuPricingHelper.resolveSkyblockItemId("Enchanted Sugar Cane")
        );
        assertEquals(
            "INK_SACK:3",
            zip.renebula.client.feature.farming.visitor.VisitorMenuPricingHelper.resolveSkyblockItemId("Cocoa Beans")
        );
        assertEquals(
            "MUTANT_NETHER_STALK",
            zip.renebula.client.feature.farming.visitor.VisitorMenuPricingHelper.resolveSkyblockItemId("Mutant Nether Wart")
        );

        String visitorPricingSrc = Files.readString(Path.of("src/main/java/zip/renebula/client/feature/farming/visitor/VisitorMenuPricingHelper.java"));
        assertFalse(visitorPricingSrc.contains("BackendRpcClient.INSTANCE.sendRpcRequest"), "Visitor pricing must resolve locally instead of blocking on dead RPC opcode 10");

        for (String rel : new String[]{
            "src/main/java/zip/renebula/client/network/http/BazaarPriceFetcher.java",
            "src/main/java/zip/renebula/client/network/http/BazaarPriceServiceHttpTask.java",
            "src/main/java/zip/renebula/client/network/http/SecondaryHttpTask.java",
            "src/main/java/zip/renebula/client/network/http/SkyBlockItemApiClient.java",
            "src/main/java/zip/renebula/client/network/http/HypixelApiClient.java"
        }) {
            String src = Files.readString(Path.of(rel));
            assertFalse(src.contains("api.nebulaclient.net"), rel + " must not call dead authenticated Nebula backend");
        }

        String pestTrackerSrc = Files.readString(Path.of("src/main/java/zip/renebula/client/feature/farming/pest/PestVacuumTrackerHelper.java"));
        assertTrue(pestTrackerSrc.contains("No pests found in Garden."), "Pest Macro must report when toggled with 0 pests");

        // Non-Bazaar required items (e.g. Jack o' Lantern) must return POSITIVE_INFINITY so visitor is refused cleanly.
        var nonBazaarReqs = zip.renebula.client.feature.farming.visitor.VisitorMenuPricingHelper.resolveOfferRequirementsLocally(
            java.util.List.of("Jack o' Lantern"),
            java.util.List.of("Copper")
        );
        var reqItem = (zip.renebula.client.feature.farming.visitor.VisitorOfferRequirements.VisitorRequiredItem) nonBazaarReqs.getItems().get(0);
        assertTrue(Double.isInfinite(reqItem.getDistance()), "Non-Bazaar required visitor item must stay INFINITY");

        String powderGeomSrc = Files.readString(Path.of("src/main/java/zip/renebula/client/feature/mining/powder/PowderChestGeometry.java"));
        assertFalse(powderGeomSrc.contains("list = (Collection)it2.next()"), "PowderChestGeometry slot-reuse cast must remain fixed");
        String powderPickSrc = Files.readString(Path.of("src/main/java/zip/renebula/client/feature/mining/powder/PowderLockPicker.java"));
        assertFalse(powderPickSrc.contains("list2 = (Collection) it.next()"), "PowderLockPicker slot-reuse cast must remain fixed");
        String terminalSrc = Files.readString(Path.of("src/main/java/zip/renebula/client/feature/dungeonsolvers/terminal/TerminalPuzzleSolver.java"));
        assertFalse(terminalSrc.contains("it = (Iterator) it2.next()"), "TerminalPuzzleSolver slot-reuse cast must remain fixed");

        // Gemstone Infusion chat-synced cooldown tracking (Ghost Combat Macro fix)
        var pickMgr = zip.renebula.client.feature.mining.core.PickaxeAbilityManager.INSTANCE;
        pickMgr.resetGemstoneInfusionTracking();
        long t0 = 1_000_000L;
        assertTrue(pickMgr.isGemstoneInfusionReady(t0), "Should start ready");
        pickMgr.recordGemstoneInfusionAttempt(t0);
        assertFalse(pickMgr.isGemstoneInfusionReady(t0 + 500L), "Should debounce retries for 1.5s");
        assertTrue(pickMgr.isGemstoneInfusionReady(t0 + 1600L), "Dropped click without chat must retry after 1.5s");

        pickMgr.recordGemstoneInfusionAttempt(t0 + 2000L);
        pickMgr.handleChatText("This ability is on cooldown for 18s.", t0 + 2100L, true);
        assertFalse(pickMgr.isGemstoneInfusionReady(t0 + 15_000L), "Must respect remaining cooldown from chat");
        pickMgr.handleChatText("Gemstone Infusion is now available!", t0 + 16_000L, true);
        assertTrue(pickMgr.isGemstoneInfusionReady(t0 + 16_050L), "Must unlock immediately when 'is now available!' arrives");

        pickMgr.handleChatText("You used your Gemstone Infusion Pickaxe Ability!", t0 + 16_100L, true);
        assertFalse(pickMgr.isGemstoneInfusionReady(t0 + 136_100L), "Must not fire early at 120s (base cooldown is 140s)");
        assertTrue(pickMgr.isGemstoneInfusionReady(t0 + 156_200L), "Must be ready after 140s base cooldown");

        // Unrelated item cooldown while not holding Gauntlet or attempting must not lock Gemstone Infusion
        pickMgr.resetGemstoneInfusionTracking();
        pickMgr.handleChatText("This ability is on cooldown for 5s.", t0 + 200_000L, false);
        assertTrue(pickMgr.isGemstoneInfusionReady(t0 + 200_100L), "Unrelated ability cooldown must not block Gemstone Infusion");
        pickMgr.resetGemstoneInfusionTracking();

        // WornEquipmentTracker & PestExchangeTask guards
        String wornSrc = Files.readString(Path.of("src/main/java/zip/renebula/client/feature/inventoryqol/wardrobe/WornEquipmentTracker.java"));
        assertTrue(wornSrc.contains("Your Equipment and Stats"), "WornEquipmentTracker must recognize Hypixel /equipment title variants");
        assertTrue(wornSrc.contains("resolveProfileKey()"), "WornEquipmentTracker must fall back when Profile ID chat was not received");
        assertFalse(wornSrc.contains("stack.isEmpty() ? null : stack.copy()"), "Equipping an equipment set must not reset empty slots to unseen null");

        String pestExchangeSrc = Files.readString(Path.of("src/main/java/zip/renebula/client/feature/farming/pest/PestExchangeTask.java"));
        assertTrue(pestExchangeSrc.contains("awaitingNewPests = true"), "PestExchangeTask must stop looping when Vacuum Bag has no pests");
        assertTrue(pestExchangeSrc.contains("notifyPestsCollected()"), "PestExchangeTask must re-arm once pests are killed/collected");
    }
}
