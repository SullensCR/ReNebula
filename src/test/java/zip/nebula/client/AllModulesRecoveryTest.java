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
}
