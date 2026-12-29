package zip.renebula.client.feature.dungeonsolvers.puzzle;

import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import kotlin.Unit;
import kotlin.collections.ArraysKt;
import kotlin.collections.CollectionsKt;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.FunctionReferenceImpl;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.sequences.Sequence;
import kotlin.sequences.SequencesKt;
import kotlin.text.MatchResult;
import kotlin.text.MatchResult.Destructured;
import kotlin.text.Regex;
import kotlin.text.StringsKt;
import kotlin.time.DurationKt;
import kotlin.time.DurationUnit;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult.Fail;
import net.minecraft.world.InteractionResult.Success;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import zip.renebula.client.config.ConfigManager;
import zip.renebula.client.config.setting.ActionSetting;
import zip.renebula.client.config.setting.BannerSetting;
import zip.renebula.client.config.setting.ColorSetting;
import zip.renebula.client.config.setting.DropdownSetting;
import zip.renebula.client.config.setting.ItemFilterSetting;
import zip.renebula.client.config.setting.KeybindSetting;
import zip.renebula.client.config.setting.MultiSelectSetting;
import zip.renebula.client.config.setting.NamedSettingOption;
import zip.renebula.client.config.setting.OrderableMultiSelectSetting;
import zip.renebula.client.config.setting.RangeSliderSetting;
import zip.renebula.client.config.setting.RouteOptionSetting;
import zip.renebula.client.config.setting.SettingCategory;
import zip.renebula.client.config.setting.SliderSetting;
import zip.renebula.client.config.setting.StringListSetting;
import zip.renebula.client.config.setting.TextSetting;
import zip.renebula.client.config.setting.ToggleSetting;
import zip.renebula.client.core.NebulaRuntime;
import zip.renebula.client.event.ChatEvents.ChatEvent;
import zip.renebula.client.event.InputEvents.HandleKeybindsEvent;
import zip.renebula.client.event.RenderEvents.Render3DEvent;
import zip.renebula.client.event.WorldEvents.WorldChangeEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.dungeonutils.room.DungeonBossPhaseTracker;
import zip.renebula.client.feature.dungeonutils.room.DungeonRoom;
import zip.renebula.client.feature.dungeonutils.room.DungeonRoomCatalog;
import zip.renebula.client.feature.dungeonutils.map.DungeonScannerFeature;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.dungeons.DungeonSolversModule;
import zip.renebula.client.util.entity.MobHeadTextureUtil;
import zip.renebula.client.util.math.CooldownTimer;
import zip.renebula.client.util.player.MinecraftAccessor;
import zip.renebula.client.util.player.PlayerInteractionUtil;
import zip.renebula.client.util.render.ColorUtil;
import zip.renebula.client.util.render.WorldRender3D;
import zip.renebula.client.util.rotation.core.Rotation;
import zip.renebula.client.util.world.RaycastUtil;
import zip.renebula.client.util.world.WorldUtils;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.HitResult;
public final class ThreeWeirdosSolverFeature implements FeatureBase {

    public static final ThreeWeirdosSolverFeature INSTANCE = new ThreeWeirdosSolverFeature();

    public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[] { new PropertyReference1Impl(ThreeWeirdosSolverFeature.class, "enabled", "getEnabled()Z", 0), new PropertyReference1Impl(ThreeWeirdosSolverFeature.class, "auto", "getAuto()Z", 0) };

    public static final SettingCategory threeWeirdosSolverCategory = ConfigManager.getOrCreateCategoryWithDefaults(DungeonSolversModule.INSTANCE.getConfigManager(), "Three Weirdos Solver", null, 2, null);

    public static final ToggleSetting enabledSetting = FeatureBase.booleanSettingWithDefaults(INSTANCE, false, "Enable Three Weirdos Solver", null, null, ((kotlin.jvm.functions.Function1) boolVal -> ThreeWeirdosSolverFeature.handleWeirdosSolver(((java.lang.Boolean) boolVal).booleanValue())), 12, null);

    public static final ToggleSetting autoSetting = FeatureBase.booleanSettingWithDefaults(INSTANCE, false, "Auto Three Weirdos", null, ((kotlin.jvm.functions.Function0) ThreeWeirdosSolverFeature::shouldWeirdosSolver), null, 20, null);

    public static final CooldownTimer timeoutTimer = new CooldownTimer(DurationKt.toDuration(49, DurationUnit.MILLISECONDS));

    public static final HashSet visitedSet = new HashSet();

    public static String label;

    public static BlockPos targetPos;

    public static boolean active;

    public static final Regex NPC_DIALOGUE_REGEX = new Regex("^\\[NPC] (\\w+): (.+)$");

    public static final Regex MOB_NAMETAG_REGEX = new Regex("^PUZZLE SOLVED! \\w+ wasn't fooled by \\w+! Good job!$");

    public static final Regex MATCH_REGEX = new Regex("^PUZZLE FAIL! \\w+ was fooled by \\w+! Yikes!$");

    public static final List ITEMS;

    public static final Direction[] directionArray;

    private DungeonRoom resolveAimState() {
        DungeonRoom dungeonRoom = DungeonRoomCatalog.INSTANCE.resolveEntry(MinecraftAccessor.getPlayer().blockPosition());
        DungeonRoom dungeonRoom2;
        if (dungeonRoom != null) {
            dungeonRoom2 = Objects.equals(dungeonRoom.getData().getName(), DungeonPuzzleType.THREE_WEIRDOS.getLabel()) ? dungeonRoom : null;
        } else {
            dungeonRoom2 = null;
        }
        return dungeonRoom2;
    }

    public static final Unit handleWeirdosSolver(boolean flag) {
        if (!flag) {
            INSTANCE.resetWeirdosSolver();
        }
        return Unit.INSTANCE;
    }

    @Subscribe
    public final void onRender3DEvent(Render3DEvent render3DEvent) {
        if (this.getEnabled() && DungeonBossPhaseTracker.INSTANCE.isActive() && !active && this.resolveAimState() != null) {
            if (targetPos != null) {
                BlockPos pos = targetPos;
                if (Objects.equals(WorldUtils.getLoadedBlockState(pos).getBlock(), Blocks.CHEST)) {
                    WorldRender3D.handleWorldRender(WorldRender3D.INSTANCE, render3DEvent, new AABB(pos), ColorUtil.withAlpha(Color.GREEN, 80), Color.GREEN, 0.0, false, false, 8, null);
                }
            }
        }
    }

    public static final String formatText(ArmorStand armorStand) {
        Component customName = armorStand.getCustomName();
        if (customName != null) {
            String text = customName.getString();
            if (text != null) {
                String str = NebulaRuntime.parseTextSecondary(text);
                if (str != null) {
                    return StringsKt.trim(str).toString();
                }
            }
        }
        return null;
    }


    private boolean getEnabled() {
        return (Boolean) enabledSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
    }




    public static final boolean canRemotePlayer(RemotePlayer remotePlayer) {
        List list = SequencesKt.toList(SequencesKt.mapNotNull(MobHeadTextureUtil.resolveSequenceForEntity(remotePlayer), ((kotlin.jvm.functions.Function1) armorStand -> ThreeWeirdosSolverFeature.formatText((ArmorStand) armorStand))));
        Iterable iterable = list;
        boolean matched;
        if (iterable instanceof Collection && ((Collection) iterable).isEmpty()) {
            matched = false;
        } else {
            Iterator it = iterable.iterator();
            matched = false;
            while (it.hasNext()) {
                Object obj = it.next();
                String str = (String) obj;
                if (str.contains("CLICK")) {
                    matched = true;
                    break;
                }
            }
        }
        if (matched) {
            iterable = visitedSet;
            if (iterable instanceof Collection && ((Collection) iterable).isEmpty()) {
                matched = true;
            } else {
                Iterator it2 = iterable.iterator();
                matched = true;
                while (it2.hasNext()) {
                    Object item = it2.next();
                    String text = (String) item;
                    if (list.contains(text)) {
                        matched = false;
                        break;
                    }
                }
            }
            if (matched) {
                return true;
            }
        }
        return false;
    }


    public static final boolean shouldWeirdosSolver() {
        return !INSTANCE.getEnabled();
    }

    @Subscribe
    public final void onWorldChangeEvent(WorldChangeEvent worldChangeEvent) {
        this.resetWeirdosSolver();
    }

    @Override
    public SettingCategory getSettingCategory() {
        return threeWeirdosSolverCategory;
    }











    @Subscribe
    public final void onPre(HandleKeybindsEvent.Pre pre) {
        if (this.getEnabled() && DungeonBossPhaseTracker.INSTANCE.isActive() && !active) {
            if (Objects.equals(DungeonScannerFeature.CannotRenameState.INSTANCE.getEntries().get(DungeonPuzzleType.THREE_WEIRDOS), true)) {
                active = true;
                targetPos = null;
            } else if (this.resolveAimState() != null) {
                if (targetPos == null && label != null) {
                    String str = label;
                    BlockPos pos = INSTANCE.resolveBlockPos(str);
                    if (pos != null) {
                        BlockPos pos2 = pos;
                        targetPos = pos2;
                    }
                }
                if (this.getAuto() && CooldownTimer.hasElapsedWithDefaults(timeoutTimer, false, 1, null)) {
                    if (visitedSet.size() < 3) {
                        this.updateWeirdosSolverNow();
                    } else {
                        this.updateWeirdosSolver();
                    }
                }
            }
        }
    }

    static {
Regex[] regexs = new Regex[] { new Regex("The reward is not in my chest!"), new Regex("At least one of them is lying, and the reward is not in \\w+'s chest[.!]?"), new Regex("My chest doesn't have the reward\\. We are all telling the truth[.!]?"), new Regex("My chest has the reward and I'm telling the truth!"), new Regex("The reward isn't in any of our chests[.!]?"), new Regex("Both of them are telling the truth\\. Also, \\w+ has the reward in their chest[.!]?") };
        ITEMS = CollectionsKt.listOf(regexs);
        Direction[] directions = new Direction[] { Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST };
        directionArray = directions;
    }

    @Subscribe
    public final void onReceive(ChatEvent.Receive receive) {
        if (this.getEnabled() && DungeonBossPhaseTracker.INSTANCE.isActive()) {
            String str = NebulaRuntime.parseTextSecondary(receive.getMessage().getString());
            if (MOB_NAMETAG_REGEX.matches(str)) {
                targetPos = null;
                label = null;
                active = true;
            } else if (MATCH_REGEX.matches(str)) {
                this.resetWeirdosSolver();
            } else if (!active && this.resolveAimState() != null) {
                MatchResult match = NPC_DIALOGUE_REGEX.matchEntire(str);
                if (match != null) {
                    MatchResult match2 = match;
                    Destructured destructured = match2.getDestructured();
                    String text = (String) destructured.getMatch().getGroupValues().get(1);
                    String text2 = (String) destructured.getMatch().getGroupValues().get(2);
                    if (Objects.equals(text2, "Talk to all of us first!")) {
                        this.resetWeirdosSolver();
                    } else {
                        visitedSet.add(text);
                        Iterable iterable = ITEMS;
                        boolean flag;
                        if (iterable instanceof Collection && ((Collection) iterable).isEmpty()) {
                            flag = false;
                        } else {
                            Iterator it = iterable.iterator();
                            flag = false;
                            while (it.hasNext()) {
                                Object obj = it.next();
                                Regex regex = (Regex) obj;
                                if (regex.matches(text2)) {
                                    flag = true;
                                    break;
                                }
                            }
                        }
                        if (flag) {
                            label = text;
                            BlockPos pos = this.resolveBlockPos(text);
                            if (pos != null) {
                                BlockPos pos2 = pos;
                                targetPos = pos2;
                            }
                        }
                    }
                }
            }
        }
    }

    private boolean getAuto() {
        return (Boolean) autoSetting.getValueDelegate(this, DELEGATED_PROPERTIES[1]);
    }

    private void updateWeirdosSolver() {
        if (targetPos != null) {
            BlockPos pos = targetPos;
            if (Objects.equals(WorldUtils.getLoadedBlockState(pos).getBlock(), Blocks.CHEST)) {
                Vec3 eyePosition = MinecraftAccessor.getPlayer().getEyePosition();
                Rotation rotation = Rotation.Companion.applyWithDefaults(Rotation.COMPANION, pos, 4.5, null, false, false, false, false, false, false, false, null, 2044, null);
                if (rotation != null) {
                    Rotation rotation2 = rotation;
                    BlockHitResult blockHitResult = RaycastUtil.raycastBlockByRotationDefault(RaycastUtil.INSTANCE, eyePosition, rotation2, 4.5, false, false, false, false, null, 248, null);
                    if (blockHitResult.getType() == Type.BLOCK && Objects.equals(blockHitResult.getBlockPos(), pos) && !(eyePosition.distanceTo(blockHitResult.getLocation()) > 4.5)) {
                        if (PlayerInteractionUtil.interactBlockDefault(blockHitResult, null, 2, null) instanceof Success) {
                            timeoutTimer.reset();
                        }
                    }
                }
            }
        }
    }

    private BlockPos resolveBlockPos(String str) {
        boolean flag = false;
        Sequence sequence = MobHeadTextureUtil.getSequence();
        sequence = SequencesKt.filter(sequence, ThreeWeirdosSolverFeature.ActiveArmorStandFilter.INSTANCE);
        Iterator it = sequence.iterator();
        Component component;
        ArmorStand armorStand2 = null;
        while (it.hasNext()) {
            ArmorStand armorStand = (ArmorStand) it.next();
            boolean matched = false;
            Component customName = armorStand.getCustomName();
            if (customName != null) {
                String text = customName.getString();
                if (text != null) {
                    String text2 = NebulaRuntime.parseTextSecondary(text);
                    if (text2 != null) {
                        matched = text2.contains(str);
                    }
                }
            }
            if (matched) {
                armorStand2 = armorStand;
                break;
            }
        }
        if (armorStand2 == null) {
            return null;
        } else {
            ArmorStand armorStand3 = armorStand2;
            BlockPos pos = BlockPos.containing(armorStand3.getX(), 69.0, armorStand3.getZ());
            sequence = SequencesKt.map(ArraysKt.asSequence(directionArray), ((kotlin.jvm.functions.Function1) (_a0) -> ((BlockPos) (pos)).relative(((Direction) _a0))));
            it = sequence.iterator();
            BlockPos matchedChest = null;
            while (it.hasNext()) {
                BlockPos pos2 = (BlockPos) it.next();
                if (!Objects.equals(WorldUtils.getLoadedBlockState(pos2).getBlock(), Blocks.CHEST)) {
                    continue;
                }
                matchedChest = pos2;
                break;
            }
            return matchedChest;
        }
    }

    public static final boolean canLocalPlayer(LocalPlayer player, RemotePlayer remotePlayer) {
        return remotePlayer.isAlive() && !remotePlayer.isRemoved() && player.isWithinEntityInteractionRange(remotePlayer, 0.0);
    }

    private void updateWeirdosSolverNow() {
        Object player = MinecraftAccessor.getPlayer();
        if (player != null) {
            LocalPlayer player2 = ((LocalPlayer) player);
            Object vec = player2.position();
            double value = 3.0;
            AABB bounds = new AABB(((Vec3) vec).x - value - (double) 1, ((Vec3) vec).y - value - (double) 1, ((Vec3) vec).z - value - (double) 1, ((Vec3) vec).x + value + (double) 1, ((Vec3) vec).y + value + (double) 1, ((Vec3) vec).z + value + (double) 1);
            Sequence sequence = MobHeadTextureUtil.resolveSequenceForBounds(bounds);
            Sequence sequence2 = SequencesKt.filter(SequencesKt.filter(SequencesKt.filter(SequencesKt.filter(sequence, ThreeWeirdosSolverFeature.RemotePlayerFilter.INSTANCE), new ThreeWeirdosSolverFeature.ArmorStandFilter(((Vec3) vec), value)), ((kotlin.jvm.functions.Function1) remotePlayer -> ThreeWeirdosSolverFeature.canLocalPlayer(player2, (RemotePlayer) remotePlayer))), ((kotlin.jvm.functions.Function1) remotePlayer -> ThreeWeirdosSolverFeature.canRemotePlayer((RemotePlayer) remotePlayer)));
            Iterator it = sequence2.iterator();
            if (!it.hasNext()) {
                player = null;
            } else {
                Object obj = it.next();
                if (!it.hasNext()) {
                    player = obj;
                } else {
                    RemotePlayer remotePlayer2 = (RemotePlayer) obj;
                    double distSq = player2.getEyePosition().distanceToSqr(remotePlayer2.getEyePosition());
                    do {
                        Object item = it.next();
                        RemotePlayer remotePlayer3 = (RemotePlayer) item;
                        double distSq2 = player2.getEyePosition().distanceToSqr(remotePlayer3.getEyePosition());
                        if (Double.compare(distSq, distSq2) > 0) {
                            obj = item;
                            distSq = distSq2;
                        }
                    } while (it.hasNext());
                    player = obj;
                }
            }
            Object remotePlayer4 = (player);
            if ((RemotePlayer)(player) != null) {
                RemotePlayer remotePlayer5 = ((RemotePlayer) remotePlayer4);
                AABB boundingBox = remotePlayer5.getBoundingBox();
                Optional optional = boundingBox.clip(player2.getEyePosition(), boundingBox.getCenter());
                if (optional.isPresent()) {
                    player = optional.get();
                } else {
                    player = ((boundingBox.getCenter()));
                }
                vec = (player);
                if (!(PlayerInteractionUtil.interactEntityDefault(new EntityHitResult(remotePlayer5, ((Vec3) vec)), null, 2, null) instanceof Fail)) {
                    timeoutTimer.reset();
                }
            }
        }
    }

    private void resetWeirdosSolver() {
        visitedSet.clear();
        label = null;
        targetPos = null;
        active = false;
        timeoutTimer.reset();
    }


    public static final class RemotePlayerFilter implements Function1 {

        public static final ThreeWeirdosSolverFeature.RemotePlayerFilter INSTANCE = new ThreeWeirdosSolverFeature.RemotePlayerFilter();

        public final Boolean canPlayerFilter(Object obj) {
            return obj instanceof RemotePlayer;
        }

        @Override
        public Object invoke(Object obj) {
            return this.canPlayerFilter(obj);
        }
    }


    public static final class ArmorStandFilter implements Function1 {

        public final Vec3 targetPosition;

        public final double threshold;

        public ArmorStandFilter(Vec3 targetPosition2, double threshold2) {
            this.targetPosition = targetPosition2;
            this.threshold = threshold2;
        }

        public final Boolean computeEntity(Entity entity) {
            return entity.position().distanceTo(this.targetPosition) < this.threshold;
        }

        @Override
        public Object invoke(Object obj) {
            return this.computeEntity((Entity) obj);
        }
    }

    public static final class ActiveArmorStandFilter implements Function1 {

        public static final ThreeWeirdosSolverFeature.ActiveArmorStandFilter INSTANCE = new ThreeWeirdosSolverFeature.ActiveArmorStandFilter();

        public final Boolean canStandFilter(Object obj) {
            return obj instanceof ArmorStand;
        }

        @Override
        public Object invoke(Object obj) {
            return this.canStandFilter(obj);
        }
    }
}
