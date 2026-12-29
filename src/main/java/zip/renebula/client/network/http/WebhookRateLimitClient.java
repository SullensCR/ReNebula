package zip.renebula.client.network.http;

import androidx.compose.runtime.internal.StabilityInferred;
import io.ktor.client.HttpClient;
import io.ktor.client.plugins.HttpTimeoutConfig;
import io.ktor.client.plugins.HttpTimeoutKt;
import io.ktor.client.request.HttpRequestBuilder;
import io.ktor.client.request.HttpRequestKt;
import io.ktor.client.request.forms.FormBuilder;
import io.ktor.client.request.forms.FormDslKt;
import io.ktor.client.request.forms.FormPart;
import io.ktor.client.request.forms.MultiPartFormDataContent;
import io.ktor.client.statement.HttpResponse;
import io.ktor.client.statement.HttpStatement;
import io.ktor.http.ContentType;
import io.ktor.http.HeadersBuilder;
import io.ktor.http.HttpMessagePropertiesKt;
import io.ktor.http.HttpMethod;
import io.ktor.http.HttpStatusCodeKt;
import io.ktor.http.content.OutgoingContent;
import io.ktor.util.reflect.TypeInfo;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import kotlin.ResultKt;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlin.coroutines.intrinsics.IntrinsicsKt;
import kotlin.coroutines.jvm.internal.ContinuationImpl;
import kotlin.coroutines.jvm.internal.SuspendLambda;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function2;
import kotlin.jvm.internal.Reflection;
import kotlin.ranges.RangesKt;
import kotlin.reflect.KClass;
import kotlin.reflect.KType;
import kotlin.text.StringsKt;
import kotlin.time.DurationKt;
import kotlin.time.DurationUnit;
import kotlinx.coroutines.CoroutineScope;
import kotlinx.coroutines.channels.Channel;
import kotlinx.coroutines.channels.ChannelIterator;
import kotlinx.serialization.json.JsonObject;
import zip.renebula.client.NebulaClient;
import zip.renebula.client.config.EventBinding;
import zip.renebula.client.core.NebulaRuntime;
import zip.renebula.client.ui.compose.facade.KotlinStdlib;
import zip.renebula.client.ui.hud.overlay.NotificationSeverity;
import zip.renebula.client.ui.hud.overlay.ToastNotificationManager;
import zip.renebula.client.util.kotlin.CoroutineUtils;
import zip.renebula.client.util.kotlin.KotlinReflectBridge;
public final class WebhookRateLimitClient {
   public static final WebhookRateLimitClient INSTANCE = new WebhookRateLimitClient();
   public static final ConcurrentHashMap concurrentMap = new ConcurrentHashMap();
   public static final ConcurrentHashMap primaryConcurrentMap = new ConcurrentHashMap();

   private static final long MIN_EVENT_COOLDOWN_MS = 1000L;
   private static final int MAX_RATE_LIMIT_RETRIES = 3;

   @SuppressWarnings("unchecked")
   public final void enqueueWebhookPayload(EventBinding eventBinding, Map map, boolean flag) {
      if (eventBinding == null) {
         return;
      }
      String url = eventBinding.getWebhookUrl();
      if (url == null || StringsKt.isBlank(url)) {
         return;
      }

      if (!flag) {
         String dedupKey = eventBinding.getId() + ":" + eventBinding.getEventType();
         long now = System.currentTimeMillis();
         Long prev = (Long) primaryConcurrentMap.get(dedupKey);
         if (prev != null && now - prev < MIN_EVENT_COOLDOWN_MS) {
            return;
         }
         primaryConcurrentMap.put(dedupKey, now);
      }

      Channel channel = (Channel) concurrentMap.computeIfAbsent(url, ignored -> {
         Channel created = KotlinReflectBridge.ChannelKt_Channel$default(64, null, null, 6, null);
         this.startChannel(created);
         return created;
      });
      KotlinReflectBridge.Channel_trySend_JP2dKIU(channel, new WebhookRateLimitClient.SendTask(eventBinding, map, flag));
   }

   public static void invokeWithDefaults(WebhookRateLimitClient webhookRateLimitClient, EventBinding eventBinding, Map map, boolean flag, int idx, Object obj) {
      if ((idx & 4) != 0) {
         flag = false;
      }

      webhookRateLimitClient.enqueueWebhookPayload(eventBinding, map, flag);
   }

   private void startChannel(Channel channel) {
      CoroutineUtils.launch(NebulaRuntime.getCLIENT_SCOPE(), new WebhookRateLimitClient.AsyncTask(channel, null));
   }

   private final Object dispatchWebhookEntryAsync(WebhookRateLimitClient.SendTask sendTask, Continuation continuation) {
      WebhookRateLimitClient.PrimarySuspendContinuation cont;
      if (continuation instanceof WebhookRateLimitClient.PrimarySuspendContinuation existing
          && (existing.primaryCount & Integer.MIN_VALUE) != 0) {
         existing.primaryCount -= Integer.MIN_VALUE;
         cont = existing;
      } else {
         cont = new WebhookRateLimitClient.PrimarySuspendContinuation(this, continuation);
      }

      Object result = cont.result;
      Object coroutineSuspended = IntrinsicsKt.getCOROUTINE_SUSPENDED();
      WebhookRateLimitClient.SendTask task;
      String jsonBody;
      byte[] attachment;
      int attempt;

      switch (cont.primaryCount) {
         case 0:
            ResultKt.throwOnFailure(result);
            task = sendTask;
            if (task == null || task.getBinding() == null || task.getBinding().getMessage() == null) {
               return Unit.INSTANCE;
            }
            cont.payload = task;
            cont.primaryCount = 1;
            Object screenshotObj = this.drainWebhookQueueAsync(cont);
            if (screenshotObj == coroutineSuspended) {
               return coroutineSuspended;
            }
            attachment = screenshotObj instanceof byte[] bytes ? bytes : null;
            JsonObject formatted = DiscordWebhookFormatter.resolveJsonObject(
               task.getBinding().getMessage(),
               task.getContext(),
               attachment != null
            );
            if (!formatted.containsKey("content") && !formatted.containsKey("embeds")) {
               if (task.isTest()) {
                  ToastNotificationManager.showToastWithDefaults(
                     ToastNotificationManager.INSTANCE,
                     "Webhook",
                     "Webhook message is empty",
                     NotificationSeverity.WARNING,
                     0L,
                     null,
                     24,
                     null
                  );
               }
               return Unit.INSTANCE;
            }
            jsonBody = formatted.toString();
            attempt = 0;
            break;
         case 1:
            task = (WebhookRateLimitClient.SendTask) cont.payload;
            ResultKt.throwOnFailure(result);
            attachment = result instanceof byte[] bytes ? bytes : null;
            JsonObject formattedAfterSuspend = DiscordWebhookFormatter.resolveJsonObject(
               task.getBinding().getMessage(),
               task.getContext(),
               attachment != null
            );
            if (!formattedAfterSuspend.containsKey("content") && !formattedAfterSuspend.containsKey("embeds")) {
               if (task.isTest()) {
                  ToastNotificationManager.showToastWithDefaults(
                     ToastNotificationManager.INSTANCE,
                     "Webhook",
                     "Webhook message is empty",
                     NotificationSeverity.WARNING,
                     0L,
                     null,
                     24,
                     null
                  );
               }
               return Unit.INSTANCE;
            }
            jsonBody = formattedAfterSuspend.toString();
            attempt = 0;
            break;
         case 2:
            task = (WebhookRateLimitClient.SendTask) cont.payload;
            jsonBody = (String) cont.primaryPayload;
            attachment = (byte[]) cont.secondaryPayload;
            attempt = cont.count;
            ResultKt.throwOnFailure(result);
            HttpResponse response = (HttpResponse) result;
            int statusCode = response.getStatus().getValue();
            if (HttpStatusCodeKt.isSuccess(response.getStatus())) {
               if (task.isTest()) {
                  ToastNotificationManager.showToastWithDefaults(
                     ToastNotificationManager.INSTANCE,
                     "Webhook",
                     "Test webhook sent!",
                     NotificationSeverity.SUCCESS,
                     0L,
                     null,
                     24,
                     null
                  );
               }
               return Unit.INSTANCE;
            }
            if (statusCode == 429 && attempt + 1 < MAX_RATE_LIMIT_RETRIES) {
               long retryAfterMs = this.getRetryAfter(response);
               cont.payload = task;
               cont.primaryPayload = jsonBody;
               cont.secondaryPayload = attachment;
               cont.count = attempt + 1;
               cont.primaryCount = 3;
               if (KotlinStdlib.delayDuration(DurationKt.toDuration(retryAfterMs, DurationUnit.MILLISECONDS), cont) == coroutineSuspended) {
                  return coroutineSuspended;
               }
               attempt++;
               break;
            }
            this.applyRateLimitBackoff(task, statusCode);
            return Unit.INSTANCE;
         case 3:
            task = (WebhookRateLimitClient.SendTask) cont.payload;
            jsonBody = (String) cont.primaryPayload;
            attachment = (byte[]) cont.secondaryPayload;
            attempt = cont.count;
            ResultKt.throwOnFailure(result);
            break;
         default:
            throw new IllegalStateException("call to 'resume' before 'invoke' with coroutine");
      }

      while (attempt < MAX_RATE_LIMIT_RETRIES) {
         cont.payload = task;
         cont.primaryPayload = jsonBody;
         cont.secondaryPayload = attachment;
         cont.count = attempt;
         cont.primaryCount = 2;
         Object respObj = this.resolveText(task.getBinding().getWebhookUrl(), jsonBody, attachment, cont);
         if (respObj == coroutineSuspended) {
            return coroutineSuspended;
         }
         HttpResponse response = (HttpResponse) respObj;
         int statusCode = response.getStatus().getValue();
         if (HttpStatusCodeKt.isSuccess(response.getStatus())) {
            if (task.isTest()) {
               ToastNotificationManager.showToastWithDefaults(
                  ToastNotificationManager.INSTANCE,
                  "Webhook",
                  "Test webhook sent!",
                  NotificationSeverity.SUCCESS,
                  0L,
                  null,
                  24,
                  null
               );
            }
            return Unit.INSTANCE;
         }
         if (statusCode == 429 && attempt + 1 < MAX_RATE_LIMIT_RETRIES) {
            long retryAfterMs = this.getRetryAfter(response);
            cont.payload = task;
            cont.primaryPayload = jsonBody;
            cont.secondaryPayload = attachment;
            cont.count = attempt + 1;
            cont.primaryCount = 3;
            if (KotlinStdlib.delayDuration(DurationKt.toDuration(retryAfterMs, DurationUnit.MILLISECONDS), cont) == coroutineSuspended) {
               return coroutineSuspended;
            }
            attempt++;
         } else {
            this.applyRateLimitBackoff(task, statusCode);
            return Unit.INSTANCE;
         }
      }

      return Unit.INSTANCE;
   }

   private Object resolveText(String str, String str2, byte[] byteVals, Continuation continuation) {
      return byteVals != null
         ? this.postWebhookMultipartAsync(str, str2, byteVals, continuation)
         : this.postWebhookJsonAsync(str, str2, continuation);
   }

   private final Object postWebhookJsonAsync(String str, String str2, Continuation continuation) {
      HttpClient client = NebulaRuntime.getHTTP_CLIENT();
      HttpRequestBuilder req = new HttpRequestBuilder();
      req.setMethod(HttpMethod.Post);
      HttpRequestKt.url(req, str);
      HttpMessagePropertiesKt.contentType(req, ContentType.Application.INSTANCE.getJson());
      req.setBody(str2);
      req.setBodyType(resolveTypeInfo(String.class));
      HttpTimeoutKt.timeout(req, (Function1) config -> resolveHttpTimeoutConfig((HttpTimeoutConfig) config));
      return new HttpStatement(req, client).execute(continuation);
   }

   private final Object postWebhookMultipartAsync(String str, String str2, byte[] byteVals, Continuation continuation) {
      HttpClient client = NebulaRuntime.getHTTP_CLIENT();
      HttpRequestBuilder req = new HttpRequestBuilder();
      req.setMethod(HttpMethod.Post);
      HttpRequestKt.url(req, str);

      FormBuilder form = new FormBuilder();
      HeadersBuilder jsonHeaders = new HeadersBuilder();
      jsonHeaders.append("Content-Type", ContentType.Application.INSTANCE.getJson().toString());
      form.append("payload_json", str2, jsonHeaders.build());

      HeadersBuilder fileHeaders = new HeadersBuilder();
      fileHeaders.append("Content-Type", "image/png");
      fileHeaders.append("Content-Disposition", "filename=\"screenshot.png\"");
      form.append("files[0]", byteVals, fileHeaders.build());

      FormPart[] parts = (FormPart[]) ((Collection) form.build()).toArray(new FormPart[0]);
      List multipartData = FormDslKt.formData((FormPart[]) Arrays.copyOf(parts, parts.length));

      String boundary = UUID.randomUUID().toString();
      MultiPartFormDataContent body = new MultiPartFormDataContent(
         multipartData,
         boundary,
         ContentType.MultiPart.INSTANCE.getFormData().withParameter("boundary", boundary)
      );
      req.setBody(body);
      if (body instanceof OutgoingContent) {
         req.setBodyType(null);
      } else {
         req.setBodyType(resolveTypeInfo(MultiPartFormDataContent.class));
      }
      HttpTimeoutKt.timeout(req, (Function1) config -> resolveHttpTimeoutConfigPrimary((HttpTimeoutConfig) config));
      return new HttpStatement(req, client).execute(continuation);
   }

   private static TypeInfo resolveTypeInfo(Class<?> clazz) {
      KClass<?> kClass = Reflection.getOrCreateKotlinClass(clazz);
      KType kType;
      try {
         kType = Reflection.typeOf(clazz);
      } catch (Throwable ex) {
         kType = null;
      }
      return new TypeInfo(kClass, false, kType);
   }

   private final Object drainWebhookQueueAsync(Continuation continuation) {
      return null;
   }

   private long getRetryAfter(HttpResponse httpResponse) {
      String str = httpResponse.getHeaders().get("Retry-After");
      Double value = str != null ? StringsKt.toDoubleOrNull(str) : null;
      long val = value != null ? (long)(value * (double)1000) : 1000L;
      return RangesKt.coerceIn(val, 1000L, 30000L);
   }

   private final void applyRateLimitBackoff(WebhookRateLimitClient.SendTask sendTask, int idx) {
      String bindingId = sendTask != null && sendTask.getBinding() != null ? sendTask.getBinding().getId() : "unknown";
      NebulaClient.INSTANCE.getLOGGER().warn("Webhook '{}' failed with HTTP {}", bindingId, idx);
      if (sendTask != null && sendTask.isTest()) {
         ToastNotificationManager.showToastWithDefaults(
            ToastNotificationManager.INSTANCE,
            "Webhook",
            "Webhook failed (HTTP " + idx + ")",
            NotificationSeverity.ERROR,
            0L,
            null,
            24,
            null
         );
      }
   }

   private static final Unit resolveHttpTimeoutConfig(HttpTimeoutConfig httpTimeoutConfig) {
      httpTimeoutConfig.setRequestTimeoutMillis(10000L);
      httpTimeoutConfig.setConnectTimeoutMillis(10000L);
      httpTimeoutConfig.setSocketTimeoutMillis(10000L);
      return Unit.INSTANCE;
   }

   private static final Unit resolveHttpTimeoutConfigPrimary(HttpTimeoutConfig httpTimeoutConfig) {
      httpTimeoutConfig.setRequestTimeoutMillis(20000L);
      httpTimeoutConfig.setConnectTimeoutMillis(10000L);
      httpTimeoutConfig.setSocketTimeoutMillis(20000L);
      return Unit.INSTANCE;
   }

   public static final Object resolveWebhookRateLimitClient(WebhookRateLimitClient webhookRateLimitClient, WebhookRateLimitClient.SendTask sendTask, Continuation continuation) {
      return webhookRateLimitClient.dispatchWebhookEntryAsync(sendTask, continuation);
   }

   public static final Object resolveWebhookRateLimitClient(WebhookRateLimitClient webhookRateLimitClient, Continuation continuation) {
      return webhookRateLimitClient.drainWebhookQueueAsync(continuation);
   }



   public static final class SendTask {
      public final EventBinding binding;
      public final Map context;
      public final boolean isTest;

      public SendTask(EventBinding binding2, Map context2, boolean isTest2) {
         this.binding = binding2;
         this.context = context2;
         this.isTest = isTest2;
      }

      public final EventBinding getBinding() {
         return this.binding;
      }

      public final Map getContext() {
         return this.context;
      }

      public final boolean isTest() {
         return this.isTest;
      }

      @Override
      public String toString() {
         boolean isTest2 = this.isTest;
         Map context2 = this.context;
         EventBinding binding2 = this.binding;
         return "SendTask(binding=" + binding2 + ", context=" + context2 + ", isTest=" + isTest2 + ")";
      }

      @Override
      public int hashCode() {
         int idx = this.binding.hashCode();
         idx = idx * 31 + this.context.hashCode();
         return idx * 31 + Boolean.hashCode(this.isTest);
      }

      @Override
      public boolean equals(Object other) {
         if (this == other) {
            return true;
         } else if (!(other instanceof WebhookRateLimitClient.SendTask)) {
            return false;
         } else {
            WebhookRateLimitClient.SendTask sendTask = (WebhookRateLimitClient.SendTask)other;
            if (!Objects.equals(this.binding, sendTask.binding)) {
               return false;
            } else {
               return (Objects.equals(this.context, sendTask.context)) && (this.isTest == sendTask.isTest);
            }
         }
      }
   }

   public static final class SuspendContinuation extends ContinuationImpl {
      public Object payload;
      public Object result;
      public final WebhookRateLimitClient this$0;
      public int count;

      public SuspendContinuation(WebhookRateLimitClient this0, Continuation continuation) {
         super(continuation);
         this.this$0 = this0;
      }

      @Override
      public final Object invokeSuspend(Object result2) {
         this.result = result2;
         this.count |= Integer.MIN_VALUE;
         return WebhookRateLimitClient.resolveWebhookRateLimitClient(this.this$0, this);
      }
   }

   public static final class AsyncTask extends SuspendLambda implements Function2<Object, Object, Object> {
      public Object payload;
      public Object primaryPayload;
      public Object secondaryPayload;
      public int count;
      public Object receiver;
      public final Channel channel;

      public AsyncTask(Channel channel2, Continuation continuation) {
         super(2, continuation);
         this.channel = channel2;
      }

      @Override
      public final Object invokeSuspend(Object param1) {
         CoroutineScope scope = (CoroutineScope)this.receiver;
         Object coroutineSuspended = IntrinsicsKt.getCOROUTINE_SUSPENDED();
         ChannelIterator iter;
         boolean hasNextResult = false;
         boolean resumingFromHasNext = false;

         switch (this.count) {
            case 0:
               ResultKt.throwOnFailure(param1);
               iter = this.channel.iterator();
               break;
            case 1:
               iter = (ChannelIterator)this.payload;
               ResultKt.throwOnFailure(param1);
               hasNextResult = (Boolean)param1;
               resumingFromHasNext = true;
               break;
            case 2:
               iter = (ChannelIterator)this.payload;
               try {
                  ResultKt.throwOnFailure(param1);
               } catch (Throwable t) {
                  NebulaClient.INSTANCE.getLOGGER().warn("Webhook send failed", t);
               }
               break;
            default:
               throw new IllegalStateException("call to 'resume' before 'invoke' with coroutine");
         }

         while (true) {
            if (!resumingFromHasNext) {
               this.receiver = scope;
               this.payload = iter;
               this.primaryPayload = null;
               this.secondaryPayload = null;
               this.count = 1;
               Object res = iter.hasNext(this);
               if (res == coroutineSuspended) {
                  return coroutineSuspended;
               }
               hasNextResult = (Boolean)res;
            }
            resumingFromHasNext = false;
            if (!hasNextResult) {
               return Unit.INSTANCE;
            }

            WebhookRateLimitClient.SendTask task = (WebhookRateLimitClient.SendTask)iter.next();
            try {
               this.receiver = scope;
               this.payload = iter;
               this.primaryPayload = null;
               this.secondaryPayload = null;
               this.count = 2;
               if (WebhookRateLimitClient.resolveWebhookRateLimitClient(WebhookRateLimitClient.INSTANCE, task, this) == coroutineSuspended) {
                  return coroutineSuspended;
               }
            } catch (Throwable t) {
               NebulaClient.INSTANCE.getLOGGER().warn("Webhook send failed", t);
            }
         }
      }

      @Override
      public final Continuation create(Object obj, Continuation continuation) {
         WebhookRateLimitClient.AsyncTask asyncTask = new WebhookRateLimitClient.AsyncTask(this.channel, continuation);
         asyncTask.receiver = obj;
         return asyncTask;
      }

      public final Object invokeSuspendBody(CoroutineScope scope, Continuation continuation) {
         return ((WebhookRateLimitClient.AsyncTask)this.create(scope, continuation)).invokeSuspend(Unit.INSTANCE);
      }

      @Override
      public Object invoke(Object obj, Object obj2) {
         return this.invokeSuspendBody((CoroutineScope)obj, (Continuation)obj2);
      }
   }

   public static final class PrimarySuspendContinuation extends ContinuationImpl {
      public Object payload;
      public Object primaryPayload;
      public Object secondaryPayload;
      public Object alternatePayload;
      public Object fallbackPayload;
      public int count;
      public long timestamp;
      public Object result;
      public final WebhookRateLimitClient this$0;
      public int primaryCount;

      public PrimarySuspendContinuation(WebhookRateLimitClient this0, Continuation continuation) {
         super(continuation);
         this.this$0 = this0;
      }

      @Override
      public final Object invokeSuspend(Object result2) {
         this.result = result2;
         this.primaryCount |= Integer.MIN_VALUE;
         return WebhookRateLimitClient.resolveWebhookRateLimitClient(this.this$0, null, this);
      }
   }
}
