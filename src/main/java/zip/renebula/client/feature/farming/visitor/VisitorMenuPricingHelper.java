package zip.renebula.client.feature.farming.visitor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map.Entry;
import java.util.Map;
import java.util.Set;
import kotlin.Pair;
import kotlin.ResultKt;
import kotlin.TuplesKt;
import kotlin.Unit;
import kotlin.collections.CollectionsKt;
import kotlin.collections.MapsKt;
import kotlin.coroutines.Continuation;
import kotlin.coroutines.intrinsics.IntrinsicsKt;
import kotlin.coroutines.jvm.internal.Boxing;
import kotlin.coroutines.jvm.internal.DebugProbesKt;
import kotlin.coroutines.jvm.internal.SuspendLambda;
import kotlin.jvm.functions.Function2;
import kotlin.ranges.RangesKt;
import kotlin.text.StringsKt;
import kotlinx.coroutines.CancellableContinuation;
import kotlinx.coroutines.CancellableContinuationImpl;
import kotlinx.coroutines.CoroutineScope;
import zip.renebula.client.core.MacroBase;
import zip.renebula.client.core.MacroLifecycleManager;
import zip.renebula.client.core.NebulaRuntime;
import zip.renebula.client.event.ChatEvents.ChatEvent;
import zip.renebula.client.feature.farming.VisitorMenuParser;
import zip.renebula.client.feature.farming.VisitorsMacroFeature;
import zip.renebula.client.network.http.BazaarPriceService;
import zip.renebula.client.network.http.SkyBlockItemApiClient;
import zip.renebula.client.network.telemetry.MacroStatsTracker;
import zip.renebula.client.util.kotlin.CoroutineUtils;
import zip.renebula.client.util.kotlin.KotlinResultUtils;
import zip.renebula.client.util.text.NebulaChatLogger;

public final class VisitorMenuPricingHelper {
    private static final double DEFAULT_COPPER_COIN_VALUE = 2000.0;
    private static final Map<String, String> ITEM_NAME_ALIASES = buildItemNameAliases();

    private VisitorMenuPricingHelper() {
    }

    private static Map<String, String> buildItemNameAliases() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("wheat", "WHEAT");
        m.put("carrot", "CARROT_ITEM");
        m.put("potato", "POTATO_ITEM");
        m.put("pumpkin", "PUMPKIN");
        m.put("melon", "MELON");
        m.put("melon slice", "MELON");
        m.put("red mushroom", "RED_MUSHROOM");
        m.put("brown mushroom", "BROWN_MUSHROOM");
        m.put("cocoa beans", "INK_SACK:3");
        m.put("cactus", "CACTUS");
        m.put("sugar cane", "SUGAR_CANE");
        m.put("nether wart", "NETHER_STALK");
        m.put("seeds", "SEEDS");
        m.put("mutton", "MUTTON");
        m.put("raw porkchop", "PORK");
        m.put("raw rabbit", "RABBIT");
        m.put("dandelion", "YELLOW_FLOWER");
        m.put("poppy", "RED_ROSE");
        m.put("sunflower", "DOUBLE_PLANT");
        m.put("moonflower", "MOONFLOWER");
        m.put("wild rose", "WILD_ROSE");
        m.put("hay bale", "HAY_BLOCK");
        m.put("enchanted hay bale", "ENCHANTED_HAY_BLOCK");
        m.put("tightly-tied hay bale", "TIGHTLY_TIED_HAY_BALE");
        m.put("enchanted bread", "ENCHANTED_BREAD");
        m.put("enchanted seeds", "ENCHANTED_SEEDS");
        m.put("box of seeds", "BOX_OF_SEEDS");
        m.put("enchanted carrot", "ENCHANTED_CARROT");
        m.put("enchanted golden carrot", "ENCHANTED_GOLDEN_CARROT");
        m.put("enchanted potato", "ENCHANTED_POTATO");
        m.put("enchanted baked potato", "ENCHANTED_BAKED_POTATO");
        m.put("enchanted pumpkin", "ENCHANTED_PUMPKIN");
        m.put("polished pumpkin", "POLISHED_PUMPKIN");
        m.put("enchanted melon", "ENCHANTED_MELON");
        m.put("enchanted melon slice", "ENCHANTED_MELON");
        m.put("enchanted melon block", "ENCHANTED_MELON_BLOCK");
        m.put("enchanted glistering melon", "ENCHANTED_GLISTERING_MELON");
        m.put("enchanted red mushroom", "ENCHANTED_RED_MUSHROOM");
        m.put("enchanted brown mushroom", "ENCHANTED_BROWN_MUSHROOM");
        m.put("enchanted red mushroom block", "ENCHANTED_HUGE_MUSHROOM_2");
        m.put("enchanted brown mushroom block", "ENCHANTED_HUGE_MUSHROOM_1");
        m.put("enchanted cocoa beans", "ENCHANTED_COCOA");
        m.put("enchanted cookie", "ENCHANTED_COOKIE");
        m.put("enchanted cactus green", "ENCHANTED_CACTUS_GREEN");
        m.put("enchanted cactus", "ENCHANTED_CACTUS");
        m.put("enchanted sugar", "ENCHANTED_SUGAR");
        m.put("enchanted sugar cane", "ENCHANTED_SUGAR_CANE");
        m.put("enchanted nether wart", "ENCHANTED_NETHER_STALK");
        m.put("mutant nether wart", "MUTANT_NETHER_STALK");
        m.put("enchanted mutton", "ENCHANTED_MUTTON");
        m.put("enchanted cooked mutton", "ENCHANTED_COOKED_MUTTON");
        m.put("enchanted pork", "ENCHANTED_PORK");
        m.put("enchanted grilled pork", "ENCHANTED_GRILLED_PORK");
        m.put("enchanted dandelion", "ENCHANTED_DANDELION");
        m.put("enchanted poppy", "ENCHANTED_POPPY");
        m.put("enchanted sunflower", "ENCHANTED_SUNFLOWER");
        m.put("compacted sunflower", "COMPACTED_SUNFLOWER");
        m.put("enchanted moonflower", "ENCHANTED_MOONFLOWER");
        m.put("compacted moonflower", "COMPACTED_MOONFLOWER");
        m.put("enchanted wild rose", "ENCHANTED_WILD_ROSE");
        m.put("compacted wild rose", "COMPACTED_WILD_ROSE");
        m.put("compost", "COMPOST");
        m.put("compost bundle", "COMPOST_BUNDLE");
        m.put("cropie", "CROPIE");
        m.put("squash", "SQUASH");
        m.put("fermento", "FERMENTO");
        m.put("condensed fermento", "CONDENSED_FERMENTO");
        m.put("overgrown grass", "OVERGROWN_GRASS");
        m.put("green bandana", "GREEN_BANDANA");
        m.put("flowering bouquet", "FLOWERING_BOUQUET");
        m.put("music rune i", "RUNE_MUSIC_1");
        return m;
    }

    public static Object requestOfferPricingRpc(List requiredNames, List rewardLookupKeys, Continuation continuation) {
        if (SkyBlockItemApiClient.INSTANCE.isActive() && BazaarPriceService.INSTANCE.isEntry()) {
            return resolveOfferRequirementsLocally(requiredNames, rewardLookupKeys);
        }
        CancellableContinuationImpl cancellable = new CancellableContinuationImpl(
            IntrinsicsKt.intercepted(continuation),
            1
        );
        cancellable.initCancellability();
        CoroutineUtils.launch(
            NebulaRuntime.getCLIENT_SCOPE(),
            new LocalPricingLoadTask(requiredNames, rewardLookupKeys, cancellable, null)
        );
        Object result = cancellable.getResult();
        if (result == IntrinsicsKt.getCOROUTINE_SUSPENDED()) {
            DebugProbesKt.probeCoroutineSuspended(continuation);
        }
        return result;
    }

    public static VisitorOfferRequirements resolveOfferRequirementsLocally(List requiredNames, List rewardLookupKeys) {
        List<VisitorOfferRequirements.VisitorRequiredItem> resolvedRequired = new ArrayList<>(requiredNames.size());
        for (Object nameObj : requiredNames) {
            String rawName = nameObj != null ? nameObj.toString() : "";
            String itemId = resolveSkyblockItemId(rawName);
            double buyPrice = itemId.isEmpty() ? Double.POSITIVE_INFINITY : resolveItemUnitPrice(itemId, true);
            if (!Double.isFinite(buyPrice) || buyPrice <= 0.0) {
                resolvedRequired.add(new VisitorOfferRequirements.VisitorRequiredItem("", Double.POSITIVE_INFINITY));
            } else {
                resolvedRequired.add(new VisitorOfferRequirements.VisitorRequiredItem(itemId, buyPrice));
            }
        }
        List<Double> resolvedRewards = new ArrayList<>(rewardLookupKeys.size());
        for (Object keyObj : rewardLookupKeys) {
            String rawKey = keyObj != null ? keyObj.toString() : "";
            if ("Copper".equalsIgnoreCase(rawKey)) {
                resolvedRewards.add(Double.valueOf(resolveCopperUnitValue()));
            } else {
                String rewardId = resolveSkyblockItemId(rawKey);
                double sellPrice = rewardId.isEmpty() ? Double.NaN : resolveItemUnitPrice(rewardId, false);
                resolvedRewards.add(Double.valueOf(Double.isFinite(sellPrice) && sellPrice >= 0.0 ? sellPrice : Double.NaN));
            }
        }
        return new VisitorOfferRequirements(resolvedRequired, resolvedRewards);
    }

    public static String resolveSkyblockItemId(String rawDisplayName) {
        if (rawDisplayName == null) {
            return "";
        }
        String cleaned = NebulaRuntime.parseTextSecondary(rawDisplayName).trim();
        if (cleaned.isEmpty()) {
            return "";
        }
        String lower = cleaned.toLowerCase(Locale.ROOT);
        String alias = ITEM_NAME_ALIASES.get(lower);
        if (alias != null) {
            return alias;
        }
        SkyBlockItemApiClient.ApiItem apiItem = SkyBlockItemApiClient.INSTANCE.resolveSecondaryEntries(cleaned);
        if (apiItem != null && apiItem.getId() != null && !apiItem.getId().isEmpty()) {
            return apiItem.getId();
        }
        String enchantId = tryResolveEnchantmentBookId(cleaned);
        if (enchantId != null) {
            return enchantId;
        }
        String normalized = cleaned.toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        if (BazaarPriceService.INSTANCE.resolveEntry(normalized) != null
            || BazaarPriceService.INSTANCE.resolveSecondaryEntry(normalized) != null
            || SkyBlockItemApiClient.INSTANCE.resolveEntries(normalized) != null) {
            return normalized;
        }
        return "";
    }

    private static String tryResolveEnchantmentBookId(String cleaned) {
        int lastSpace = cleaned.lastIndexOf(' ');
        if (lastSpace <= 0 || lastSpace >= cleaned.length() - 1) {
            return null;
        }
        String roman = cleaned.substring(lastSpace + 1).trim();
        int level = parseRomanNumeral(roman);
        if (level <= 0) {
            return null;
        }
        String base = cleaned.substring(0, lastSpace).trim().toUpperCase(Locale.ROOT)
            .replace('-', '_')
            .replace(' ', '_');
        String candidate = "ENCHANTMENT_" + base + "_" + level;
        if (BazaarPriceService.INSTANCE.resolveEntry(candidate) != null
            || BazaarPriceService.INSTANCE.resolveSecondaryEntry(candidate) != null) {
            return candidate;
        }
        return null;
    }

    private static int parseRomanNumeral(String roman) {
        return switch (roman.toUpperCase(Locale.ROOT)) {
            case "I" -> 1;
            case "II" -> 2;
            case "III" -> 3;
            case "IV" -> 4;
            case "V" -> 5;
            case "VI" -> 6;
            case "VII" -> 7;
            case "VIII" -> 8;
            case "IX" -> 9;
            case "X" -> 10;
            default -> -1;
        };
    }

    private static double resolveItemUnitPrice(String itemId, boolean buying) {
        BazaarPriceService.Helper bz = BazaarPriceService.INSTANCE.resolveEntry(itemId);
        if (bz != null) {
            double primary = buying ? bz.getBuyPrice() : bz.getSellPrice();
            if (primary > 0.0) {
                return primary;
            }
            double secondary = buying ? bz.getSellPrice() : bz.getBuyPrice();
            if (secondary > 0.0) {
                return secondary;
            }
        }
        // Visitor required items can only be auto-bought via Bazaar; non-Bazaar items must stay unpriced (INFINITY)
        // so VisitorServiceWorkflowHelper cleanly refuses the visitor instead of failing /bz loops.
        if (buying) {
            return Double.NaN;
        }
        Long lbin = BazaarPriceService.INSTANCE.resolveSecondaryEntry(itemId);
        if (lbin != null && lbin.longValue() > 0L) {
            return (double) lbin.longValue();
        }
        Double npc = BazaarPriceService.INSTANCE.resolveAmount(itemId);
        if (npc != null && npc.doubleValue() > 0.0) {
            return npc.doubleValue();
        }
        return Double.NaN;
    }

    private static double resolveCopperUnitValue() {
        BazaarPriceService.Helper greenThumb = BazaarPriceService.INSTANCE.resolveEntry("ENCHANTMENT_GREEN_THUMB_1");
        if (greenThumb != null && greenThumb.getSellPrice() > 0.0) {
            return greenThumb.getSellPrice() / 1500.0;
        }
        return DEFAULT_COPPER_COIN_VALUE;
    }

    private static final class LocalPricingLoadTask extends SuspendLambda implements Function2<Object, Object, Object> {
        private final List requiredNames;
        private final List rewardLookupKeys;
        private final CancellableContinuation continuation;
        private int label;

        LocalPricingLoadTask(
            List requiredNames,
            List rewardLookupKeys,
            CancellableContinuation continuation,
            Continuation completion
        ) {
            super(2, completion);
            this.requiredNames = requiredNames;
            this.rewardLookupKeys = rewardLookupKeys;
            this.continuation = continuation;
        }

        @Override
        public Object invokeSuspend(Object obj) {
            Object coroutineSuspended = IntrinsicsKt.getCOROUTINE_SUSPENDED();
            try {
                switch (this.label) {
                    case 0 -> {
                        ResultKt.throwOnFailure(obj);
                        if (!BazaarPriceService.INSTANCE.isEntry()) {
                            this.label = 1;
                            if (BazaarPriceService.INSTANCE.executeAsyncAlt(this) == coroutineSuspended) {
                                return coroutineSuspended;
                            }
                        }
                        if (!SkyBlockItemApiClient.INSTANCE.isActive()) {
                            this.label = 2;
                            if (SkyBlockItemApiClient.executeAsync(SkyBlockItemApiClient.INSTANCE, this) == coroutineSuspended) {
                                return coroutineSuspended;
                            }
                        }
                    }
                    case 1 -> {
                        ResultKt.throwOnFailure(obj);
                        if (!SkyBlockItemApiClient.INSTANCE.isActive()) {
                            this.label = 2;
                            if (SkyBlockItemApiClient.executeAsync(SkyBlockItemApiClient.INSTANCE, this) == coroutineSuspended) {
                                return coroutineSuspended;
                            }
                        }
                    }
                    case 2 -> ResultKt.throwOnFailure(obj);
                    default -> throw new IllegalStateException("call to 'resume' before 'invoke' with coroutine");
                }
            } catch (Throwable ignored) {
                // Proceed with whatever partial caches are available so the visitor GUI never hangs.
            }
            if (this.continuation.isActive()) {
                VisitorOfferRequirements resolved = resolveOfferRequirementsLocally(
                    this.requiredNames,
                    this.rewardLookupKeys
                );
                this.continuation.resumeWith(KotlinResultUtils.of(resolved));
            }
            return Unit.INSTANCE;
        }

        @Override
        public Continuation create(Object obj, Continuation completion) {
            return new LocalPricingLoadTask(this.requiredNames, this.rewardLookupKeys, this.continuation, completion);
        }

        @Override
        public Object invoke(Object obj, Object obj2) {
            return ((LocalPricingLoadTask) this.create(obj, (Continuation) obj2)).invokeSuspend(Unit.INSTANCE);
        }
    }

    public static boolean applyFetchedOfferRequirements(
        VisitorRewardModel model,
        List requiredItems,
        List rewardLookupKeys,
        Map lookupMapAlt,
        double copperAmount,
        VisitorOfferRequirements offerReqs
    ) {
        if (offerReqs == null) {
            return requiredItems.isEmpty();
        }
        for (Object pairObj : CollectionsKt.zip(requiredItems, offerReqs.getItems())) {
            Pair pair = (Pair) pairObj;
            VisitorRewardModel.Item item = (VisitorRewardModel.Item) pair.component1();
            VisitorOfferRequirements.VisitorRequiredItem reqItem =
                (VisitorOfferRequirements.VisitorRequiredItem) pair.component2();
            if (!reqItem.getLabel().isEmpty()) {
                item.setPrice(reqItem.getDistance());
                item.setHypixelId(reqItem.getLabel());
            }
        }
        Map rewardPrices = MapsKt.toMap(CollectionsKt.zip(rewardLookupKeys, offerReqs.getItemsPrimary()));
        model.setLookupMap(buildResolvedRewardLookup(lookupMapAlt.keySet(), rewardPrices));
        double totalReward = computeTotalRewardValue(model, lookupMapAlt, rewardPrices, copperAmount);
        model.setDistance(totalReward);
        return true;
    }

    private static Map buildResolvedRewardLookup(Set rewardKeySet, Map rewardPrices) {
        int initialCapacity = RangesKt.coerceAtLeast(
            MapsKt.mapCapacity(CollectionsKt.collectionSizeOrDefault(rewardKeySet, 10)),
            16
        );
        Map resolvedLookup = new LinkedHashMap(initialCapacity);
        for (Object keyObj : rewardKeySet) {
            String key = (String) keyObj;
            Double rawPrice = (Double) rewardPrices.get(key);
            double validPrice = rawPrice != null && Double.isFinite(rawPrice) && rawPrice >= 0.0
                ? rawPrice.doubleValue()
                : Double.NaN;
            resolvedLookup.put(key, Boxing.boxDouble(validPrice));
        }
        return resolvedLookup;
    }

    private static double computeTotalRewardValue(
        VisitorRewardModel model,
        Map lookupMapAlt,
        Map rewardPrices,
        double copperAmount
    ) {
        Float coins = (Float) model.getAmount().get("Coins");
        double totalReward = coins != null ? (double) coins.floatValue() : 0.0;
        for (Object entryObj : lookupMapAlt.entrySet()) {
            Entry entry = (Entry) entryObj;
            String key = (String) entry.getKey();
            float qty = ((Number) entry.getValue()).floatValue();
            double unitPrice = ((Number) MapsKt.getValue(model.getLookupMap(), key)).doubleValue();
            if (!Double.isFinite(unitPrice)) {
                return Double.NaN;
            }
            totalReward += (double) qty * unitPrice;
        }
        if (Double.isFinite(totalReward) && copperAmount > 0.0) {
            Double copperPrice = (Double) rewardPrices.get("Copper");
            if (copperPrice != null && Double.isFinite(copperPrice) && copperPrice >= 0.0) {
                totalReward += copperAmount * copperPrice.doubleValue();
            } else {
                return Double.NaN;
            }
        }
        return totalReward;
    }

    public static void onChatReceive(VisitorMenuParser parser, ChatEvent.Receive receive) {
        VisitorRewardModel model = VisitorMenuParser.visitorRewardModel;
        if (model == null) {
            return;
        }
        String plain = NebulaRuntime.parseTextSecondary(receive.getMessage().getString());
        if (plain.startsWith("OFFER ACCEPTED with " + model.getName() + " (")) {
            beginAcceptedRewardCapture(model);
            return;
        }
        if (!VisitorMenuParser.enabledSecondary) {
            return;
        }
        if (plain.startsWith("    ") && !StringsKt.isBlank(plain)) {
            appendCapturedRewardLine(parser, model, plain);
        } else if (StringsKt.isBlank(plain) && !model.getAmount().isEmpty()) {
            finalizeCapturedRewards(model);
        }
    }

    private static void beginAcceptedRewardCapture(VisitorRewardModel model) {
        model.setAmount(MapsKt.emptyMap());
        VisitorMenuParser.enabledSecondary = true;
        MacroBase activeMacro = MacroLifecycleManager.INSTANCE.getActiveMacro();
        if (activeMacro == null) {
            return;
        }
        MacroStatsTracker sessionStats = activeMacro.getSessionStats();
        if (sessionStats == null) {
            return;
        }
        MacroStatsTracker.NamedEntry servedEntry = sessionStats.getText("Visitors Served");
        if (servedEntry != null) {
            servedEntry.applyDistance(1.0);
        }
    }

    private static void appendCapturedRewardLine(VisitorMenuParser parser, VisitorRewardModel model, String plain) {
        Pair parsed = parser.parseText(plain);
        if (parsed == null) {
            return;
        }
        String rewardName = (String) parsed.component1();
        float delta = ((Number) parsed.component2()).floatValue();
        Float existing = (Float) model.getAmount().get(rewardName);
        float base = existing != null ? existing.floatValue() : 0.0F;
        model.setAmount(MapsKt.plus(model.getAmount(), TuplesKt.to(rewardName, base + delta)));
    }

    private static void finalizeCapturedRewards(VisitorRewardModel model) {
        VisitorMenuParser.visitorRewardModel = null;
        VisitorMenuParser.enabledSecondary = false;
        MacroBase activeMacro = MacroLifecycleManager.INSTANCE.getActiveMacro();
        if (activeMacro == null) {
            return;
        }
        MacroStatsTracker statsTracker = activeMacro.getSessionStats();
        if (statsTracker == null) {
            return;
        }
        for (Object entryObj : model.getLookupMapAlt().entrySet()) {
            Entry entry = (Entry) entryObj;
            String key = (String) entry.getKey();
            float qty = ((Number) entry.getValue()).floatValue();
            statsTracker.getText("Visitor Item: " + key).applyDistance((double) qty);
        }
        NebulaChatLogger.logText(
            VisitorsMacroFeature.INSTANCE.getMacroName(),
            "Received rewards from " + model.getName() + ": " + model.getAmount()
        );
        CoroutineUtils.launch(
            NebulaRuntime.getCLIENT_SCOPE(),
            new VisitorMenuParser.RewardPricingTask(model, statsTracker, null)
        );
    }

    public static void recordPricedRewardStats(VisitorRewardModel model, MacroStatsTracker statsTracker) {
        for (Object entryObj : model.getLookupMapAlt().entrySet()) {
            Entry entry = (Entry) entryObj;
            String key = (String) entry.getKey();
            float qty = ((Number) entry.getValue()).floatValue();
            Double unitPrice = (Double) model.getLookupMap().get(key);
            if (unitPrice != null && Math.abs(unitPrice.doubleValue()) <= Double.MAX_VALUE) {
                statsTracker.getText("Visitor Item Value: " + key)
                    .applyDistance(unitPrice.doubleValue() * (double) qty);
            }
        }
        double rewardTotal = model.getDistance();
        double costTotal = model.getDistanceAlt();
        if (Math.abs(rewardTotal) <= Double.MAX_VALUE && Math.abs(costTotal) <= Double.MAX_VALUE) {
            statsTracker.getText("Visitor Profit").applyDistance(rewardTotal - costTotal);
        } else {
            statsTracker.getText("Unpriced Visitor Offers").applyDistance(1.0);
            NebulaChatLogger.logText(
                VisitorsMacroFeature.INSTANCE.getMacroName(),
                "Unpriced offer from " + model.getName() + ": item cost=" + costTotal + ", reward value=" + rewardTotal
            );
        }
    }
}
