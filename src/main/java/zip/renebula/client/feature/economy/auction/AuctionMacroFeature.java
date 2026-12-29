package zip.renebula.client.feature.economy.auction;

import com.mojang.blaze3d.platform.InputConstants.Key;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.awt.Color;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import kotlin.Unit;
import kotlin.collections.SetsKt;
import kotlin.enums.EnumEntries;
import kotlin.enums.EnumEntriesKt;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.time.DurationUnit;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.HashedStack;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.world.inventory.ContainerInput;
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
import zip.renebula.client.event.PacketEvents.PacketProcessEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.general.AuctionHelperModule;
import zip.renebula.client.skyblock.menu.SkyBlockMenuHelper;
import zip.renebula.client.util.player.MinecraftAccessor;
import zip.renebula.client.util.text.NebulaChatLogger;
public final class AuctionMacroFeature implements FeatureBase {
   public static final AuctionMacroFeature INSTANCE = new AuctionMacroFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{
         new PropertyReference1Impl(AuctionMacroFeature.class, "active", "getActive()Z", 0),
         new PropertyReference1Impl(AuctionMacroFeature.class, "onlyOpen", "getOnlyOpen()Z", 0)
      };
   public static final Role REQUIRED_ROLE = Role.Alpha;
   public static final SettingCategory auctionMacroCategory = ConfigManager.getOrCreateCategoryWithDefaults(AuctionHelperModule.INSTANCE.getConfigManager(), "Auction Macro", null, 2, null);
   public static final ToggleSetting activeSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE, false, "Macro", "Automatically open & purchase BIN auctions from Nova", null, null, 24, null
   );
   public static final ToggleSetting onlyOpenSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE, false, "Only open flips", "Don't actually buy them", ((kotlin.jvm.functions.Function0) AuctionMacroFeature::isMacroDisabled), null, 16, null
   );
   public static AuctionMacroFeature.AuctionMacroState currentState = AuctionMacroFeature.AuctionMacroState.Idle;
   public static final Set PROCESSED_FLIP_IDS;
   public static long lastPurchaseTimeMs;





   @Subscribe
   public final void onReceive(ChatEvent.Receive receive) {
      if (this.getActive()) {
         String str = NebulaRuntime.parseTextSecondary(receive.getMessage().getString());
         boolean flag = str.startsWith("You purchased ")
            && str.endsWith(" coins!");
         boolean matched = PROCESSED_FLIP_IDS.contains(str);
         if (flag) {
            AuctionHelperModule.INSTANCE.sendNovaChatNotice("\u00a72Purchase successful in " + (System.currentTimeMillis() - lastPurchaseTimeMs) + "ms!!!!");
         } else if (matched) {
            AuctionHelperModule.INSTANCE.sendNovaChatNotice("\u00a7cPurchase failed in " + (System.currentTimeMillis() - lastPurchaseTimeMs) + "ms :(");
         }

         if (matched || flag) {
            if (MinecraftAccessor.getPlayer().hasContainerOpen()) {
               SkyBlockMenuHelper.INSTANCE.updateBlockMenu();
            }

            currentState = AuctionMacroFeature.AuctionMacroState.Idle;
         }
      }
   }

   public final AuctionMacroFeature.AuctionMacroState getCurrentState() {
      return currentState;
   }

   private boolean getActive() {
      return (Boolean)activeSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }

   private boolean getOnlyOpen() {
      return (Boolean)onlyOpenSetting.getValueDelegate(this, DELEGATED_PROPERTIES[1]);
   }


   @Override
   public SettingCategory getSettingCategory() {
      return auctionMacroCategory;
   }

   public static final boolean isMacroDisabled() {
      return !INSTANCE.getActive();
   }





   @Override
   public Role getRequiredRole() {
      return REQUIRED_ROLE;
   }






   static {
String[] strs = new String[]{
         "This auction is unavailable!",
         "This auction wasn't found!",
         "The auctioneer has closed this auction!",
         "This auction belongs to another profile!",
         "This auction has expired!",
         "Invalid auction ID!",
         "There was an error grabbing this auction!",
         "You didn't participate in this auction!",
         "The auction house is temporarily unavailable!",
         "There was an error with the auction house! (AUCTION_EXPIRED_OR_NOT_FOUND)",
         "You don't have enough coins to afford this bid!"
      };
      PROCESSED_FLIP_IDS = SetsKt.setOf(strs);
   }

   public final void handleIncomingFlip(AuctionFlip auctionFlip) {
      if (this.getActive()
         && currentState == AuctionMacroFeature.AuctionMacroState.Idle
         && !AuctionListingManager.INSTANCE.isRunning()
         && !MinecraftAccessor.getPlayer().hasContainerOpen()) {
         NebulaChatLogger.valueWithDefaults("/viewauction " + auctionFlip.getId(), false, 2, null);
         if (!this.getOnlyOpen()) {
            currentState = AuctionMacroFeature.AuctionMacroState.Buying;
         }
      }
   }

   @Subscribe
   public final void onPre(PacketProcessEvent.Pre pre) {
      Packet packet = pre.getPacket();
      if (packet instanceof ClientboundOpenScreenPacket) {
         if (this.getActive() && currentState == AuctionMacroFeature.AuctionMacroState.Buying && !this.getOnlyOpen()) {
            String str = NebulaRuntime.parseTextSecondary(((ClientboundOpenScreenPacket)packet).getTitle().getString());
            int containerId = ((ClientboundOpenScreenPacket)packet).getContainerId();
            if (Objects.equals(str, "BIN Auction View")) {
               AuctionHelperModule.INSTANCE.sendNovaChatNotice("\u00a72Attempting Buy...");
               this.sendContainerClickPacket(containerId, 31, 0);
               lastPurchaseTimeMs = System.currentTimeMillis();
            } else if (Objects.equals(str, "Confirm Purchase")) {
               AuctionHelperModule.INSTANCE.sendNovaChatNotice("\u00a72Attempting Confirm...");
               this.sendContainerClickPacket(containerId, 11, 0);
            }
         }
      }
   }

   private void sendContainerClickPacket(int idx, int index, int offset) {
      ServerboundContainerClickPacket serverboundContainerClickPacket = new ServerboundContainerClickPacket(
         idx, 0, (short)index, (byte)offset, ContainerInput.PICKUP, new Int2ObjectOpenHashMap(), HashedStack.EMPTY
      );
      ClientPacketListener connection = MinecraftAccessor.getInstance().getConnection();
      if (connection != null) {
         connection.send(serverboundContainerClickPacket);
      }
   }


   public static enum AuctionMacroState {
      Buying,
      Idle;

      public static final EnumEntries ENTRIES = EnumEntriesKt.enumEntries(values());




   }
}
