package zip.nebula.client;

import net.fabricmc.api.ClientModInitializer;

/**
 * Standard Fabric client entrypoint for ReNebula.
 */
public final class ReNebulaEntrypoint implements ClientModInitializer {
   @Override
   public void onInitializeClient() {
      NebulaClient.INSTANCE.earlyLoad();
   }
}
