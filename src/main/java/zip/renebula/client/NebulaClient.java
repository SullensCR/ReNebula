package zip.renebula.client;

import java.io.File;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.Charset;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import kotlin.Lazy;
import kotlin.LazyKt;
import kotlin.ResultKt;
import kotlin.Unit;
import kotlin.collections.CollectionsKt;
import kotlin.coroutines.Continuation;
import kotlin.coroutines.intrinsics.IntrinsicsKt;
import kotlin.coroutines.jvm.internal.SuspendLambda;
import kotlin.io.FilesKt;
import kotlin.io.TextStreamsKt;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.text.Charsets;
import kotlinx.serialization.json.Json;
import kotlinx.serialization.json.JsonElement;
import kotlinx.serialization.json.JsonElementKt;
import kotlinx.serialization.json.JsonObject;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.server.packs.resources.IoSupplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import zip.renebula.client.bootstrap.ClientBootstrap;
import zip.renebula.client.command.CommandKeybindManager;
import zip.renebula.client.command.NebulaCommandRegistry;
import zip.renebula.client.config.ClientGeneralSettings;
import zip.renebula.client.core.MacroBase;
import zip.renebula.client.core.MacroLifecycleManager;
import zip.renebula.client.core.NebulaRuntime;
import zip.renebula.client.core.ServerTickTracker;
import zip.renebula.client.core.ShutdownHookManager;
import zip.renebula.client.core.SkyblockerCompat;
import zip.renebula.client.core.TickScheduler;
import zip.renebula.client.event.ClientEventBus;
import zip.renebula.client.event.ScreenOpenEvent;
import zip.renebula.client.feature.combat.BowVelocityLearner;
import zip.renebula.client.feature.combat.LushlilacBuffTask;
import zip.renebula.client.feature.combat.healing.HealingManager;
import zip.renebula.client.feature.debug.RotationCsvRecorder;
import zip.renebula.client.feature.economy.auction.BinAuctionChatTracker;
import zip.renebula.client.feature.economy.bazaar.BazaarAutomationManager;
import zip.renebula.client.feature.economy.bazaar.BazaarInstantSeller;
import zip.renebula.client.feature.economy.tracker.CollectionTracker;
import zip.renebula.client.feature.economy.tracker.LootValueTracker;
import zip.renebula.client.feature.foraging.ForagingStatsFetcher;
import zip.renebula.client.feature.inventoryqol.custom.AutoCrafter;
import zip.renebula.client.feature.mining.AutoHotmUpgrader;
import zip.renebula.client.feature.mining.MithrilGourmandHandler;
import zip.renebula.client.feature.mining.core.MiningStatsFetcher;
import zip.renebula.client.feature.mining.core.PickaxeAbilityManager;
import zip.renebula.client.feature.mining.powder.PowderSessionTracker;
import zip.renebula.client.feature.mining.vein.solver.VeinContestTracker;
import zip.renebula.client.feature.miningqol.core.MineshaftCorpseDetector;
import zip.renebula.client.feature.misc.duel.DuelSessionManager;
import zip.renebula.client.feature.misc.duel.MinigameDuelOverlay;
import zip.renebula.client.feature.qol.action.ZeroPingEtherwarpController;
import zip.renebula.client.feature.qol.misc.BehaviorTreeQuestActions;
import zip.renebula.client.feature.slayer.InfernoGummyBearTask;
import zip.renebula.client.feature.slayer.core.HellionShieldManager;
import zip.renebula.client.feature.slayer.core.SlayerShurikenSwapper;
import zip.renebula.client.feature.slayer.core.TwilightArrowPoisonManager;
import zip.renebula.client.feature.visuals.NickProtectFormatter;
import zip.renebula.client.identity.IdentityService;
import zip.renebula.client.identity.UserProfile;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.ModuleRegistry;
import zip.renebula.client.module.dev.DebugModule;
import zip.renebula.client.network.http.HypixelElectionService;
import zip.renebula.client.network.packet.HypixelModApiBridge;
import zip.renebula.client.network.proxy.ProxyStore;
import zip.renebula.client.network.telemetry.LocalStatisticsStore;
import zip.renebula.client.network.telemetry.PlaytimeStatsTracker;
import zip.renebula.client.network.telemetry.ServerPingTracker;
import zip.renebula.client.skyblock.item.ArrowQuiverRefillTask;
import zip.renebula.client.skyblock.item.PersonalCompactorManager;
import zip.renebula.client.skyblock.menu.BackpackStorageTask;
import zip.renebula.client.skyblock.menu.ScreenSyncTracker;
import zip.renebula.client.skyblock.menu.TradesMenuHelper;
import zip.renebula.client.skyblock.party.SkyBlockPartyTracker;
import zip.renebula.client.skyblock.pet.PetSwapperTask;
import zip.renebula.client.skyblock.scoreboard.ActionBarStatsParser;
import zip.renebula.client.skyblock.scoreboard.SkillXpTracker;
import zip.renebula.client.skyblock.scoreboard.SkyBlockProfileTracker;
import zip.renebula.client.skyblock.tab.TabListManager;
import zip.renebula.client.skyblock.tab.TabListStateTracker;
import zip.renebula.client.skyblock.wardrobe.LoadoutSwapperTask;
import zip.renebula.client.skyblock.wardrobe.WardrobeSwapperTask;
import zip.renebula.client.ui.ComposePlatformInit;
import zip.renebula.client.ui.compose.runtime.ContainerOverlayRegistry;
import zip.renebula.client.ui.hud.layout.HudLayoutRegistry;
import zip.renebula.client.ui.hud.overlay.ScreenTitleManager;
import zip.renebula.client.ui.hud.overlay.ToastNotificationOverlay;
import zip.renebula.client.ui.render.world.CapeRuntimeManager;
import zip.renebula.client.ui.screen.AltMainMenuScreen;
import zip.renebula.client.ui.screen.ClientGuiScreen;
import zip.renebula.client.ui.screen.PictureInPictureManager;
import zip.renebula.client.util.entity.HypixelMobTracker;
import zip.renebula.client.util.inventory.DropsPickerTask;
import zip.renebula.client.util.inventory.HotbarSlotStack;
import zip.renebula.client.util.inventory.HotbarSwapManager;
import zip.renebula.client.util.inventory.InventoryTaskManager;
import zip.renebula.client.util.kotlin.ClientCoroutineScope;
import zip.renebula.client.util.kotlin.KotlinReflectBridge;
import zip.renebula.client.util.player.MinecraftAccessor;
import zip.renebula.client.util.player.MouseUngrabController;
import zip.renebula.client.util.player.MovementController;
import zip.renebula.client.util.player.ServerPositionTracker;
import zip.renebula.client.util.render.WorldRenderQueue;
import zip.renebula.client.util.rotation.core.RotationController;
import zip.renebula.client.util.world.ServerTickClock;

public final class NebulaClient {
    public static final NebulaClient INSTANCE = new NebulaClient();
    public static final String VERSION;
    public static final String BRANCH;
    public static final String COMMIT_HASH;
    public static volatile boolean devMode = true;
    public static final Logger LOGGER = LoggerFactory.getLogger("ReNebula");
    public static final Lazy CONFIG_DIR_LAZY = LazyKt.lazy((Function0) NebulaClient::resolveConfigDirectory);
    public static String sessionStatus = "open-source";
    public static final Lazy USER_PROFILE_LAZY;
    public static final Lazy NATIVE_LOADED_LAZY;
    private static final AtomicBoolean EARLY_LOADED = new AtomicBoolean(false);
    private static final AtomicBoolean INITIALIZED = new AtomicBoolean(false);

    static {
        String ver = "2.5.10";
        String branch = "open-source";
        String commit = "open";
        try {
            URL resource = INSTANCE.getClass().getResource("/nebulaclient.json");
            if (resource != null) {
                Charset utf8 = Charsets.UTF_8;
                String jsonText = new String(TextStreamsKt.readBytes(resource), utf8);
                Json json = NebulaRuntime.getJSON();
                json.getSerializersModule();
                JsonObject jsonObj = (JsonObject) json.decodeFromString(JsonObject.Companion.serializer(), jsonText);
                ver = JsonElementKt.getJsonPrimitive((JsonElement) KotlinReflectBridge.JsonObject_get(jsonObj, "version")).getContent();
                branch = JsonElementKt.getJsonPrimitive((JsonElement) KotlinReflectBridge.JsonObject_get(jsonObj, "branch")).getContent();
                commit = JsonElementKt.getJsonPrimitive((JsonElement) KotlinReflectBridge.JsonObject_get(jsonObj, "commit")).getContent();
            }
        } catch (Throwable t) {
            LOGGER.warn("Could not parse /nebulaclient.json metadata; using defaults", t);
        }
        VERSION = ver;
        BRANCH = branch;
        COMMIT_HASH = commit;
        USER_PROFILE_LAZY = LazyKt.lazy((Function0) NebulaClient::loadUserProfileOrFallback);
        NATIVE_LOADED_LAZY = LazyKt.lazy((Function0) NebulaClient::checkNativeLoaded);
    }

    public final void earlyLoad() {
        if (!EARLY_LOADED.compareAndSet(false, true)) {
            return;
        }
        String shortCommit = COMMIT_HASH != null && COMMIT_HASH.length() > 7 ? COMMIT_HASH.substring(0, 7) : COMMIT_HASH;
        LOGGER.info("ReNebula {} ({} @ {}) starting early load...", VERSION, BRANCH, shortCommit);
        try {
            File dir = this.getConfigDir();
            if (dir != null && !dir.exists()) {
                dir.mkdirs();
            }
        } catch (Throwable t) {
            LOGGER.warn("Failed to create ReNebula config directory during early load", t);
        }
        try {
            ComposePlatformInit.INSTANCE.drawPlatformInit();
        } catch (Throwable t) {
            LOGGER.warn("Failed to initialize Compose platform registries during early load", t);
        }
        try {
            ClientBootstrap.updateState();
        } catch (Throwable t) {
            LOGGER.warn("Failed to initialize ClientBootstrap during early load", t);
        }
        ShutdownHookManager.INSTANCE.registerFinalHook(new NebulaClient.NativeInitCoroutine(null));
        IdentityService.INSTANCE.startPreloadTasks();
    }

    public final void initializeClient() {
        if (!INITIALIZED.compareAndSet(false, true)) {
            return;
        }
        LOGGER.info("Initializing ReNebula {}...", VERSION);
        this.registerCoreEventListeners();
        this.initializeClientSubsystems();
        Runtime.getRuntime().addShutdownHook(new Thread(this::runShutdownSequence, "ReNebula-Shutdown"));
        LOGGER.info("ReNebula {} initialized successfully.", VERSION);
    }

    private void registerCoreEventListeners() {
        Object[] coreListeners = new Object[]{
            INSTANCE,
            HypixelModApiBridge.INSTANCE,
            ClientCoroutineScope.ClientTickDispatcher.INSTANCE,
            DuelSessionManager.INSTANCE,
            NebulaCommandRegistry.IrcChatCommand.INSTANCE,
            WorldRenderQueue.INSTANCE,
            ContainerOverlayRegistry.INSTANCE,
            MinigameDuelOverlay.INSTANCE,
            ToastNotificationOverlay.INSTANCE,
            HudLayoutRegistry.INSTANCE,
            SkyBlockProfileTracker.INSTANCE,
            ScreenSyncTracker.INSTANCE,
            BehaviorTreeQuestActions.GalateaObjectiveTracker.INSTANCE,
            ActionBarStatsParser.INSTANCE,
            MiningStatsFetcher.INSTANCE,
            AutoHotmUpgrader.INSTANCE,
            PickaxeAbilityManager.INSTANCE,
            MineshaftCorpseDetector.INSTANCE,
            PowderSessionTracker.INSTANCE,
            VeinContestTracker.INSTANCE,
            HealingManager.INSTANCE,
            HellionShieldManager.INSTANCE,
            ArrowQuiverRefillTask.INSTANCE,
            InfernoGummyBearTask.INSTANCE,
            LushlilacBuffTask.INSTANCE,
            SlayerShurikenSwapper.INSTANCE,
            TwilightArrowPoisonManager.INSTANCE,
            BowVelocityLearner.INSTANCE,
            ForagingStatsFetcher.INSTANCE,
            SkillXpTracker.INSTANCE,
            PlaytimeStatsTracker.INSTANCE,
            LootValueTracker.INSTANCE,
            CollectionTracker.INSTANCE,
            BazaarAutomationManager.INSTANCE,
            BazaarInstantSeller.INSTANCE,
            TradesMenuHelper.INSTANCE,
            BackpackStorageTask.INSTANCE,
            PersonalCompactorManager.INSTANCE,
            AutoCrafter.INSTANCE,
            DropsPickerTask.INSTANCE,
            HypixelMobTracker.INSTANCE,
            BinAuctionChatTracker.INSTANCE,
            NebulaRuntime.TickTaskQueue.INSTANCE,
            TickScheduler.INSTANCE,
            ServerTickTracker.INSTANCE,
            ServerPositionTracker.INSTANCE,
            ZeroPingEtherwarpController.INSTANCE,
            MithrilGourmandHandler.GourmandProgressTracker.INSTANCE,
            TabListStateTracker.INSTANCE,
            TabListManager.INSTANCE,
            RotationController.INSTANCE,
            RotationCsvRecorder.INSTANCE,
            DebugModule.RotationCommandHandler.RotationBenchRunner.INSTANCE,
            HotbarSwapManager.INSTANCE,
            InventoryTaskManager.INSTANCE,
            HotbarSlotStack.INSTANCE,
            ScreenTitleManager.INSTANCE,
            ServerPingTracker.INSTANCE,
            SkyBlockPartyTracker.INSTANCE,
            MovementController.INSTANCE,
            WardrobeSwapperTask.INSTANCE,
            LoadoutSwapperTask.INSTANCE,
            PetSwapperTask.INSTANCE,
            CommandKeybindManager.INSTANCE,
            MouseUngrabController.INSTANCE,
            PictureInPictureManager.INSTANCE,
            NebulaCommandRegistry.INSTANCE,
            CapeRuntimeManager.INSTANCE,
            LocalStatisticsStore.INSTANCE,
            ServerTickClock.INSTANCE
        };
        for (Object listener : coreListeners) {
            try {
                ClientEventBus.processPayloadPrimary(listener);
            } catch (Throwable t) {
                LOGGER.warn("Failed to register core event listener {}", listener.getClass().getSimpleName(), t);
            }
        }
    }

    private void initializeClientSubsystems() {
        try {
            ClientGeneralSettings.INSTANCE.runNativeAction();
        } catch (Throwable t) {
            LOGGER.error("Failed to initialize ReNebula client settings", t);
        }
        try {
            SkyblockerCompat.INSTANCE.handleSkyblocker();
        } catch (Throwable t) {
            LOGGER.warn("Failed to apply Skyblocker compatibility hooks", t);
        }
        try {
            ProxyStore.INSTANCE.updateState();
        } catch (Throwable t) {
            LOGGER.warn("Failed to load proxy settings", t);
        }
        try {
            LocalStatisticsStore.INSTANCE.load();
        } catch (Throwable t) {
            LOGGER.warn("Failed to load local statistics", t);
        }
        try {
            ModuleRegistry.INSTANCE.initializeAllModules();
        } catch (Throwable t) {
            LOGGER.error("Failed to initialize ReNebula modules", t);
        }
        try {
            NebulaCommandRegistry.INSTANCE.initializeCommands();
        } catch (Throwable t) {
            LOGGER.error("Failed to initialize ReNebula commands", t);
        }
        try {
            HypixelElectionService.INSTANCE.updateHypixelElection();
        } catch (Throwable t) {
            LOGGER.warn("Failed to initialize Hypixel election service", t);
        }
        try {
            NickProtectFormatter.INSTANCE.runNativeAction();
        } catch (Throwable t) {
            LOGGER.warn("Failed to initialize nick protect formatter", t);
        }
        try {
            net.minecraft.client.Minecraft mc = MinecraftAccessor.getInstance();
            if (mc != null && mc.options != null) {
                mc.options.pauseOnLostFocus = false;
            }
        } catch (Throwable t) {
            LOGGER.debug("Could not disable pauseOnLostFocus during init", t);
        }
    }

    private void runShutdownSequence() {
        try {
            ShutdownHookManager.INSTANCE.onClientClose();
        } catch (Throwable t) {
            LOGGER.warn("Error running shutdown hooks", t);
        }
        try {
            LocalStatisticsStore.INSTANCE.flushAndSaveOnShutdown();
        } catch (Throwable t) {
            LOGGER.warn("Error saving local statistics on shutdown", t);
        }
        try {
            ClientGeneralSettings.INSTANCE.getClient().saveConfig();
        } catch (Throwable t) {
            LOGGER.warn("Error saving client config on shutdown", t);
        }
        try {
            ModuleRegistry.INSTANCE.registerAllModules();
        } catch (Throwable t) {
            LOGGER.warn("Error saving module configs on shutdown", t);
        }
        try {
            ProxyStore.INSTANCE.updateStatePrimary();
        } catch (RuntimeException ex) {
            this.getLOGGER().debug("Error updating proxy state on shutdown", ex);
        }
        try {
            IdentityService.INSTANCE.shutdownAuthScope();
        } catch (RuntimeException ex) {
            this.getLOGGER().debug("Error shutting down auth scope on shutdown", ex);
        }
    }

    public final Logger getLOGGER() {
        return LOGGER;
    }

    public final String getSessionStatus() {
        return sessionStatus;
    }

    public final String getBRANCH() {
        return BRANCH;
    }

    public final UserProfile getUserProfile() {
        return (UserProfile) USER_PROFILE_LAZY.getValue();
    }

    public final boolean hasRole(Role role) {
        return true;
    }

    public final File getConfigDir() {
        return (File) CONFIG_DIR_LAZY.getValue();
    }

    public final boolean isNativeInitialized() {
        return true;
    }

    public final boolean isDevUser() {
        return this.hasRole(Role.NoPermDev);
    }

    public final String getVERSION() {
        return VERSION;
    }

    public final String getCOMMIT_HASH() {
        return COMMIT_HASH;
    }

    public final boolean isDevMode() {
        return devMode;
    }

    public static final InputStream openIconStream32() {
        return INSTANCE.getClass().getResourceAsStream("/assets/renebula/images/icons/branding/nebula32.png");
    }

    public static final InputStream openIconStream48() {
        return INSTANCE.getClass().getResourceAsStream("/assets/renebula/images/icons/branding/nebula48.png");
    }

    public static final UserProfile loadUserProfileOrFallback() {
        return IdentityService.INSTANCE.getUserProfileBlocking();
    }

    public static final boolean checkNativeLoaded() {
        return true;
    }

    public static final InputStream openIconStream16() {
        return INSTANCE.getClass().getResourceAsStream("/assets/renebula/images/icons/branding/nebula16.png");
    }

    public final boolean isAlphaUser() {
        return this.hasRole(Role.Alpha);
    }

    public final List getWindowIconSuppliers() {
        IoSupplier[] ioSuppliers = new IoSupplier[]{
            (IoSupplier) NebulaClient::openIconStream16,
            (IoSupplier) NebulaClient::openIconStream32,
            (IoSupplier) NebulaClient::openIconStream48,
            (IoSupplier) NebulaClient::openIconStream128,
            (IoSupplier) NebulaClient::openIconStream256
        };
        return CollectionsKt.listOf(ioSuppliers);
    }

    @Subscribe
    public final void onScreenOpenEvent(ScreenOpenEvent screenOpenEvent) {
        Screen targetScreen = screenOpenEvent.getScreen();
        if (Objects.equals(targetScreen, ClientGuiScreen.INSTANCE) || targetScreen instanceof PauseScreen) {
            MacroBase activeMacro = MacroLifecycleManager.INSTANCE.getActiveMacro();
            if (activeMacro != null) {
                MacroLifecycleManager.INSTANCE.scheduleMacroTransition(activeMacro, MacroLifecycleManager.Mode.USER);
            }
        }

        boolean shouldOpenMainMenu = targetScreen instanceof TitleScreen
            || (targetScreen == null && MinecraftAccessor.getLevel() == null);
        if (shouldOpenMainMenu && !(Boolean) ClientGeneralSettings.INSTANCE.getDisableMainMenu().getValue()) {
            screenOpenEvent.cancel();
            MinecraftAccessor.getInstance().gui.setScreen(AltMainMenuScreen.INSTANCE);
        }
    }

    public static final InputStream openIconStream256() {
        return INSTANCE.getClass().getResourceAsStream("/assets/renebula/images/icons/branding/nebula256.png");
    }

    public static final InputStream openIconStream128() {
        return INSTANCE.getClass().getResourceAsStream("/assets/renebula/images/icons/branding/nebula128.png");
    }

    public final boolean isBetaUser() {
        return this.hasRole(Role.Beta);
    }

    public static final File resolveConfigDirectory() {
        return FilesKt.resolve(MinecraftAccessor.getInstance().gameDirectory, "Nebula");
    }

    public static final class NativeInitCoroutine extends SuspendLambda implements Function1<Object, Object> {
        public int label;

        public NativeInitCoroutine(Continuation continuation) {
            super(1, continuation);
        }

        public final Object invokeCoroutine(Continuation continuation) {
            return ((NebulaClient.NativeInitCoroutine) this.create(continuation)).invokeSuspend(Unit.INSTANCE);
        }

        @Override
        public final Object invokeSuspend(Object obj) {
            IntrinsicsKt.getCOROUTINE_SUSPENDED();
            if (this.label != 0) {
                throw new IllegalStateException("call to 'resume' before 'invoke' with coroutine");
            }
            ResultKt.throwOnFailure(obj);
            IdentityService.INSTANCE.shutdownAuthScope();
            return Unit.INSTANCE;
        }

        @Override
        public Object invoke(Object obj) {
            return this.invokeCoroutine((Continuation) obj);
        }

        @Override
        public final Continuation create(Continuation continuation) {
            return new NebulaClient.NativeInitCoroutine(continuation);
        }
    }

    public static final class ShutdownHookCoroutine extends SuspendLambda implements Function1<Object, Object> {
        public int label;

        public ShutdownHookCoroutine(Continuation continuation) {
            super(1, continuation);
        }

        @Override
        public final Object invokeSuspend(Object obj) {
            IntrinsicsKt.getCOROUTINE_SUSPENDED();
            if (this.label != 0) {
                throw new IllegalStateException("call to 'resume' before 'invoke' with coroutine");
            }
            ResultKt.throwOnFailure(obj);
            ModuleRegistry.INSTANCE.registerAllModules();
            ProxyStore.INSTANCE.updateStatePrimary();
            return Unit.INSTANCE;
        }

        public final Object invokeCoroutine(Continuation continuation) {
            return ((NebulaClient.ShutdownHookCoroutine) this.create(continuation)).invokeSuspend(Unit.INSTANCE);
        }

        @Override
        public Object invoke(Object obj) {
            return this.invokeCoroutine((Continuation) obj);
        }

        @Override
        public final Continuation create(Continuation continuation) {
            return new NebulaClient.ShutdownHookCoroutine(continuation);
        }
    }
}
