package zip.renebula.client.feature.farming.route;

import java.awt.Color;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import kotlin.Pair;
import kotlin.Unit;
import kotlin.collections.CollectionsKt;
import kotlin.time.TimeMark;
import kotlin.time.TimeSource.Monotonic.ValueTimeMark;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import zip.renebula.client.NebulaClient;
import zip.renebula.client.core.MacroLifecycleManager;
import zip.renebula.client.event.RenderEvents.Render3DEvent;
import zip.renebula.client.feature.farming.FarmRouteValidator;
import zip.renebula.client.feature.farming.FarmingMacroFeature;
import zip.renebula.client.feature.farming.FarmingRouteStore;
import zip.renebula.client.module.farming.FarmingModule;
import zip.renebula.client.skyblock.scoreboard.SkyBlockProfileTracker;
import zip.renebula.client.ui.compose.facade.KotlinStdlib;
import zip.renebula.client.util.io.ClientFileStore;
import zip.renebula.client.util.kotlin.KotlinReflectBridge;
import zip.renebula.client.util.render.ColorUtil;
import zip.renebula.client.util.render.WorldRender3D;
import zip.renebula.client.util.text.NebulaChatLogger;
import zip.renebula.client.util.world.WorldUtils;

public final class FarmingRouteStoreSyncRenderer {
    private FarmingRouteStoreSyncRenderer() {
    }

    public static FarmingRouteSnapshot computeSnapshot(FarmSetup setup) {
        FarmingRouteSnapshot cached = (FarmingRouteSnapshot) FarmingRouteStore.lookupMap.get(setup.getName());
        if (cached != null && Objects.equals(cached.getSetup(), setup)) {
            return cached;
        }
        FarmingRouteSnapshot fresh = FarmRouteValidator.INSTANCE.computeFarmingRouteSnapshot(setup);
        FarmingRouteStore.lookupMap.put(setup.getName(), fresh);
        return fresh;
    }

    public static void resetStoreState() {
        FarmingRouteStore.farmingSetupsData = new FarmingRouteStore.FarmingSetupsData(null, null, null, null, null, 31, null);
        FarmingRouteStore.lookupMap.clear();
        FarmingRouteStore.label = null;
        FarmingRouteStore.timestamp = 0L;
        FarmingRouteStore.timeMarkSecondary = null;
    }

    public static void scheduleSync(long delayDuration) {
        FarmingRouteStore.timeMark = KotlinStdlib.valueTimeMarkBox(
            KotlinReflectBridge.TimeSource$Monotonic$ValueTimeMark_plus_LRDsOJo(KotlinStdlib.monotonicMarkNow(), delayDuration)
        );
    }

    public static String resolveProfileKey() {
        String extendedText = SkyBlockProfileTracker.INSTANCE.getEXTENDED_TEXT();
        if (extendedText != null && !extendedText.isBlank()) {
            return extendedText.trim();
        }
        String auxText = SkyBlockProfileTracker.INSTANCE.getAUX_TEXT();
        if (auxText != null && !auxText.isBlank()) {
            return auxText.trim();
        }
        if (Objects.equals(MacroLifecycleManager.INSTANCE.getActiveMacro(), FarmingMacroFeature.INSTANCE)
            || FarmEditorFeature.INSTANCE.isUiState()
            || (SkyBlockProfileTracker.INSTANCE.getEntry() == SkyBlockProfileTracker.Stage.GARDEN
                && !SkyBlockProfileTracker.INSTANCE.isProfileReady())) {
            return "default";
        }
        return "";
    }

    public static void ensureLoadedIfNeeded() {
        if (FarmingRouteStore.timeMark != null || FarmingRouteStore.ENABLED) {
            return;
        }
        String profileKey = resolveProfileKey();
        if (shouldMaintainSession(profileKey) && !Objects.equals(profileKey, FarmingRouteStore.label)) {
            syncActiveProfile(profileKey);
        }
    }

    public static void handleTickPre() {
        if (FarmingRouteStore.timeMark != null && FarmingRouteStore.timeMark.hasPassedNow() && !FarmingRouteStore.ENABLED) {
            pushRemoteSave();
        }
        if (FarmingRouteStore.timeMark != null || FarmingRouteStore.ENABLED) {
            return;
        }
        String profileKey = resolveProfileKey();
        if (shouldMaintainSession(profileKey)) {
            syncActiveProfile(profileKey);
        } else if (FarmingRouteStore.label != null) {
            expireIdleSession();
        }
    }

    private static boolean shouldMaintainSession(String profileKey) {
        if (profileKey == null || profileKey.isEmpty()) {
            return false;
        }
        if (Objects.equals(MacroLifecycleManager.INSTANCE.getActiveMacro(), FarmingMacroFeature.INSTANCE)) {
            return true;
        }
        if (FarmEditorFeature.INSTANCE.isUiState()) {
            return true;
        }
        return SkyBlockProfileTracker.INSTANCE.getEntry() == SkyBlockProfileTracker.Stage.GARDEN
            && !SkyBlockProfileTracker.INSTANCE.isProfileReady();
    }

    private static void syncActiveProfile(String profileKey) {
        FarmingRouteStore.timeMarkSecondary = null;
        if (Objects.equals(profileKey, FarmingRouteStore.label)) {
            return;
        }
        resetStoreState();
        requestRemoteLoad(profileKey);
    }

    private static void expireIdleSession() {
        TimeMark idleDeadline = FarmingRouteStore.timeMarkSecondary;
        if (idleDeadline == null) {
            ValueTimeMark mark = KotlinStdlib.valueTimeMarkBox(
                KotlinReflectBridge.TimeSource$Monotonic$ValueTimeMark_plus_LRDsOJo(
                    KotlinStdlib.monotonicMarkNow(), FarmingRouteStore.TIMESTAMP_FALLBACK
                )
            );
            long rawVal = KotlinStdlib.valueTimeMarkUnbox(mark);
            FarmingRouteStore.timeMarkSecondary = KotlinStdlib.valueTimeMarkBox(rawVal);
            idleDeadline = mark;
        }
        if (idleDeadline.hasPassedNow()) {
            resetStoreState();
        }
    }

    private static Path resolveLocalProfileFile(String profileId) {
        File routesDir = ClientFileStore.INSTANCE.resolveDirectory(
            FarmingModule.INSTANCE.getConfigManager().getBaseDir(),
            "routes"
        );
        String sanitized = profileId.replaceAll("[^a-zA-Z0-9._-]", "_");
        if (sanitized.isEmpty()) {
            sanitized = "default";
        }
        return new File(routesDir, sanitized + ".json").toPath();
    }

    public static void requestRemoteLoad(String profileId) {
        if (profileId == null || profileId.isEmpty()) {
            return;
        }
        Path file = resolveLocalProfileFile(profileId);
        if (Files.isRegularFile(file)) {
            try {
                String raw = Files.readString(file, StandardCharsets.UTF_8);
                FarmingRouteStore.json.getSerializersModule();
                FarmingRouteStore.FarmingSetupsData decoded = (FarmingRouteStore.FarmingSetupsData) FarmingRouteStore.json.decodeFromString(
                    FarmingRouteStore.FarmingSetupsData.COMPANION.getKSerializer(),
                    raw
                );
                FarmingRouteStore.farmingSetupsData = decoded;
                FarmingRouteStore.lookupMap.clear();
            } catch (Exception ex) {
                NebulaClient.INSTANCE.getLOGGER().error("Failed to read local farming setups from {}", file, ex);
                FarmingRouteStore.farmingSetupsData = new FarmingRouteStore.FarmingSetupsData(null, null, null, null, null, 31, null);
                FarmingRouteStore.lookupMap.clear();
            }
        } else {
            FarmingRouteStore.farmingSetupsData = new FarmingRouteStore.FarmingSetupsData(null, null, null, null, null, 31, null);
            FarmingRouteStore.lookupMap.clear();
        }
        FarmingRouteStore.timestamp = System.currentTimeMillis();
        FarmingRouteStore.label = profileId;
    }

    public static Unit onRemoteLoadCallback(String profileId, byte code, byte[] payload) {
        if (Objects.equals(resolveProfileKey(), profileId)) {
            handleRemoteLoadResponse(profileId, code, payload);
        }
        return Unit.INSTANCE;
    }

    public static void handleRemoteLoadResponse(String profileId, byte code, byte[] payload) {
        if (code == 0) {
            FarmingRouteStore.FarmTimestampedId decoded = FarmingRouteStore.FarmTimestampedId.COMPANION.computeFarmTimestampedId(payload);
            if (applySyncedPayload(decoded)) {
                FarmingRouteStore.label = profileId;
            }
        } else if (code == 1) {
            FarmingRouteStore.label = profileId;
        }
    }

    public static void pushRemoteSave() {
        String currentLabel = FarmingRouteStore.label;
        if (currentLabel == null || currentLabel.isEmpty()) {
            return;
        }
        FarmingRouteStore.ENABLED = true;
        FarmingRouteStore.timeMark = null;
        try {
            FarmingRouteStore.json.getSerializersModule();
            String encoded = FarmingRouteStore.json.encodeToString(
                FarmingRouteStore.FarmingSetupsData.COMPANION.getKSerializer(),
                FarmingRouteStore.farmingSetupsData
            );
            Path target = resolveLocalProfileFile(currentLabel);
            Path parent = target.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path tmp = target.resolveSibling(target.getFileName().toString() + ".tmp");
            Files.writeString(tmp, encoded, StandardCharsets.UTF_8);
            try {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicEx) {
                NebulaClient.INSTANCE.getLOGGER().debug("Atomic move unavailable for {}, falling back", target, atomicEx);
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            }
            FarmingRouteStore.timestamp = System.currentTimeMillis();
        } catch (Exception ex) {
            NebulaClient.INSTANCE.getLOGGER().error("Failed to save local farming setups for {}", currentLabel, ex);
            NebulaChatLogger.processTextPrimary("Failed to save your farms locally.");
        } finally {
            FarmingRouteStore.ENABLED = false;
        }
    }

    public static Unit onRemoteSaveCallback(byte code, byte[] payload) {
        FarmingRouteStore.ENABLED = false;
        handleRemoteSaveResponse(code, payload);
        return Unit.INSTANCE;
    }

    public static void handleRemoteSaveResponse(byte code, byte[] payload) {
        if (code == 0) {
            FarmingRouteStore.timestamp = FarmingRouteStore.FarmTimestampedId.COMPANION.computeFarmTimestampedId(payload).getTimestamp();
        } else if (code == 2 || code == 5) {
            scheduleSync(FarmingRouteStore.TIMESTAMP_PRIMARY);
        } else if (code == 6) {
            NebulaChatLogger.processTextPrimary("Farming", "Your farms changed on another account, loaded the newer ones.");
            if (applySyncedPayload(FarmingRouteStore.FarmTimestampedId.COMPANION.computeFarmTimestampedId(payload))) {
                FarmingRouteStore.timeMark = null;
            }
        } else {
            NebulaChatLogger.processTextPrimary("Failed to sync your farms.");
        }
    }

    public static boolean applySyncedPayload(FarmingRouteStore.FarmTimestampedId packet) {
        try {
            FarmingRouteStore.json.getSerializersModule();
            FarmingRouteStore.FarmingSetupsData decoded = (FarmingRouteStore.FarmingSetupsData) FarmingRouteStore.json.decodeFromString(
                FarmingRouteStore.FarmingSetupsData.COMPANION.getKSerializer(),
                packet.getLabel()
            );
            FarmingRouteStore.farmingSetupsData = decoded;
            FarmingRouteStore.timestamp = packet.getTimestamp();
            return true;
        } catch (Exception ex) {
            NebulaClient.INSTANCE.getLOGGER().error("Failed to read synced farming setups.", ex);
            return false;
        }
    }

    public static void renderFarmSetup(FarmingRouteStore store, Render3DEvent event, FarmSetup setup, boolean previewCopy, Set highlightedIndices) {
        boolean editorOpen = FarmEditorFeature.INSTANCE.isUiState();
        boolean validRoute = !previewCopy && store.computeFarmingRouteSnapshot(setup).isState();
        renderNodesAndTransitions(event, setup, previewCopy, validRoute, highlightedIndices);
        Color lineColor = resolveLineTint(previewCopy, editorOpen, validRoute);
        renderRoutePolyline(event, setup, lineColor, editorOpen);
    }

    private static void renderNodesAndTransitions(
        Render3DEvent event,
        FarmSetup setup,
        boolean previewCopy,
        boolean validRoute,
        Set highlightedIndices
    ) {
        FarmingPosition rewarp = setup.getRewarp();
        if (rewarp != null) {
            Color rewarpTint = previewCopy ? FarmingRouteStore.TINT_COLOR_NEXT : FarmingRouteStore.TINT_COLOR_EXTRA;
            renderBlockBox(event, rewarp, rewarpTint);
        }
        int idx = 0;
        for (Object item : setup.getNodes()) {
            int index = idx++;
            if (index < 0) {
                CollectionsKt.throwIndexOverflow();
            }
            FarmingNode node = (FarmingNode) item;
            renderBlockBox(event, node.getPos(), resolveNodeTint(index, previewCopy, validRoute, highlightedIndices));
        }
        if (!previewCopy) {
            for (Object pairObj : FarmRouteUtils.findDropdownTransitions(setup)) {
                Pair pair = (Pair) pairObj;
                renderBlockBox(event, ((FarmingNode) pair.component1()).getPos(), FarmingRouteStore.TINT_COLOR_FALLBACK);
                renderBlockBox(event, ((FarmingNode) pair.component2()).getPos(), FarmingRouteStore.TINT_COLOR_FALLBACK);
            }
        }
    }

    private static Color resolveNodeTint(int index, boolean previewCopy, boolean validRoute, Set highlightedIndices) {
        if (highlightedIndices.contains(index)) {
            return FarmingRouteStore.TINT_COLOR_ALT;
        }
        if (previewCopy) {
            return FarmingRouteStore.TINT_COLOR_NEXT;
        }
        if (index == 0) {
            return FarmingRouteStore.TINT_COLOR;
        }
        return validRoute ? FarmingRouteStore.TINT_COLOR_PRIMARY : FarmingRouteStore.TINT_COLOR_AUX;
    }

    private static Color resolveLineTint(boolean previewCopy, boolean editorOpen, boolean validRoute) {
        if (previewCopy) {
            return FarmingRouteStore.TINT_COLOR_NEXT;
        }
        if (editorOpen) {
            return FarmingRouteStore.TINT_COLOR_SECONDARY;
        }
        return validRoute ? FarmingRouteStore.TINT_COLOR_PRIMARY : FarmingRouteStore.TINT_COLOR_AUX;
    }

    private static void renderRoutePolyline(Render3DEvent event, FarmSetup setup, Color lineColor, boolean editorOpen) {
        List<FarmingPosition> points = collectPolylinePositions(setup);
        Iterator<FarmingPosition> it = points.iterator();
        if (!it.hasNext()) {
            return;
        }
        int alpha = editorOpen ? 230 : 190;
        double lineWidth = editorOpen ? 5.0 : 4.0;
        Color strokedColor = ColorUtil.withAlpha(lineColor, alpha);
        FarmingPosition prev = it.next();
        while (it.hasNext()) {
            FarmingPosition next = it.next();
            Iterable segments = CollectionsKt.zipWithNext(
                FarmRouteUtils.expandStepPolyline(
                    WorldUtils.topCenterOf(prev.getBlockPos()),
                    WorldUtils.topCenterOf(next.getBlockPos())
                )
            );
            for (Object segObj : segments) {
                Pair seg = (Pair) segObj;
                WorldRender3D.INSTANCE.handleRenderDEventExtra(
                    event, (Vec3) seg.component1(), (Vec3) seg.component2(), strokedColor, lineWidth, false
                );
            }
            prev = next;
        }
    }

    private static List<FarmingPosition> collectPolylinePositions(FarmSetup setup) {
        List<FarmingPosition> positions = new ArrayList<>(CollectionsKt.collectionSizeOrDefault(setup.getNodes(), 10));
        for (Object item : setup.getNodes()) {
            positions.add(((FarmingNode) item).getPos());
        }
        FarmingPosition rewarp = setup.getRewarp();
        if (rewarp != null) {
            FarmingNode lastNode = (FarmingNode) CollectionsKt.lastOrNull(setup.getNodes());
            FarmingPosition lastPos = lastNode != null ? lastNode.getPos() : null;
            if (!Objects.equals(rewarp, lastPos)) {
                positions.add(rewarp);
            }
        }
        return positions;
    }

    private static void renderBlockBox(Render3DEvent event, FarmingPosition position, Color color) {
        WorldRender3D.handleWorldRender(
            WorldRender3D.INSTANCE,
            event,
            new AABB(position.getBlockPos()),
            ColorUtil.withAlpha(color, 70),
            color,
            0.0,
            false,
            false,
            8,
            null
        );
    }
}
