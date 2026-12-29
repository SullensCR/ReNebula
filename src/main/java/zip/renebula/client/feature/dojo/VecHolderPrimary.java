package zip.renebula.client.feature.dojo;

import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Set;
import kotlin.Pair;
import kotlin.TuplesKt;
import kotlin.Unit;
import kotlin.collections.ArrayDeque;
import kotlin.collections.ArraysKt;
import kotlin.collections.CollectionsKt;
import kotlin.collections.IntIterator;
import kotlin.collections.SetsKt;
import kotlin.comparisons.ComparisonsKt;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.math.MathKt;
import kotlin.ranges.IntRange;
import kotlin.ranges.RangesKt;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.sequences.Sequence;
import kotlin.sequences.SequencesKt;
import kotlin.text.MatchResult;
import kotlin.text.Regex;
import kotlin.text.StringsKt;
import kotlin.time.DurationUnit;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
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
import zip.renebula.client.event.ClientEvent;
import zip.renebula.client.event.ClientLifecycleEvents.ClientTickEvent;
import zip.renebula.client.event.PacketEvents.PacketEvent;
import zip.renebula.client.event.RenderEvents.Render3DEvent;
import zip.renebula.client.event.WorldEvents.WorldChangeEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.general.DojoModule;
import zip.renebula.client.network.telemetry.ServerPingTracker;
import zip.renebula.client.skyblock.tab.TabListStateTracker;
import zip.renebula.client.util.entity.MobHeadTextureUtil;
import zip.renebula.client.util.kotlin.KotlinResultUtils;
import zip.renebula.client.util.kotlin.KotlinStringUtils;
import zip.renebula.client.util.player.MinecraftAccessor;
import zip.renebula.client.util.player.MovementController;
import zip.renebula.client.util.render.WorldRender3D;
import zip.renebula.client.util.rotation.core.AimSettings;
import zip.renebula.client.util.rotation.core.ExactAim;
import zip.renebula.client.util.rotation.core.Rotation;
import zip.renebula.client.util.rotation.core.RotationController;
import zip.renebula.client.util.text.NebulaChatLogger;
import zip.renebula.client.ui.compose.facade.KotlinStdlib;

public final class VecHolderPrimary {
      public final int count;
      public final Vec3 vec;
      public final Vec3 vecPrimary;
      public final double distance;
      public final double distancePrimary;
      public final double distanceSecondary;
      public final double distanceFallback;
      public final double distanceExtra;
      public final double distanceAux;
      public final List items;
      public final Vec3 vecSecondary;

      public final List getItems() {
         return this.items;
      }

      public final Vec3 getVec() {
         return this.vec;
      }

      public final Vec3 getVecPrimary() {
         return this.vecPrimary;
      }

      public final double getDistanceAux() {
         return this.distanceAux;
      }

      public final double transformDistance(double doubleVal) {
         return this.vec.x + this.vecPrimary.x * doubleVal;
      }

      public final double transformDistancePrimary(double doubleVal) {
         return this.distance + this.vecPrimary.y * doubleVal;
      }

      public final int getCount() {
         return this.count;
      }

      public VecHolderPrimary(int count2, Vec3 vec2, Vec3 vecPrimary2, double distance2, Double doubleVal, boolean flag) {
         this.count = count2;
         this.vec = vec2;
         this.vecPrimary = vecPrimary2;
         this.distance = distance2;
         this.distancePrimary = -this.vecPrimary.y;
         this.distanceSecondary = this.distance - -0.2;
         this.distanceFallback = Math.hypot(this.vecPrimary.x, this.vecPrimary.z);
         this.distanceExtra = this.distancePrimary > 0.04 ? this.distanceSecondary / this.distancePrimary : Double.MAX_VALUE;
         this.distanceAux = this.distanceSecondary / Math.max(this.distancePrimary * 0.6, 0.04);
         List listBuilder = CollectionsKt.createListBuilder();
         List list = listBuilder;
         Object list2;
         if (doubleVal != null) {
            double value = doubleVal.doubleValue();
            Iterable items2 = TenacityChallengeFeature.getItems();
            Collection list3 = new ArrayList(CollectionsKt.collectionSizeOrDefault(items2, 10));

            for (Object item : items2) {
               Pair pair = (Pair)item;
               double value2 = ((Number)pair.component1()).doubleValue();
               double value3 = ((Number)pair.component2()).doubleValue();
               list3.add(TuplesKt.to(value + value2 / this.distanceFallback, value3));
            }

            list2 = list3;
         } else {
            list2 = null;
         }

         if (list2 == null) {
            list2 = CollectionsKt.emptyList();
         }

         List list4 = ((List) list2);
         if ((flag || list4.isEmpty()) && this.distanceExtra < Double.MAX_VALUE) {
            double value4 = Math.max(1.0, 0.33 * this.distanceExtra);
            Iterable itemsPrimary2 = TenacityChallengeFeature.getItemsPrimary();
            Collection list5 = new ArrayList(CollectionsKt.collectionSizeOrDefault(itemsPrimary2, 10));

            for (Object item2 : itemsPrimary2) {
               Pair pair2 = (Pair)item2;
               double value5 = ((Number)pair2.component1()).doubleValue();
               double value6 = ((Number)pair2.component2()).doubleValue();
               list5.add(TuplesKt.to(this.distanceExtra + value5 * value4, value6));
            }

            list2 = list5;
         } else {
            list2 = CollectionsKt.emptyList();
         }

         List list6 = ((List) list2);
         double value7 = list4.isEmpty() ? 0.0 : (list6.isEmpty() ? 1.0 : 0.35);
         Collection collection = list4;
         Object iterable = list6;
         Collection collection2 = collection;
         Collection list7 = new ArrayList(CollectionsKt.collectionSizeOrDefault(((Iterable) iterable), 10));

         for (Object item3 : ((Iterable) iterable)) {
            Pair pair3 = (Pair)item3;
            list7.add(TuplesKt.to(pair3.getFirst(), -((Number)pair3.getSecond()).doubleValue()));
         }

         for (Pair pair4 : ((Iterable<kotlin.Pair>)(CollectionsKt.plus(collection2, (List)list7)))) {
            double value8 = ((Number)pair4.component1()).doubleValue();
            double value9 = ((Number)pair4.component2()).doubleValue();
            if (!(value8 < -1.0)) {
               double value10 = value9 > 0.0 ? value7 : (double)1 - value7;
               double value11 = Math.max(value8, 0.0);
               list.add(new TenacityChallengeFeature.DistanceHolderPrimary(value11, this.transformDistance(value11), this.transformDistanceSecondary(value11), Math.abs(value9) * value10));
            }
         }

         this.items = CollectionsKt.build(listBuilder);
         Iterable items3 = this.items;
         Collection list8 = new ArrayList();

         for (Object item4 : items3) {
            TenacityChallengeFeature.DistanceHolderPrimary distanceHolderPrimary = (TenacityChallengeFeature.DistanceHolderPrimary)item4;
            if (distanceHolderPrimary.getDistance() <= 40.0) {
               list8.add(item4);
            }
         }

         Iterable iterable2 = (List)list8;
         Iterator it = iterable2.iterator();
         if (!it.hasNext()) {
            list2 = null;
         } else {
            Object obj = it.next();
            if (!it.hasNext()) {
               list2 = obj;
            } else {
               TenacityChallengeFeature.DistanceHolderPrimary distanceHolderPrimary2 = (TenacityChallengeFeature.DistanceHolderPrimary)obj;
               double distanceFallback2 = distanceHolderPrimary2.getDistanceFallback();

               do {
                  iterable = it.next();
                  Object distanceHolderPrimary3 = (iterable);
                  double distanceFallback3 = ((TenacityChallengeFeature.DistanceHolderPrimary) distanceHolderPrimary3).getDistanceFallback();
                  if (Double.compare(distanceFallback2, distanceFallback3) < 0) {
                     obj = iterable;
                     distanceFallback2 = distanceFallback3;
                  }
               } while (it.hasNext());

               list2 = obj;
            }
         }

         VecHolderPrimary vecHolderPrimary = this;
         Object distanceHolderPrimary4 = (list2);
         Vec3 vec3;
         if ((TenacityChallengeFeature.DistanceHolderPrimary)(list2) != null) {
            TenacityChallengeFeature.DistanceHolderPrimary distanceHolderPrimary5 = ((TenacityChallengeFeature.DistanceHolderPrimary) distanceHolderPrimary4);
            vec3 = new Vec3(distanceHolderPrimary5.getDistancePrimary(), this.vec.y - this.distanceSecondary, distanceHolderPrimary5.getDistanceSecondary());
            vecHolderPrimary = this;
         } else {
            vec3 = null;
         }

         this.vecSecondary = vec3;
      }

      public final Vec3 getVecSecondary() {
         return this.vecSecondary;
      }

      public final double transformDistanceSecondary(double doubleVal) {
         return this.vec.z + this.vecPrimary.z * doubleVal;
      }

      public final double getDistance() {
         return this.distance;
      }
   }
