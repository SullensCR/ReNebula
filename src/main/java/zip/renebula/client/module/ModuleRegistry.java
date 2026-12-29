package zip.renebula.client.module;

import java.util.List;
import kotlin.collections.CollectionsKt;
import zip.renebula.client.NebulaClient;
import zip.renebula.client.module.combat.BalModule;
import zip.renebula.client.module.combat.CombatModule;
import zip.renebula.client.module.combat.DianaModule;
import zip.renebula.client.module.combat.KuudraUtilsModule;
import zip.renebula.client.module.combat.PeltHunterModule;
import zip.renebula.client.module.combat.SlayerModule;
import zip.renebula.client.module.dev.DebugModule;
import zip.renebula.client.module.dev.ExampleModule;
import zip.renebula.client.module.dungeons.DungeonSolversModule;
import zip.renebula.client.module.dungeons.DungeonUtilsModule;
import zip.renebula.client.module.farming.FarmingModule;
import zip.renebula.client.module.farming.PestsModule;
import zip.renebula.client.module.farming.VisitorsModule;
import zip.renebula.client.module.general.AuctionHelperModule;
import zip.renebula.client.module.general.CarnivalModule;
import zip.renebula.client.module.general.ChocolateFactoryModule;
import zip.renebula.client.module.general.DojoModule;
import zip.renebula.client.module.general.InventoryQolModule;
import zip.renebula.client.module.general.MuseumModule;
import zip.renebula.client.module.general.QolModule;
import zip.renebula.client.module.general.VisualsModule;
import zip.renebula.client.module.mining.AutoNucleusModule;
import zip.renebula.client.module.mining.DwarvenCommissionsModule;
import zip.renebula.client.module.mining.GlaciteCommissionsModule;
import zip.renebula.client.module.mining.MineshaftModule;
import zip.renebula.client.module.mining.MiningModule;
import zip.renebula.client.module.mining.MiningQolModule;
import zip.renebula.client.module.mining.PowderModule;
import zip.renebula.client.module.misc.FailsafesModule;
import zip.renebula.client.module.misc.MiscModule;
import zip.renebula.client.module.misc.PathfindingModule;
import zip.renebula.client.module.misc.RoutesModule;
import zip.renebula.client.module.skills.AlchemyModule;
import zip.renebula.client.module.skills.CrimsonIsleModule;
import zip.renebula.client.module.skills.EnchantingModule;
import zip.renebula.client.module.skills.FishingModule;
import zip.renebula.client.module.skills.ForagingModule;
import zip.renebula.client.module.skills.HuntingModule;
import zip.renebula.client.module.skills.RiftModule;

public final class ModuleRegistry {
    public static final ModuleRegistry INSTANCE = new ModuleRegistry();
    public static final List REGISTERED_MODULES;

    static {
        ModuleBase[] moduleBases = new ModuleBase[]{
            QolModule.INSTANCE,
            InventoryQolModule.INSTANCE,
            VisualsModule.INSTANCE,
            ChocolateFactoryModule.INSTANCE,
            CarnivalModule.INSTANCE,
            HuntingModule.INSTANCE,
            MuseumModule.INSTANCE,
            DojoModule.INSTANCE,
            ForagingModule.INSTANCE,
            FishingModule.INSTANCE,
            AlchemyModule.INSTANCE,
            EnchantingModule.INSTANCE,
            RiftModule.INSTANCE,
            CrimsonIsleModule.INSTANCE,
            MiningQolModule.INSTANCE,
            MiningModule.INSTANCE,
            MineshaftModule.INSTANCE,
            DwarvenCommissionsModule.INSTANCE,
            GlaciteCommissionsModule.INSTANCE,
            PowderModule.INSTANCE,
            AutoNucleusModule.INSTANCE,
            CombatModule.INSTANCE,
            BalModule.INSTANCE,
            SlayerModule.INSTANCE,
            DianaModule.INSTANCE,
            KuudraUtilsModule.INSTANCE,
            PeltHunterModule.INSTANCE,
            FarmingModule.INSTANCE,
            PestsModule.INSTANCE,
            VisitorsModule.INSTANCE,
            DungeonUtilsModule.INSTANCE,
            DungeonSolversModule.INSTANCE,
            FailsafesModule.INSTANCE,
            RoutesModule.INSTANCE,
            PathfindingModule.INSTANCE,
            MiscModule.INSTANCE,
            AuctionHelperModule.INSTANCE,
            DebugModule.INSTANCE,
            ExampleModule.INSTANCE
        };
        REGISTERED_MODULES = CollectionsKt.listOf(moduleBases);
    }

    public final void initializeAllModules() {
        for (Object item : REGISTERED_MODULES) {
            if (!(item instanceof ModuleBase module)) {
                continue;
            }
            try {
                module.registerFeatures();
            } catch (Throwable t) {
                NebulaClient.LOGGER.error("Failed to register features for module {}", module.getModuleName(), t);
            }
            try {
                module.getConfigManager().loadConfig();
            } catch (Throwable t) {
                NebulaClient.LOGGER.warn("Failed to load config for module {}", module.getModuleName(), t);
            }
        }
    }

    public final void registerAllModules() {
        for (Object item : CollectionsKt.reversed(REGISTERED_MODULES)) {
            if (!(item instanceof ModuleBase module)) {
                continue;
            }
            try {
                module.unregisterFeatures();
            } catch (Throwable t) {
                NebulaClient.LOGGER.warn("Failed to unregister features/save config for module {}", module.getModuleName(), t);
            }
        }
    }

    public final List getREGISTERED_MODULES() {
        return REGISTERED_MODULES;
    }
}
