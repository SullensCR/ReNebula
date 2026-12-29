package zip.renebula.client.network.http;

import com.github.benmanes.caffeine.cache.Cache;
import io.ktor.client.HttpClient;
import io.ktor.client.request.HttpRequestBuilder;
import io.ktor.client.request.HttpRequestKt;
import io.ktor.client.request.UtilsKt;
import io.ktor.client.statement.HttpResponse;
import io.ktor.client.statement.HttpStatement;
import io.ktor.http.ContentType.Application;
import io.ktor.http.HttpMessagePropertiesKt;
import io.ktor.http.HttpMethod;
import io.ktor.http.HttpStatusCodeKt;
import io.ktor.http.content.NullBody;
import io.ktor.http.content.OutgoingContent;
import io.ktor.util.reflect.TypeInfo;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import kotlin.Pair;
import kotlin.ResultKt;
import kotlin.Unit;
import kotlin.collections.CollectionsKt;
import kotlin.coroutines.Continuation;
import kotlin.coroutines.intrinsics.IntrinsicsKt;
import kotlin.coroutines.jvm.internal.ContinuationImpl;
import kotlin.coroutines.jvm.internal.SpillingKt;
import kotlin.coroutines.jvm.internal.SuspendLambda;
import kotlin.jvm.functions.Function2;
import kotlin.jvm.internal.Reflection;
import kotlin.jvm.internal.StringCompanionObject;
import kotlin.reflect.KClass;
import kotlin.reflect.KType;
import kotlinx.coroutines.CoroutineScope;
import kotlinx.coroutines.CoroutineScopeKt;
import kotlinx.coroutines.Deferred;
import kotlinx.serialization.DeserializationStrategy;
import kotlinx.serialization.SerializationStrategy;
import kotlinx.serialization.builtins.BuiltinSerializersKt;
import kotlinx.serialization.json.Json;
import kotlinx.serialization.json.JsonElement;
import kotlinx.serialization.json.JsonElementKt;
import kotlinx.serialization.json.JsonObject;
import kotlinx.serialization.json.JsonPrimitive;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.item.ItemStack;
import zip.renebula.client.NebulaClient;
import zip.renebula.client.core.NebulaRuntime;
import zip.renebula.client.skyblock.item.HypixelItemNbtParser;
import zip.renebula.client.skyblock.item.SkyBlockItemUtils;
import zip.renebula.client.util.kotlin.CoroutineUtils;
import zip.renebula.client.util.kotlin.KotlinReflectBridge;

public final class BazaarPriceFetcher {
    private static final String COFL_BIN_URL_PREFIX = "https://sky.coflnet.com/api/item/price/";
    private static final java.net.http.HttpClient COFL_HTTP = java.net.http.HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(3))
        .build();

    private BazaarPriceFetcher() {
    }

    static Object executeBazaarAsync(BazaarPriceService service, Continuation continuation) {
        AltAsyncContinuation cont = unwrapAltContinuation(service, continuation);
        Object result = cont.result;
        Object coroutineSuspended = IntrinsicsKt.getCOROUTINE_SUSPENDED();
        Object obj;
        switch (cont.count) {
            case 0:
                ResultKt.throwOnFailure(result);
                cont.count = 1;
                obj = BazaarPriceService.entry.executeAsync(cont);
                if (obj == coroutineSuspended) {
                    return coroutineSuspended;
                }
                break;
            case 1:
                ResultKt.throwOnFailure(result);
                obj = result;
                break;
            default:
                throw new IllegalStateException("call to 'resume' before 'invoke' with coroutine");
        }
        return Boolean.valueOf(obj != null);
    }

    static Object executeLowestBinAsync(BazaarPriceService service, Continuation continuation) {
        SecondaryAsyncContinuation cont = unwrapSecondaryContinuation(service, continuation);
        Object result = cont.result;
        Object coroutineSuspended = IntrinsicsKt.getCOROUTINE_SUSPENDED();
        Object obj;
        switch (cont.count) {
            case 0:
                ResultKt.throwOnFailure(result);
                cont.count = 1;
                obj = BazaarPriceService.secondaryEntry.executeAsync(cont);
                if (obj == coroutineSuspended) {
                    return coroutineSuspended;
                }
                break;
            case 1:
                ResultKt.throwOnFailure(result);
                obj = result;
                break;
            default:
                throw new IllegalStateException("call to 'resume' before 'invoke' with coroutine");
        }
        return Boolean.valueOf(obj != null);
    }

    static Object executeBothAsync(Continuation continuation) {
        return CoroutineScopeKt.coroutineScope(new AsyncTask(null), continuation);
    }

    static Object executeBatchAsync(BazaarPriceService service, List items, Continuation continuation) {
        FallbackAsyncContinuation cont = unwrapFallbackContinuation(service, continuation);
        Object result = cont.result;
        Object coroutineSuspended = IntrinsicsKt.getCOROUTINE_SUSPENDED();
        List resolvedKeys;
        List missingKeys;
        Iterator chunkIterator;
        Iterator pairIterator;

        switch (cont.count) {
            case 0:
                ResultKt.throwOnFailure(result);
                resolvedKeys = resolveItemKeys(items);
                missingKeys = filterUncachedKeys(resolvedKeys, BazaarPriceService.cache);
                chunkIterator = CollectionsKt.chunked(missingKeys, 100).iterator();
                if (!chunkIterator.hasNext()) {
                    return lookupCachedSnapshots(resolvedKeys, BazaarPriceService.cache);
                }
                List firstChunk = (List) chunkIterator.next();
                saveBatchState(cont, items, resolvedKeys, missingKeys, chunkIterator, firstChunk);
                Object firstBatch = fetchItemPricesAsync(service, firstChunk, cont);
                if (firstBatch == coroutineSuspended) {
                    return coroutineSuspended;
                }
                pairIterator = CollectionsKt.zip(firstChunk, (List) firstBatch).iterator();
                break;
            case 1:
                List activeChunk = (List) cont.extraState;
                chunkIterator = (Iterator) cont.fallbackState;
                missingKeys = (List) cont.altState;
                resolvedKeys = (List) cont.secondaryState;
                items = (List) cont.state;
                ResultKt.throwOnFailure(result);
                pairIterator = CollectionsKt.zip(activeChunk, (List) result).iterator();
                break;
            default:
                throw new IllegalStateException("call to 'resume' before 'invoke' with coroutine");
        }

        while (true) {
            cacheBatchResults(pairIterator, BazaarPriceService.cache);
            if (!chunkIterator.hasNext()) {
                return lookupCachedSnapshots(resolvedKeys, BazaarPriceService.cache);
            }
            List nextChunk = (List) chunkIterator.next();
            saveBatchState(cont, items, resolvedKeys, missingKeys, chunkIterator, nextChunk);
            Object nextBatch = fetchItemPricesAsync(service, nextChunk, cont);
            if (nextBatch == coroutineSuspended) {
                return coroutineSuspended;
            }
            pairIterator = CollectionsKt.zip(nextChunk, (List) nextBatch).iterator();
        }
    }

    static Object fetchItemPricesAsync(BazaarPriceService service, List itemKeys, Continuation continuation) {
        AsyncContinuation cont = unwrapFetchContinuation(service, continuation);
        Object result = cont.result;
        Object coroutineSuspended = IntrinsicsKt.getCOROUTINE_SUSPENDED();

        switch (cont.count) {
            case 0:
                ResultKt.throwOnFailure(result);
                if (!service.isEntry()) {
                    cont.state = itemKeys;
                    cont.count = 1;
                    Object loaded = executeBothAsync(cont);
                    if (loaded == coroutineSuspended) {
                        return coroutineSuspended;
                    }
                }
                break;
            case 1:
                itemKeys = (List) cont.state;
                ResultKt.throwOnFailure(result);
                break;
            default:
                throw new IllegalStateException("call to 'resume' before 'invoke' with coroutine");
        }

        List<BazaarItemMetadataDtos.SecondaryHelper> resolved = new ArrayList<>(itemKeys.size());
        for (Object keyObj : itemKeys) {
            resolved.add(resolveLocalItemPrice((String) keyObj));
        }
        return resolved;
    }

    public static BazaarItemMetadataDtos.SecondaryHelper resolveLocalItemPrice(String encodedItemKey) {
        if (encodedItemKey == null || encodedItemKey.isEmpty()) {
            return null;
        }
        DecodedNbtItem decoded = decodeItemKey(encodedItemKey);
        if (decoded == null || decoded.itemId == null || decoded.itemId.isEmpty()) {
            return null;
        }
        String itemId = decoded.itemId;
        String itemName = decoded.itemName != null && !decoded.itemName.isEmpty() ? decoded.itemName : itemId;
        long nowMs = System.currentTimeMillis();

        BazaarPriceService.Helper bz = BazaarPriceService.INSTANCE.resolveEntry(itemId);
        if (bz != null && (bz.getSellPrice() > 0.0 || bz.getBuyPrice() > 0.0)) {
            long unitSell = Math.round(bz.getSellPrice() > 0.0 ? bz.getSellPrice() : bz.getBuyPrice());
            long unitBuy = Math.round(bz.getBuyPrice() > 0.0 ? bz.getBuyPrice() : bz.getSellPrice());
            return buildHelper(itemId, itemName, decoded.itemUuid, unitBuy, unitSell, null, null, null, Boolean.TRUE, nowMs);
        }

        Long cachedLbin = BazaarPriceService.INSTANCE.resolveSecondaryEntry(itemId);
        CoflBinQuote cofl = fetchCoflBinQuote(itemId);
        Long lbin = cofl != null && cofl.lowest != null ? cofl.lowest : cachedLbin;
        Long secondLbin = cofl != null ? cofl.secondLowest : null;
        String auctionUuid = cofl != null ? cofl.uuid : null;

        if (lbin != null && lbin.longValue() > 0L) {
            long suggested = lbin.longValue() > 1000L ? lbin.longValue() - 1000L : lbin.longValue();
            return buildHelper(
                itemId,
                itemName,
                decoded.itemUuid,
                Long.valueOf(suggested),
                lbin,
                lbin,
                auctionUuid,
                secondLbin,
                Boolean.valueOf(cofl != null && cofl.lowest != null),
                nowMs
            );
        }

        Double npc = BazaarPriceService.INSTANCE.resolveAmount(itemId);
        if (npc != null && npc.doubleValue() > 0.0) {
            long npcRounded = Math.round(npc.doubleValue());
            return buildHelper(itemId, itemName, decoded.itemUuid, npcRounded, npcRounded, null, null, null, Boolean.FALSE, nowMs);
        }
        return null;
    }

    private static BazaarItemMetadataDtos.SecondaryHelper buildHelper(
        String itemId,
        String itemName,
        String itemUuid,
        Long price,
        Long estimate,
        Long lbin,
        String lbinAuctionId,
        Long secondLbin,
        Boolean confident,
        long evaluatedAtMs
    ) {
        return new BazaarItemMetadataDtos.SecondaryHelper(
            0x1FFFF,
            itemId,
            itemName,
            itemUuid,
            price,
            estimate,
            estimate,
            null,
            null,
            lbin,
            lbinAuctionId,
            secondLbin,
            Boolean.valueOf(lbin != null),
            null,
            null,
            Boolean.FALSE,
            confident,
            Long.valueOf(evaluatedAtMs),
            null
        );
    }

    private static DecodedNbtItem decodeItemKey(String encodedItemKey) {
        try {
            byte[] raw = Base64.getDecoder().decode(encodedItemKey);
            CompoundTag root = NbtIo.readCompressed(new ByteArrayInputStream(raw), NbtAccounter.unlimitedHeap());
            Optional<ListTag> itemsOpt = root.getList("i");
            if (itemsOpt.isEmpty() || itemsOpt.get().isEmpty()) {
                return null;
            }
            Optional<CompoundTag> entryOpt = itemsOpt.get().getCompound(0);
            if (entryOpt.isEmpty()) {
                return null;
            }
            Optional<CompoundTag> tagOpt = entryOpt.get().getCompound("tag");
            if (tagOpt.isEmpty()) {
                return null;
            }
            CompoundTag tag = tagOpt.get();
            String itemId = null;
            String itemUuid = null;
            Optional<CompoundTag> extraOpt = tag.getCompound("ExtraAttributes");
            if (extraOpt.isPresent()) {
                CompoundTag extra = extraOpt.get();
                itemId = extra.getString("id").orElse(null);
                itemUuid = extra.getString("uuid").orElse(null);
            }
            String itemName = tag.getCompound("display")
                .flatMap(display -> display.getString("Name"))
                .orElse(itemId);
            return new DecodedNbtItem(itemId, itemName, itemUuid);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static CoflBinQuote fetchCoflBinQuote(String itemId) {
        try {
            String encodedId = URLEncoder.encode(itemId, StandardCharsets.UTF_8);
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(COFL_BIN_URL_PREFIX + encodedId + "/bin"))
                .timeout(Duration.ofSeconds(3))
                .header("User-Agent", "ReNebula/2.5.10")
                .GET()
                .build();
            java.net.http.HttpResponse<String> response = COFL_HTTP.send(request, BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                return null;
            }
            JsonElement parsed = NebulaRuntime.getJSON().parseToJsonElement(response.body());
            if (!(parsed instanceof JsonObject obj)) {
                return null;
            }
            Long lowest = readPositiveLong(obj, "lowest");
            Long secondLowest = readPositiveLong(obj, "secondLowest");
            String uuid = readNonEmptyString(obj, "uuid");
            if (lowest == null) {
                return null;
            }
            return new CoflBinQuote(lowest, secondLowest, uuid);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Long readPositiveLong(JsonObject obj, String key) {
        JsonElement elem = obj.get(key);
        if (elem instanceof JsonPrimitive prim) {
            Double value = JsonElementKt.getDoubleOrNull(prim);
            if (value != null && Double.isFinite(value.doubleValue()) && value.doubleValue() > 0.0) {
                long rounded = Math.round(value.doubleValue());
                return rounded > 0L ? Long.valueOf(rounded) : null;
            }
        }
        return null;
    }

    private static String readNonEmptyString(JsonObject obj, String key) {
        JsonElement elem = obj.get(key);
        if (elem instanceof JsonPrimitive prim && prim.isString()) {
            String content = prim.getContent();
            return content != null && !content.isEmpty() ? content : null;
        }
        return null;
    }

    private record DecodedNbtItem(String itemId, String itemName, String itemUuid) {
    }

    private record CoflBinQuote(Long lowest, Long secondLowest, String uuid) {
    }

    private static List<String> resolveItemKeys(List items) {
        List<String> keys = new ArrayList<>(CollectionsKt.collectionSizeOrDefault(items, 10));
        for (Object item : items) {
            ItemStack stack = (ItemStack) item;
            CompoundTag tag = SkyBlockItemUtils.resolveCompoundTag(stack);
            String key = tag != null
                ? HypixelItemNbtParser.resolveCount(tag.copy(), stack.getCount(), stack.getHoverName().getString())
                : null;
            keys.add(key);
        }
        return keys;
    }

    private static List<String> filterUncachedKeys(List<String> resolvedKeys, Cache cache) {
        List<String> missing = new ArrayList<>();
        for (Object keyObj : CollectionsKt.distinct(CollectionsKt.filterNotNull(resolvedKeys))) {
            String key = (String) keyObj;
            if (cache.getIfPresent(key) == null) {
                missing.add(key);
            }
        }
        return missing;
    }

    private static List<BazaarPriceService.SecondaryStateSnapshot> lookupCachedSnapshots(List resolvedKeys, Cache cache) {
        List<BazaarPriceService.SecondaryStateSnapshot> snapshots = new ArrayList<>(
            CollectionsKt.collectionSizeOrDefault(resolvedKeys, 10)
        );
        for (Object keyObj : resolvedKeys) {
            String key = (String) keyObj;
            BazaarPriceService.SecondaryStateSnapshot snapshot = null;
            if (key != null) {
                BazaarPriceDtos.Entry cached = (BazaarPriceDtos.Entry) cache.getIfPresent(key);
                if (cached != null) {
                    snapshot = cached.getEntry();
                }
            }
            snapshots.add(snapshot);
        }
        return snapshots;
    }

    @SuppressWarnings("unchecked")
    private static void cacheBatchResults(Iterator pairIterator, Cache cache) {
        while (pairIterator.hasNext()) {
            Pair pair = (Pair) pairIterator.next();
            String key = (String) pair.component1();
            BazaarItemMetadataDtos.SecondaryHelper dto = (BazaarItemMetadataDtos.SecondaryHelper) pair.component2();
            BazaarPriceService.SecondaryStateSnapshot snapshot = dto != null
                ? new BazaarPriceService.SecondaryStateSnapshot(
                    dto.getItemId(),
                    dto.getEstimate(),
                    dto.getPrice(),
                    dto.getLbin(),
                    dto.getExactVolume(),
                    dto.isConfident(),
                    dto.getLbinAuctionId()
                )
                : null;
            cache.put(key, new BazaarPriceDtos.Entry(snapshot));
        }
    }

    private static void saveBatchState(
        FallbackAsyncContinuation cont,
        List items,
        List resolvedKeys,
        List missingKeys,
        Iterator chunkIterator,
        List activeChunk
    ) {
        cont.state = SpillingKt.nullOutSpilledVariable(items);
        cont.secondaryState = resolvedKeys;
        cont.altState = SpillingKt.nullOutSpilledVariable(missingKeys);
        cont.fallbackState = chunkIterator;
        cont.extraState = activeChunk;
        cont.count = 1;
    }

    private static AltAsyncContinuation unwrapAltContinuation(BazaarPriceService service, Continuation continuation) {
        if (continuation instanceof AltAsyncContinuation existing && (existing.count & Integer.MIN_VALUE) != 0) {
            existing.count -= Integer.MIN_VALUE;
            return existing;
        }
        return new AltAsyncContinuation(service, continuation);
    }

    private static SecondaryAsyncContinuation unwrapSecondaryContinuation(
        BazaarPriceService service,
        Continuation continuation
    ) {
        if (continuation instanceof SecondaryAsyncContinuation existing && (existing.count & Integer.MIN_VALUE) != 0) {
            existing.count -= Integer.MIN_VALUE;
            return existing;
        }
        return new SecondaryAsyncContinuation(service, continuation);
    }

    private static FallbackAsyncContinuation unwrapFallbackContinuation(
        BazaarPriceService service,
        Continuation continuation
    ) {
        if (continuation instanceof FallbackAsyncContinuation existing && (existing.count & Integer.MIN_VALUE) != 0) {
            existing.count -= Integer.MIN_VALUE;
            return existing;
        }
        return new FallbackAsyncContinuation(service, continuation);
    }

    private static AsyncContinuation unwrapFetchContinuation(BazaarPriceService service, Continuation continuation) {
        if (continuation instanceof AsyncContinuation existing && (existing.count & Integer.MIN_VALUE) != 0) {
            existing.count -= Integer.MIN_VALUE;
            return existing;
        }
        return new AsyncContinuation(service, continuation);
    }

    public static final class AsyncContinuation extends ContinuationImpl {
        public Object state;
        public Object secondaryState;
        public Object altState;
        public Object fallbackState;
        public Object extraState;
        public Object auxState;
        public Object extendedState;
        public Object result;
        public final BazaarPriceService this$0;
        public int count;

        public AsyncContinuation(BazaarPriceService this0, Continuation continuation) {
            super(continuation);
            this.this$0 = this0;
        }

        @Override
        public final Object invokeSuspend(Object result2) {
            this.result = result2;
            this.count |= Integer.MIN_VALUE;
            return BazaarPriceService.executeAsync(this.this$0, null, this);
        }
    }

    public static final class SecondaryAsyncContinuation extends ContinuationImpl {
        public Object result;
        public final BazaarPriceService this$0;
        public int count;

        public SecondaryAsyncContinuation(BazaarPriceService this0, Continuation continuation) {
            super(continuation);
            this.this$0 = this0;
        }

        @Override
        public final Object invokeSuspend(Object result2) {
            this.result = result2;
            this.count |= Integer.MIN_VALUE;
            return this.this$0.executeAsyncSecondary(this);
        }
    }

    public static final class AltAsyncContinuation extends ContinuationImpl {
        public Object result;
        public final BazaarPriceService this$0;
        public int count;

        public AltAsyncContinuation(BazaarPriceService this0, Continuation continuation) {
            super(continuation);
            this.this$0 = this0;
        }

        @Override
        public final Object invokeSuspend(Object result2) {
            this.result = result2;
            this.count |= Integer.MIN_VALUE;
            return this.this$0.executeAsync(this);
        }
    }

    public static final class FallbackAsyncContinuation extends ContinuationImpl {
        public Object state;
        public Object secondaryState;
        public Object altState;
        public Object fallbackState;
        public Object extraState;
        public Object result;
        public final BazaarPriceService this$0;
        public int count;

        public FallbackAsyncContinuation(BazaarPriceService this0, Continuation continuation) {
            super(continuation);
            this.this$0 = this0;
        }

        @Override
        public final Object invokeSuspend(Object result2) {
            this.result = result2;
            this.count |= Integer.MIN_VALUE;
            return this.this$0.executeAsync(null, this);
        }
    }

    public static final class AsyncTask extends SuspendLambda implements Function2<Object, Object, Object> {
        public Object state;
        public boolean enabled;
        public int label;
        public Object receiver;

        public AsyncTask(Continuation continuation) {
            super(2, continuation);
        }

        @Override
        public final Object invokeSuspend(Object obj) {
            CoroutineScope receiver2 = (CoroutineScope) this.receiver;
            Object coroutineSuspended = IntrinsicsKt.getCOROUTINE_SUSPENDED();
            Deferred deferred;
            Object item;
            switch (this.label) {
                case 0:
                    ResultKt.throwOnFailure(obj);
                    deferred = CoroutineUtils.async(receiver2, new SecondaryAsyncTask(null));
                    this.receiver = SpillingKt.nullOutSpilledVariable(receiver2);
                    this.state = deferred;
                    this.label = 1;
                    item = BazaarPriceService.INSTANCE.executeAsyncSecondary(this);
                    if (item == coroutineSuspended) {
                        return coroutineSuspended;
                    }
                    break;
                case 1:
                    deferred = (Deferred) this.state;
                    ResultKt.throwOnFailure(obj);
                    item = obj;
                    break;
                case 2:
                    boolean enabled2 = this.enabled;
                    ResultKt.throwOnFailure(obj);
                    return Boolean.valueOf((Boolean) obj && enabled2);
                default:
                    throw new IllegalStateException("call to 'resume' before 'invoke' with coroutine");
            }

            boolean flag = (Boolean) item;
            this.receiver = SpillingKt.nullOutSpilledVariable(receiver2);
            this.state = SpillingKt.nullOutSpilledVariable(deferred);
            this.enabled = flag;
            this.label = 2;
            item = deferred.await(this);
            return item == coroutineSuspended ? coroutineSuspended : Boolean.valueOf((Boolean) item && flag);
        }

        @Override
        public final Continuation create(Object obj, Continuation continuation) {
            AsyncTask asyncTask = new AsyncTask(continuation);
            asyncTask.receiver = obj;
            return asyncTask;
        }

        public final Object invokeCoroutine(CoroutineScope scope, Continuation continuation) {
            return ((AsyncTask) this.create(scope, continuation)).invokeSuspend(Unit.INSTANCE);
        }

        @Override
        public Object invoke(Object obj, Object obj2) {
            return this.invokeCoroutine((CoroutineScope) obj, (Continuation) obj2);
        }

        public static final class SecondaryAsyncTask extends SuspendLambda implements Function2<Object, Object, Object> {
            public int label;

            public SecondaryAsyncTask(Continuation continuation) {
                super(2, continuation);
            }

            @Override
            public final Object invokeSuspend(Object obj) {
                Object coroutineSuspended = IntrinsicsKt.getCOROUTINE_SUSPENDED();
                switch (this.label) {
                    case 0:
                        ResultKt.throwOnFailure(obj);
                        this.label = 1;
                        Object item = BazaarPriceService.INSTANCE.executeAsync(this);
                        return item == coroutineSuspended ? coroutineSuspended : item;
                    case 1:
                        ResultKt.throwOnFailure(obj);
                        return obj;
                    default:
                        throw new IllegalStateException("call to 'resume' before 'invoke' with coroutine");
                }
            }

            @Override
            public final Continuation create(Object obj, Continuation continuation) {
                return new SecondaryAsyncTask(continuation);
            }

            public final Object invokeCoroutine(CoroutineScope scope, Continuation continuation) {
                return ((SecondaryAsyncTask) this.create(scope, continuation)).invokeSuspend(Unit.INSTANCE);
            }

            @Override
            public Object invoke(Object obj, Object obj2) {
                return this.invokeCoroutine((CoroutineScope) obj, (Continuation) obj2);
            }
        }
    }
}
