package com.newmaa.othtech.common.dialogue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.StringReader;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.Proxy;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.newmaa.othtech.common.dialogue.AyanamiDeepSeekSearch.SearchState;
import com.newmaa.othtech.common.dialogue.AyanamiReasoning.Effort;
import com.newmaa.othtech.common.dialogue.AyanamiReasoning.Mode;
import com.newmaa.othtech.common.dialogue.AyanamiReasoning.Protocol;
import com.newmaa.othtech.common.dialogue.AyanamiWebSearch.Source;

/** Synchronous provider transport; invoke it from a bounded worker, never a game tick thread. */
public final class AyanamiChatApi {

    private static final int MAX_MESSAGES = 32;
    private static final int MAX_MESSAGE_CHARS = 8192;
    private static final int MAX_CONVERSATION_CHARS = 32768;
    private static final int MAX_REQUEST_BYTES = 128 * 1024;
    private static final int MAX_RESPONSE_BYTES = 256 * 1024;
    static final int MAX_REPLY_CHARS = 8192;
    private static final String OPENAI_RESPONSES_URL = "https://api.openai.com/v1/responses";
    private static final String DEEPSEEK_CHAT_URL = "https://api.deepseek.com/v1/chat/completions";
    private static final int MAX_NATIVE_SOURCES = 4;
    private static final int MAX_SOURCES_SNAPSHOT_CHARS = 3072;
    public static final int MAX_KEY_CHARS = 512;

    private AyanamiChatApi() {}

    public enum Format {

        CHAT_COMPLETIONS("/chat/completions"),
        RESPONSES("/responses");

        private final String suffix;

        Format(String suffix) {
            this.suffix = suffix;
        }

        public static Format parse(String text) {
            if (text == null) throw new IllegalArgumentException("Missing chat API format.");
            String name = text.trim()
                .replace('-', '_')
                .toUpperCase(Locale.ROOT);
            return "CHAT".equals(name) ? CHAT_COMPLETIONS : Format.valueOf(name);
        }
    }

    private enum Operation {
        CHAT,
        RESPONSES,
        OPENAI_SEARCH,
        DEEPSEEK_SEARCH
    }

    public static final class Settings {

        private final URL endpoint;
        private final Format format;
        private final String model;
        private final String apiKey;
        private final int connectTimeoutMillis;
        private final int readTimeoutMillis;
        private final int maxOutputTokens;
        private final boolean useMaxCompletionTokens;
        private final Protocol reasoningProtocol;
        private final Mode thinkingMode;
        private final Effort reasoningEffort;

        /** Supply the full /chat/completions URL. Only opted-in literal loopback permits plain HTTP. */
        public Settings(String endpoint, String model, boolean allowLoopbackHttp, int connectTimeoutMillis,
            int readTimeoutMillis, int maxOutputTokens) {
            this(endpoint, model, allowLoopbackHttp, connectTimeoutMillis, readTimeoutMillis, maxOutputTokens, false);
        }

        public Settings(String endpoint, String model, boolean allowLoopbackHttp, int connectTimeoutMillis,
            int readTimeoutMillis, int maxOutputTokens, boolean useMaxCompletionTokens) {
            this(
                endpoint,
                model,
                allowLoopbackHttp,
                connectTimeoutMillis,
                readTimeoutMillis,
                maxOutputTokens,
                useMaxCompletionTokens,
                Protocol.AUTO,
                Mode.DEFAULT,
                Effort.DEFAULT);
        }

        Settings(String endpoint, String model, boolean allowLoopbackHttp, int connectTimeoutMillis,
            int readTimeoutMillis, int maxOutputTokens, boolean useMaxCompletionTokens, Protocol protocol, Mode mode,
            Effort effort) {
            this(
                endpoint,
                model,
                allowLoopbackHttp,
                connectTimeoutMillis,
                readTimeoutMillis,
                maxOutputTokens,
                useMaxCompletionTokens,
                protocol,
                mode,
                effort,
                Format.CHAT_COMPLETIONS);
        }

        Settings(String endpoint, String model, boolean allowLoopbackHttp, int connectTimeoutMillis,
            int readTimeoutMillis, int maxOutputTokens, boolean useMaxCompletionTokens, Protocol protocol, Mode mode,
            Effort effort, Format format) {
            if (format == null) throw new IllegalArgumentException("Missing chat API format.");
            this.format = format;
            this.endpoint = validateEndpoint(endpoint, allowLoopbackHttp, format);
            if (model == null || model.trim()
                .isEmpty() || model.length() > 256 || hasControl(model)) {
                throw new IllegalArgumentException("Invalid chat API model name.");
            }
            if (connectTimeoutMillis < 1 || connectTimeoutMillis > 120000
                || readTimeoutMillis < 1
                || readTimeoutMillis > 120000) {
                throw new IllegalArgumentException("Chat API timeouts must be between 1 and 120000 milliseconds.");
            }
            if (maxOutputTokens < 1 || maxOutputTokens > 4096) {
                throw new IllegalArgumentException("Chat API output limit must be between 1 and 4096 tokens.");
            }
            this.model = model.trim();
            this.apiKey = null;
            this.connectTimeoutMillis = connectTimeoutMillis;
            this.readTimeoutMillis = readTimeoutMillis;
            this.maxOutputTokens = maxOutputTokens;
            this.reasoningProtocol = AyanamiReasoning.resolve(protocol, this.endpoint.toExternalForm(), this.model);
            if (!AyanamiReasoning.valid(reasoningProtocol, this.model, mode, effort)) {
                throw new IllegalArgumentException("Unsupported reasoning settings for this chat model.");
            }
            this.thinkingMode = mode;
            this.reasoningEffort = effort;
            Protocol tokenProtocol = AyanamiReasoning
                .tokenProtocol(reasoningProtocol, this.endpoint.toExternalForm(), this.model);
            this.useMaxCompletionTokens = tokenProtocol != Protocol.DEEPSEEK
                && (useMaxCompletionTokens || AyanamiReasoning.needsCompletionTokens(tokenProtocol, this.model));
        }

        private Settings(Settings source, String apiKey) {
            this.endpoint = source.endpoint;
            this.format = source.format;
            this.model = source.model;
            this.connectTimeoutMillis = source.connectTimeoutMillis;
            this.readTimeoutMillis = source.readTimeoutMillis;
            this.maxOutputTokens = source.maxOutputTokens;
            this.useMaxCompletionTokens = source.useMaxCompletionTokens;
            this.reasoningProtocol = source.reasoningProtocol;
            this.thinkingMode = source.thinkingMode;
            this.reasoningEffort = source.reasoningEffort;
            this.apiKey = apiKey;
        }

        Settings withApiKey(String apiKey) {
            if (apiKey != null && !validKey(apiKey)) throw new IllegalArgumentException("Invalid chat API key.");
            return new Settings(this, apiKey);
        }

        boolean hasUsableKey() {
            return apiKey != null;
        }

        Format format() {
            return format;
        }

        boolean canUseOpenAiHostedSearch() {
            return isOfficialEndpoint(endpoint, "api.openai.com")
                && ("/v1/chat/completions".equals(endpoint.getPath()) || "/v1/responses".equals(endpoint.getPath()));
        }

        boolean canUseConfiguredResponsesSearch() {
            return format == Format.RESPONSES && "https".equals(endpoint.getProtocol());
        }

        boolean canUseDeepSeekHostedSearch() {
            return format == Format.CHAT_COMPLETIONS && isOfficialEndpoint(endpoint, "api.deepseek.com")
                && ("/chat/completions".equals(endpoint.getPath()) || "/v1/chat/completions".equals(endpoint.getPath()))
                && "deepseek-flash".equals(model);
        }

        String credentialBinding() {
            return endpoint.toExternalForm();
        }
    }

    public static final class Message {

        private final String role;
        private final String content;

        String role() {
            return role;
        }

        String content() {
            return content;
        }

        public Message(String role, String content) {
            if (!("system".equals(role) || "developer".equals(role)
                || "user".equals(role)
                || "assistant".equals(role))) {
                throw new IllegalArgumentException("Unsupported chat message role.");
            }
            if (content == null || content.length() > MAX_MESSAGE_CHARS) {
                throw new IllegalArgumentException("Invalid chat message content length.");
            }
            this.role = role;
            this.content = content;
        }
    }

    public static String complete(Settings settings, List<Message> messages) throws IOException {
        return completeWithUsage(settings, messages).text.trim();
    }

    static Completion completeWithUsage(Settings settings, List<Message> messages) throws IOException {
        if (settings == null) throw failure("Chat API settings are missing.");
        Operation operation = settings.format == Format.RESPONSES ? Operation.RESPONSES : Operation.CHAT;
        return execute(settings, settings.endpoint, messages, operation);
    }

    static Completion completeWithNativeSearch(Settings settings, List<Message> messages) throws IOException {
        if (settings != null && settings.canUseOpenAiHostedSearch())
            return execute(settings, new URL(OPENAI_RESPONSES_URL), messages, Operation.OPENAI_SEARCH);
        if (settings != null && settings.canUseDeepSeekHostedSearch())
            return execute(settings, new URL(DEEPSEEK_CHAT_URL), messages, Operation.DEEPSEEK_SEARCH);
        throw failure("Hosted web search requires a supported official endpoint.");
    }

    /** Explicit server opt-in only: use the exact existing chat endpoint and its bound key. */
    static Completion completeWithConfiguredResponsesSearch(Settings settings, List<Message> messages)
        throws IOException {
        if (settings == null || !settings.canUseConfiguredResponsesSearch())
            throw failure("Configured web search requires Responses over HTTPS.");
        return execute(settings, settings.endpoint, messages, Operation.OPENAI_SEARCH);
    }

    private static boolean isOfficialEndpoint(URL endpoint, String host) {
        return "https".equals(endpoint.getProtocol()) && host.equalsIgnoreCase(endpoint.getHost())
            && (endpoint.getPort() == -1 || endpoint.getPort() == 443)
            && endpoint.getQuery() == null
            && endpoint.getUserInfo() == null
            && endpoint.getRef() == null;
    }

    private static Completion execute(Settings settings, URL endpoint, List<Message> messages, Operation operation)
        throws IOException {
        String apiKey = settings.apiKey;
        if (apiKey == null) throw failure("Chat API key is missing.");
        byte[] payload = requestBody(settings, messages, operation);
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) endpoint.openConnection(Proxy.NO_PROXY);
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(settings.connectTimeoutMillis);
            connection.setReadTimeout(settings.readTimeoutMillis);
            connection.setUseCaches(false);
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("Accept-Encoding", "identity");
            connection.setRequestProperty("Authorization", "Bearer " + apiKey);
            connection.setDoOutput(true);
            connection.setFixedLengthStreamingMode(payload.length);
            try (OutputStream output = connection.getOutputStream()) {
                output.write(payload);
            }
            long responseDeadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(settings.readTimeoutMillis);
            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) {
                if (status >= 300 && status < 400) throw failure("Chat API redirect was refused.");
                if (status == 401 || status == 403) throw failure("Chat API authentication was rejected.");
                if (status == 429) throw failure("Chat API rate limit was reached.");
                if (status == 400 || status == 404 || status == 422) throw new RequestRejectedException(status);
                throw failure(
                    status >= 100 && status <= 599 ? "Chat API returned HTTP " + status + "."
                        : "Chat API returned an invalid HTTP status.");
            }
            if (connection.getContentLengthLong() > MAX_RESPONSE_BYTES) {
                throw failure("Chat API response exceeds the size limit.");
            }
            try (InputStream input = connection.getInputStream()) {
                String body = readBody(input, responseDeadline);
                Completion reply;
                if (operation == Operation.RESPONSES || operation == Operation.OPENAI_SEARCH) {
                    reply = AyanamiResponses.parse(body, operation == Operation.OPENAI_SEARCH);
                    reply = new Completion(reply.text, reply.usage, safeSources(reply.sources, apiKey), reply.searched);
                } else if (operation == Operation.DEEPSEEK_SEARCH) {
                    reply = parseDeepSeekSearch(body, apiKey);
                } else {
                    reply = parseReply(body);
                }
                return new Completion(
                    reply.text.replace(apiKey, "[redacted]"),
                    reply.usage,
                    reply.sources,
                    reply.searched);
            }
        } catch (ApiFailure | OutputBudgetException | RequestRejectedException e) {
            throw e;
        } catch (SocketTimeoutException e) {
            throw failure("Chat API request timed out.");
        } catch (IOException | RuntimeException e) {
            // Transport exceptions may include the URL, response text or authentication details.
            throw failure("Chat API request failed.");
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private static URL validateEndpoint(String endpoint, boolean allowLoopbackHttp, Format format) {
        String error = "Chat API endpoint requires HTTPS or explicitly enabled loopback HTTP.";
        if (endpoint == null || endpoint.length() > 2048 || hasControl(endpoint)) {
            throw new IllegalArgumentException(error);
        }
        try {
            URI uri = new URI(endpoint.trim());
            String host = uri.getHost();
            String path = uri.getRawPath();
            if (path == null) throw new IllegalArgumentException(error);
            while (path.endsWith("/")) path = path.substring(0, path.length() - 1);
            if (path.endsWith("/v1")) path += format.suffix;
            if (!path.endsWith(format.suffix)) {
                throw new IllegalArgumentException("Chat API endpoint must end in /v1 or " + format.suffix + ".");
            }
            if (host == null || uri.getRawUserInfo() != null
                || uri.getRawFragment() != null
                || uri.getPort() < -1
                || uri.getPort() == 0
                || uri.getPort() > 65535) {
                throw new IllegalArgumentException(error);
            }
            String scheme = uri.getScheme();
            if ("http".equalsIgnoreCase(scheme) && allowLoopbackHttp) {
                // Keep localhost convenient without trusting DNS or the machine's hosts file.
                if ("localhost".equalsIgnoreCase(host)) host = "127.0.0.1";
                if (!"127.0.0.1".equals(host) && !"[::1]".equals(host) && !"[0:0:0:0:0:0:0:1]".equals(host)) {
                    throw new IllegalArgumentException(error);
                }
                scheme = "http";
            } else if ("https".equalsIgnoreCase(scheme)) {
                scheme = "https";
            } else {
                throw new IllegalArgumentException(error);
            }
            return new URL(
                scheme + "://"
                    + host
                    + (uri.getPort() == -1 ? "" : ":" + uri.getPort())
                    + path
                    + (uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery()));
        } catch (URISyntaxException | MalformedURLException e) {
            throw new IllegalArgumentException(error);
        }
    }

    private static boolean hasControl(String value) {
        for (int i = 0; i < value.length(); i++) {
            if (Character.isISOControl(value.charAt(i))) return true;
        }
        return false;
    }

    static boolean validKey(String value) {
        if (value == null || value.isEmpty() || value.length() > MAX_KEY_CHARS) return false;
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (ch < '!' || ch > '~') return false;
        }
        return true;
    }

    static byte[] requestBody(Settings settings, List<Message> messages, boolean nativeSearch) throws IOException {
        Operation operation;
        if (nativeSearch) {
            if (settings.canUseOpenAiHostedSearch()) operation = Operation.OPENAI_SEARCH;
            else if (settings.canUseDeepSeekHostedSearch()) operation = Operation.DEEPSEEK_SEARCH;
            else throw failure("Hosted web search requires a supported official endpoint.");
        } else {
            operation = settings.format == Format.RESPONSES ? Operation.RESPONSES : Operation.CHAT;
        }
        return requestBody(settings, messages, operation);
    }

    private static byte[] requestBody(Settings settings, List<Message> messages, Operation operation)
        throws IOException {
        if (messages == null || messages.isEmpty() || messages.size() > MAX_MESSAGES) {
            throw failure("Invalid chat API message count.");
        }
        JsonArray items = new JsonArray();
        int total = 0;
        int count = 0;
        for (Message message : messages) {
            if (message == null) throw failure("Chat API messages cannot be null.");
            if (++count > MAX_MESSAGES || (total += message.content.length()) > MAX_CONVERSATION_CHARS) {
                throw failure("Chat API conversation exceeds the size limit.");
            }
            JsonObject item = new JsonObject();
            item.addProperty("role", message.role);
            item.addProperty("content", message.content);
            items.add(item);
        }
        JsonObject request = new JsonObject();
        request.addProperty("model", settings.model);
        request.addProperty("stream", false);
        if (operation == Operation.RESPONSES || operation == Operation.OPENAI_SEARCH) {
            AyanamiResponses.write(
                request,
                items,
                settings.maxOutputTokens,
                settings.reasoningProtocol,
                settings.thinkingMode,
                settings.reasoningEffort,
                operation == Operation.OPENAI_SEARCH);
        } else {
            request.add("messages", items);
            request.addProperty(
                settings.useMaxCompletionTokens ? "max_completion_tokens" : "max_tokens",
                settings.maxOutputTokens);
            AyanamiReasoning.write(
                request,
                settings.reasoningProtocol,
                settings.model,
                settings.thinkingMode,
                settings.reasoningEffort);
            if (operation == Operation.DEEPSEEK_SEARCH) AyanamiDeepSeekSearch.addTool(request);
        }
        byte[] body = request.toString()
            .getBytes(StandardCharsets.UTF_8);
        if (body.length > MAX_REQUEST_BYTES) throw failure("Chat API request exceeds the size limit.");
        return body;
    }

    private static String readBody(InputStream input, long deadline) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] block = new byte[4096];
        while (true) {
            if (System.nanoTime() - deadline >= 0) throw new SocketTimeoutException();
            int length = input.read(block, 0, Math.min(block.length, MAX_RESPONSE_BYTES - output.size() + 1));
            if (length < 0) break;
            if (output.size() + length > MAX_RESPONSE_BYTES) throw failure("Chat API response exceeds the size limit.");
            output.write(block, 0, length);
        }
        if (System.nanoTime() - deadline >= 0) throw new SocketTimeoutException();
        try {
            return StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(output.toByteArray()))
                .toString();
        } catch (IOException e) {
            throw failure("Chat API returned invalid UTF-8.");
        }
    }

    private static List<Source> safeSources(List<Source> sources, String apiKey) {
        List<Source> safe = new ArrayList<>(MAX_NATIVE_SOURCES);
        int chars = 0;
        for (Source source : sources) {
            if (safe.size() >= MAX_NATIVE_SOURCES) break;
            if (source.url.contains(apiKey)) continue;
            String title = source.title.replace(apiKey, "[redacted]");
            int row = title.length() + source.url.length() + 8; // [n] title — URL, plus newline.
            if (chars + row > MAX_SOURCES_SNAPSHOT_CHARS) continue;
            safe.add(new Source(title, source.snippet.replace(apiKey, "[redacted]"), source.url));
            chars += row;
        }
        return Collections.unmodifiableList(safe);
    }

    private static Completion parseDeepSeekSearch(String body, String apiKey) throws IOException {
        JsonObject response;
        try (JsonReader json = new JsonReader(new StringReader(body))) {
            response = readSearchTree(json, 0).getAsJsonObject();
            if (json.peek() != JsonToken.END_DOCUMENT) throw new IOException();
        } catch (IOException | RuntimeException ignored) {
            throw failure("Chat API returned invalid search JSON.");
        }
        SearchState state = AyanamiDeepSeekSearch.state(response);
        if (state == SearchState.FAILED) throw failure("Hosted web search failed.");
        if (state == SearchState.NOT_RUN || state == SearchState.NO_RESULTS)
            return new Completion("", Usage.UNKNOWN, Collections.emptyList(), state == SearchState.NO_RESULTS);
        Completion base = parseReply(body);
        List<Source> sources = safeSources(AyanamiDeepSeekSearch.sources(response), apiKey);
        String speech = AyanamiDeepSeekSearch.speech(response, sources);
        if (speech.length() > MAX_REPLY_CHARS) speech = base.text;
        return new Completion(speech, base.usage, sources, true);
    }

    /** The hosted-search adapter uses a shallow JSON tree; bound nested input before allocating it. */
    private static JsonElement readSearchTree(JsonReader json, int depth) throws IOException {
        if (depth > 24) throw new IOException();
        switch (json.peek()) {
            case BEGIN_OBJECT:
                JsonObject object = new JsonObject();
                json.beginObject();
                while (json.hasNext()) {
                    String key = json.nextName();
                    if (object.has(key)) throw new IOException();
                    object.add(key, readSearchTree(json, depth + 1));
                }
                json.endObject();
                return object;
            case BEGIN_ARRAY:
                JsonArray array = new JsonArray();
                json.beginArray();
                while (json.hasNext()) array.add(readSearchTree(json, depth + 1));
                json.endArray();
                return array;
            case STRING:
                return new JsonPrimitive(json.nextString());
            case NUMBER:
                return new JsonPrimitive(new BigDecimal(json.nextString()));
            case BOOLEAN:
                return new JsonPrimitive(json.nextBoolean());
            case NULL:
                json.nextNull();
                return JsonNull.INSTANCE;
            default:
                throw new IOException();
        }
    }

    private static Completion parseReply(String body) throws IOException {
        Choice choice = null;
        Usage usage = Usage.UNKNOWN;
        boolean sawChoices = false;
        boolean sawUsage = false;
        try (JsonReader json = new JsonReader(new StringReader(body))) {
            json.beginObject();
            while (json.hasNext()) {
                String name = json.nextName();
                if ("choices".equals(name) && !sawChoices && json.peek() == JsonToken.BEGIN_ARRAY) {
                    sawChoices = true;
                    json.beginArray();
                    if (json.hasNext()) choice = readChoice(json);
                    while (json.hasNext()) json.skipValue();
                    json.endArray();
                } else if ("usage".equals(name) && !sawUsage && json.peek() == JsonToken.BEGIN_OBJECT) {
                    sawUsage = true;
                    usage = readUsage(json);
                } else {
                    json.skipValue();
                }
            }
            json.endObject();
            if (json.peek() != JsonToken.END_DOCUMENT) throw failure("Chat API returned invalid JSON.");
        } catch (IOException | RuntimeException e) {
            throw failure("Chat API returned invalid JSON.");
        }
        // Keep the raw first line: trimming here could promote a padded or second-line game directive.
        String content = choice == null || choice.content == null ? "" : choice.content;
        if (content.trim()
            .isEmpty()) {
            if (choice != null && choice.hitLimit) throw new OutputBudgetException();
            throw failure("Chat API returned no assistant text.");
        }
        if (content.length() > MAX_REPLY_CHARS) throw failure("Chat API reply exceeds the text limit.");
        return new Completion(content, usage);
    }

    private static Usage readUsage(JsonReader json) throws IOException {
        long input = -1;
        long output = -1;
        long total = -1;
        json.beginObject();
        while (json.hasNext()) {
            switch (json.nextName()) {
                case "prompt_tokens":
                    input = readTokenCount(json);
                    break;
                case "completion_tokens":
                    output = readTokenCount(json);
                    break;
                case "total_tokens":
                    total = readTokenCount(json);
                    break;
                default:
                    json.skipValue();
            }
        }
        json.endObject();
        return new Usage(input, output, total);
    }

    static long readTokenCount(JsonReader json) throws IOException {
        if (json.peek() != JsonToken.NUMBER) {
            json.skipValue();
            return -1;
        }
        try {
            long count = Long.parseLong(json.nextString());
            return count >= 0 ? count : -1;
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    static final class Completion {

        final String text;
        final Usage usage;
        final List<Source> sources;
        final boolean searched;

        private Completion(String text, Usage usage) {
            this(text, usage, Collections.emptyList(), false);
        }

        Completion(String text, Usage usage, List<Source> sources, boolean searched) {
            this.text = text;
            this.usage = usage;
            this.sources = sources;
            this.searched = searched;
        }
    }

    static final class Usage {

        static final Usage UNKNOWN = new Usage(-1, -1, -1);
        final long input;
        final long output;
        final long total;

        Usage(long input, long output, long total) {
            this.input = input;
            this.output = output;
            this.total = total;
        }

        String snapshot() {
            return input < 0 && output < 0 && total < 0 ? "" : input + ":" + output + ":" + total;
        }
    }

    private static final class Choice {

        private String content;
        private boolean hitLimit;
    }

    private static Choice readChoice(JsonReader json) throws IOException {
        Choice choice = new Choice();
        if (json.peek() != JsonToken.BEGIN_OBJECT) {
            json.skipValue();
            return null;
        }
        json.beginObject();
        while (json.hasNext()) {
            String field = json.nextName();
            if ("finish_reason".equals(field) && json.peek() == JsonToken.STRING) {
                choice.hitLimit = "length".equals(json.nextString());
                continue;
            }
            if (!"message".equals(field) || json.peek() != JsonToken.BEGIN_OBJECT) {
                json.skipValue();
                continue;
            }
            json.beginObject();
            while (json.hasNext()) {
                String key = json.nextName();
                if ("role".equals(key)) {
                    // Some compatible endpoints omit role; an explicit non-assistant is never a reply.
                    if (json.peek() != JsonToken.STRING || !"assistant".equals(json.nextString()))
                        throw new IOException();
                } else if ("content".equals(key) && json.peek() == JsonToken.STRING) {
                    choice.content = json.nextString();
                } else {
                    json.skipValue();
                }
            }
            json.endObject();
        }
        json.endObject();
        return choice;
    }

    static final class OutputBudgetException extends IOException {

        private static final long serialVersionUID = 1L;

        OutputBudgetException() {
            super("Chat API used its output budget before returning assistant text.");
        }
    }

    static final class RequestRejectedException extends IOException {

        private static final long serialVersionUID = 1L;

        private RequestRejectedException(int status) {
            super("Chat API rejected the request (HTTP " + status + ").");
        }
    }

    private static ApiFailure failure(String message) {
        return new ApiFailure(message);
    }

    private static final class ApiFailure extends IOException {

        private static final long serialVersionUID = 1L;

        private ApiFailure(String message) {
            super(message);
        }
    }
}
