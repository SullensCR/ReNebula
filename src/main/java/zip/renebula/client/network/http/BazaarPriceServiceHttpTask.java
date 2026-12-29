package zip.renebula.client.network.http;

import io.ktor.client.HttpClient;
import io.ktor.client.request.HttpRequestBuilder;
import io.ktor.client.request.HttpRequestKt;
import io.ktor.client.request.UtilsKt;
import io.ktor.client.statement.HttpResponse;
import io.ktor.client.statement.HttpStatement;
import io.ktor.http.HttpMethod;
import io.ktor.http.HttpStatusCodeKt;
import java.util.LinkedHashMap;
import java.util.Map;
import kotlin.ResultKt;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlin.coroutines.intrinsics.IntrinsicsKt;
import kotlin.coroutines.jvm.internal.SpillingKt;
import kotlin.coroutines.jvm.internal.SuspendLambda;
import kotlin.jvm.functions.Function1;
import kotlinx.serialization.json.Json;
import kotlinx.serialization.json.JsonElement;
import kotlinx.serialization.json.JsonElementKt;
import kotlinx.serialization.json.JsonObject;
import kotlinx.serialization.json.JsonPrimitive;
import zip.renebula.client.core.NebulaRuntime;
import zip.renebula.client.util.kotlin.KotlinReflectBridge;

public final class BazaarPriceServiceHttpTask extends SuspendLambda implements Function1<Object, Object> {
    private static final String BAZAAR_URL = "https://api.hypixel.net/v2/skyblock/bazaar";

    public Object state;
    public Object secondaryState;
    public Object altState;
    public Object fallbackState;
    public Object extraState;
    public Object auxState;
    public Object extendedState;
    public Object deferredState;
    public Object pendingState;
    public int label;

    public BazaarPriceServiceHttpTask(Continuation continuation) {
        super(1, continuation);
    }

    @Override
    public final Object invokeSuspend(Object obj) {
        Object coroutineSuspended = IntrinsicsKt.getCOROUTINE_SUSPENDED();
        BazaarPriceService bazaarPriceService;
        String url;
        Json json;
        Object bodyTextObj;

        if (this.label == 2) {
            json = (Json) this.altState;
            ResultKt.throwOnFailure(obj);
            bodyTextObj = obj;
        } else {
            Object responseObj;
            if (this.label == 0) {
                ResultKt.throwOnFailure(obj);
                bazaarPriceService = BazaarPriceService.INSTANCE;
                url = BAZAAR_URL;
                HttpClient httpClient = NebulaRuntime.getHTTP_CLIENT();
                HttpRequestBuilder requestBuilder = buildGetRequest(url);
                HttpStatement statement = new HttpStatement(requestBuilder, httpClient);
                this.state = SpillingKt.nullOutSpilledVariable(bazaarPriceService);
                this.secondaryState = SpillingKt.nullOutSpilledVariable(url);
                this.altState = SpillingKt.nullOutSpilledVariable(httpClient);
                this.fallbackState = SpillingKt.nullOutSpilledVariable(url);
                this.extraState = SpillingKt.nullOutSpilledVariable(httpClient);
                this.auxState = SpillingKt.nullOutSpilledVariable(httpClient);
                this.extendedState = SpillingKt.nullOutSpilledVariable(requestBuilder);
                this.deferredState = SpillingKt.nullOutSpilledVariable(httpClient);
                this.pendingState = SpillingKt.nullOutSpilledVariable(requestBuilder);
                this.label = 1;
                responseObj = statement.execute(this);
                if (responseObj == coroutineSuspended) {
                    return coroutineSuspended;
                }
            } else if (this.label == 1) {
                url = (String) this.secondaryState;
                bazaarPriceService = (BazaarPriceService) this.state;
                ResultKt.throwOnFailure(obj);
                responseObj = obj;
            } else {
                throw new IllegalStateException("call to 'resume' before 'invoke' with coroutine");
            }

            HttpResponse httpResponse = (HttpResponse) responseObj;
            if (!HttpStatusCodeKt.isSuccess(httpResponse.getStatus())) {
                throw new IllegalStateException("HTTP " + httpResponse.getStatus().getValue());
            }

            json = NebulaRuntime.getJSON();
            this.state = SpillingKt.nullOutSpilledVariable(bazaarPriceService);
            this.secondaryState = SpillingKt.nullOutSpilledVariable(url);
            this.altState = json;
            this.fallbackState = SpillingKt.nullOutSpilledVariable(httpResponse);
            this.extraState = null;
            this.auxState = null;
            this.extendedState = null;
            this.deferredState = null;
            this.pendingState = null;
            this.label = 2;
            bodyTextObj = KotlinReflectBridge.HttpResponseKt_bodyAsText$default(httpResponse, null, this, 1, null);
            if (bodyTextObj == coroutineSuspended) {
                return coroutineSuspended;
            }
        }

        return parseHypixelBazaarJson((String) bodyTextObj);
    }

    public static Map<String, BazaarPriceService.Helper> parseHypixelBazaarJson(String bodyText) {
        JsonObject root = JsonElementKt.getJsonObject(NebulaRuntime.getJSON().parseToJsonElement(bodyText));
        JsonElement productsElem = root.get("products");
        if (!(productsElem instanceof JsonObject productsObj)) {
            return new LinkedHashMap<>();
        }
        Map<String, BazaarPriceService.Helper> result = new LinkedHashMap<>(Math.max(16, productsObj.size() * 2));
        for (Map.Entry<String, JsonElement> entry : productsObj.entrySet()) {
            if (!(entry.getValue() instanceof JsonObject productObj)) {
                continue;
            }
            JsonElement qsElem = productObj.get("quick_status");
            JsonObject priceSource = qsElem instanceof JsonObject qsObj ? qsObj : productObj;
            double buyPrice = readJsonDouble(priceSource, "buyPrice");
            double sellPrice = readJsonDouble(priceSource, "sellPrice");
            if (buyPrice > 0.0 || sellPrice > 0.0) {
                result.put(entry.getKey(), new BazaarPriceService.Helper(3, buyPrice, sellPrice, null));
            }
        }
        return result;
    }

    private static double readJsonDouble(JsonObject obj, String key) {
        JsonElement elem = obj.get(key);
        if (elem instanceof JsonPrimitive prim) {
            Double parsed = JsonElementKt.getDoubleOrNull(prim);
            if (parsed != null && Double.isFinite(parsed.doubleValue()) && parsed.doubleValue() > 0.0) {
                return parsed.doubleValue();
            }
        }
        return 0.0;
    }

    private static HttpRequestBuilder buildGetRequest(String url) {
        HttpRequestBuilder requestBuilder = new HttpRequestBuilder();
        HttpRequestKt.url(requestBuilder, url);
        requestBuilder.setMethod(HttpMethod.Get);
        return requestBuilder;
    }

    @Override
    public final Continuation create(Continuation continuation) {
        return new BazaarPriceServiceHttpTask(continuation);
    }

    public final Object invokeCoroutine(Continuation continuation) {
        return ((BazaarPriceServiceHttpTask) this.create(continuation)).invokeSuspend(Unit.INSTANCE);
    }

    @Override
    public Object invoke(Object obj) {
        return this.invokeCoroutine((Continuation) obj);
    }
}
