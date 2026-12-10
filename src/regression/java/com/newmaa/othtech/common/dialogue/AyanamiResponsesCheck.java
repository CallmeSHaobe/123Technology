package com.newmaa.othtech.common.dialogue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.newmaa.othtech.common.dialogue.AyanamiChatApi.Completion;
import com.newmaa.othtech.common.dialogue.AyanamiChatApi.Format;
import com.newmaa.othtech.common.dialogue.AyanamiChatApi.Message;
import com.newmaa.othtech.common.dialogue.AyanamiChatApi.Settings;
import com.newmaa.othtech.common.dialogue.AyanamiReasoning.Effort;
import com.newmaa.othtech.common.dialogue.AyanamiReasoning.Mode;
import com.newmaa.othtech.common.dialogue.AyanamiReasoning.Protocol;
import com.sun.net.httpserver.HttpServer;

/** Offline wire and parser check; requests never leave loopback. */
public final class AyanamiResponsesCheck {

    private static final List<Message> MESSAGES = Arrays
        .asList(new Message("system", "静かに。"), new Message("user", "GTNH release notes"));
    private static final String KEY = "test-responses-secret";
    private static final String BODY = "{\"status\":\"completed\",\"output\":["
        + "{\"type\":\"reasoning\",\"content\":[{\"type\":\"output_text\",\"text\":\"not speech\"}]},"
        + "{\"action\":{\"type\":\"search\"},\"status\":\"completed\",\"type\":\"web_search_call\"},"
        + "{\"content\":[{\"text\":\"回答: "
        + KEY
        + "\",\"type\":\"output_text\",\"annotations\":["
        + "{\"type\":\"url_citation\",\"url\":\"https://wiki.gtnewhorizons.com/Cleanroom\",\"title\":\"GTNH Wiki\"},"
        + "{\"type\":\"url_citation\",\"url\":\"https://user@private.example/\",\"title\":\"ignore\"},"
        + "{\"type\":\"url_citation\",\"url\":\"https://wiki.gtnewhorizons.com/Cleanroom\",\"title\":\"dup\"}]}],"
        + "\"role\":\"assistant\",\"type\":\"message\",\"status\":\"completed\"}],"
        + "\"usage\":{\"total_tokens\":65,\"input_tokens\":45,\"output_tokens\":20}}";

    private AyanamiResponsesCheck() {}

    public static void main(String[] args) throws IOException {
        run();
        System.out.println("Ayanami Responses: loopback wire, official-host gate, and citations verified");
    }

    static void run() throws IOException {
        check(
            Format.parse("chat-completions") == Format.CHAT_COMPLETIONS
                && Format.parse("responses") == Format.RESPONSES,
            "Configuration format parsing");
        Settings openAi = config("https://api.openai.com/v1", Format.CHAT_COMPLETIONS, "gpt-5");
        check(openAi.canUseOpenAiHostedSearch() && !openAi.canUseDeepSeekHostedSearch(), "OpenAI Chat hosting gate");
        JsonObject web = payload(openAi, true);
        check(
            web.has("input") && !web.has("messages")
                && "web_search".equals(
                    web.getAsJsonArray("tools")
                        .get(0)
                        .getAsJsonObject()
                        .get("type")
                        .getAsString())
                && web.get("max_tool_calls")
                    .getAsInt() == 1
                && !web.get("store")
                    .getAsBoolean()
                && web.get("max_output_tokens")
                    .getAsInt() == 256,
            "Hosted search uses Responses wire and one-tool budget");
        check(
            "low".equals(
                web.getAsJsonObject("reasoning")
                    .get("effort")
                    .getAsString())
                && !web.has("reasoning_effort")
                && !web.has("max_completion_tokens"),
            "Nested reasoning wire");
        Settings deepSeek = config(
            "https://api.deepseek.com/chat/completions",
            Format.CHAT_COMPLETIONS,
            "deepseek-flash");
        check(deepSeek.canUseDeepSeekHostedSearch() && !deepSeek.canUseOpenAiHostedSearch(), "DeepSeek exact gate");
        JsonObject deep = payload(deepSeek, true);
        check(
            deep.has("messages") && "deepseek_web_search".equals(
                deep.getAsJsonArray("tools")
                    .get(0)
                    .getAsJsonObject()
                    .get("type")
                    .getAsString())
                && !deep.has("max_tool_calls"),
            "DeepSeek native wire");
        for (String endpoint : Arrays.asList(
            "https://api.openai.com:8443/v1",
            "https://api.openai.com.attacker.example/v1",
            "https://api.openai.com/alternate/v1",
            "https://api.openai.com/v1?redirect=true",
            "http://127.0.0.1/v1"))
            check(
                !config(endpoint, Format.RESPONSES, "gpt-5").canUseOpenAiHostedSearch(),
                "Reject alternate origin/path");
        Settings relay = config("https://relay.example/custom/v1", Format.RESPONSES, "gpt-5");
        check(
            relay.canUseConfiguredResponsesSearch() && !relay.canUseOpenAiHostedSearch()
                && "https://relay.example/custom/v1/responses".equals(relay.credentialBinding())
                && !payload(relay, false).has("tools"),
            "Explicit HTTPS relay uses its exact Responses destination");
        check(
            !config("https://relay.example/v1", Format.CHAT_COMPLETIONS, "gpt-5").canUseConfiguredResponsesSearch()
                && !config("http://127.0.0.1/v1", Format.RESPONSES, "gpt-5").canUseConfiguredResponsesSearch(),
            "Explicit relay search requires HTTPS and Responses");
        Completion hosted = AyanamiResponses.parse(BODY, true);
        check(
            hosted.searched && hosted.sources.size() == 1
                && hosted.sources.get(0).title.equals("GTNH Wiki")
                && !hosted.text.contains("not speech")
                && hosted.usage.snapshot()
                    .equals("45:20:65"),
            "Only vetted citation URLs and assistant output text");
        check(
            !AyanamiResponses.parse(BODY.replace("web_search_call", "function_call"), true).searched,
            "Only a real completed web action counts as searched");
        try {
            AyanamiResponses
                .parse("{\"status\":\"incomplete\",\"incomplete_details\":{\"reason\":\"max_output_tokens\"}}", false);
            throw new AssertionError("output budget not detected");
        } catch (AyanamiChatApi.OutputBudgetException expected) {
            // Expected, no reasoning leakage.
        }
        try {
            AyanamiResponses.parse(BODY + KEY, true);
            throw new AssertionError("trailing input accepted");
        } catch (IOException expected) {
            check(
                !expected.getMessage()
                    .contains(KEY),
                "JSON failures are redacted");
        }
        verifyTransport();
    }

    private static void verifyTransport() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        AtomicReference<String> actual = new AtomicReference<>();
        server.createContext("/v1/responses", exchange -> {
            try {
                try (InputStream in = exchange.getRequestBody();
                    ByteArrayOutputStream body = new ByteArrayOutputStream()) {
                    byte[] buffer = new byte[256];
                    int read;
                    while ((read = in.read(buffer)) >= 0) body.write(buffer, 0, read);
                    actual.set(new String(body.toByteArray(), StandardCharsets.UTF_8));
                }
                byte[] bytes = BODY.getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, bytes.length);
                exchange.getResponseBody()
                    .write(bytes);
            } finally {
                exchange.close();
            }
        });
        server.start();
        try {
            Settings ordinary = config(
                "http://127.0.0.1:" + server.getAddress()
                    .getPort() + "/v1",
                Format.RESPONSES,
                "gpt-5").withApiKey(KEY);
            Completion result = AyanamiChatApi.completeWithUsage(ordinary, MESSAGES);
            JsonObject wire = new JsonParser().parse(actual.get())
                .getAsJsonObject();
            check(
                ordinary.format() == Format.RESPONSES && wire.has("input")
                    && !wire.has("tools")
                    && !result.searched
                    && result.sources.isEmpty()
                    && "回答: [redacted]".equals(result.text),
                "Ordinary Responses stays tool-free; endpoint and key redaction applied");
            try {
                AyanamiChatApi.completeWithNativeSearch(ordinary, MESSAGES);
                throw new AssertionError("Native search accepted loopback");
            } catch (IOException expected) {
                check(
                    !expected.getMessage()
                        .contains(KEY),
                    "Hosted gate before any unauthorized provider transfer");
            }
        } finally {
            server.stop(0);
        }
    }

    private static Settings config(String url, Format format, String model) {
        boolean deepSeek = "deepseek-flash".equals(model);
        return new Settings(
            url,
            model,
            true,
            2000,
            2000,
            256,
            false,
            deepSeek ? Protocol.DEEPSEEK : Protocol.OPENAI,
            Mode.DEFAULT,
            Effort.LOW,
            format);
    }

    private static JsonObject payload(Settings settings, boolean search) throws IOException {
        return new JsonParser()
            .parse(new String(AyanamiChatApi.requestBody(settings, MESSAGES, search), StandardCharsets.UTF_8))
            .getAsJsonObject();
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
