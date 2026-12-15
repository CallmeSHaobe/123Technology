package com.newmaa.othtech.common.dialogue;

import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.newmaa.othtech.common.dialogue.AyanamiChatApi.Completion;
import com.newmaa.othtech.common.dialogue.AyanamiChatApi.OutputBudgetException;
import com.newmaa.othtech.common.dialogue.AyanamiChatApi.Usage;
import com.newmaa.othtech.common.dialogue.AyanamiReasoning.Effort;
import com.newmaa.othtech.common.dialogue.AyanamiReasoning.Mode;
import com.newmaa.othtech.common.dialogue.AyanamiReasoning.Protocol;
import com.newmaa.othtech.common.dialogue.AyanamiWebSearch.Source;

/** Responses wire format. The enclosing transport applies credentials, deadlines, and byte limits. */
final class AyanamiResponses {

    private static final int MAX_SOURCES = 4;

    private AyanamiResponses() {}

    static void write(JsonObject request, JsonArray items, int limit, Protocol protocol, Mode mode, Effort effort,
        boolean search) {
        request.add("input", items);
        request.addProperty("max_output_tokens", limit);
        request.addProperty("store", false);
        if (protocol == Protocol.OPENAI || protocol == Protocol.DEEPSEEK) {
            String value = null;
            if (mode == Mode.OFF) value = "none";
            else if (effort != Effort.DEFAULT) value = AyanamiReasoning.wireName(effort);
            else if (mode == Mode.ON) value = "medium";
            if (value != null) {
                JsonObject reasoning = new JsonObject();
                reasoning.addProperty("effort", value);
                request.add("reasoning", reasoning);
            }
        }
        if (search) {
            JsonObject searchTool = new JsonObject();
            searchTool.addProperty("type", "web_search");
            searchTool.addProperty("search_context_size", "low");
            JsonArray tools = new JsonArray();
            tools.add(searchTool);
            request.add("tools", tools);
            request.addProperty("tool_choice", "required");
            request.addProperty("max_tool_calls", 1);
        }
    }

    static Completion parse(String body, boolean search) throws IOException {
        Parsed parsed = new Parsed();
        String status = null;
        String incompleteReason = null;
        Usage usage = Usage.UNKNOWN;
        try (JsonReader json = new JsonReader(new StringReader(body))) {
            json.beginObject();
            while (json.hasNext()) {
                switch (json.nextName()) {
                    case "output":
                        if (json.peek() == JsonToken.BEGIN_ARRAY) readOutput(json, parsed, search);
                        else json.skipValue();
                        break;
                    case "status":
                        status = readString(json);
                        break;
                    case "incomplete_details":
                        if (json.peek() == JsonToken.BEGIN_OBJECT) incompleteReason = readReason(json);
                        else json.skipValue();
                        break;
                    case "usage":
                        if (json.peek() == JsonToken.BEGIN_OBJECT) usage = readUsage(json);
                        else json.skipValue();
                        break;
                    default:
                        json.skipValue();
                }
            }
            json.endObject();
            if (json.peek() != JsonToken.END_DOCUMENT) throw new IOException();
        } catch (IOException | RuntimeException ignored) {
            throw new IOException("Responses API returned invalid JSON.");
        }
        if ("incomplete".equals(status) && "max_output_tokens".equals(incompleteReason))
            throw new OutputBudgetException();
        if (status != null && !"completed".equals(status)) throw new IOException("Responses API did not complete.");
        // Preserve line one for the exact, pre-sanitization control-tag check.
        String speech = parsed.text.toString();
        if (speech.trim()
            .isEmpty() && !search) throw new IOException("Responses API returned no assistant text.");
        return new Completion(speech, usage, Collections.unmodifiableList(parsed.sources), parsed.searched);
    }

    private static void readOutput(JsonReader json, Parsed parsed, boolean search) throws IOException {
        json.beginArray();
        while (json.hasNext()) {
            if (json.peek() != JsonToken.BEGIN_OBJECT) {
                json.skipValue();
                continue;
            }
            String type = null;
            String status = null;
            String role = null;
            Parsed item = new Parsed();
            json.beginObject();
            while (json.hasNext()) {
                switch (json.nextName()) {
                    case "type":
                        type = readString(json);
                        break;
                    case "status":
                        status = readString(json);
                        break;
                    case "role":
                        role = readString(json);
                        break;
                    case "content":
                        if (json.peek() == JsonToken.BEGIN_ARRAY) readContent(json, item, search);
                        else json.skipValue();
                        break;
                    default:
                        json.skipValue();
                }
            }
            json.endObject();
            if (search && "web_search_call".equals(type) && "completed".equals(status)) parsed.searched = true;
            if ("message".equals(type) && "assistant".equals(role) && (status == null || "completed".equals(status))) {
                parsed.append(item.text.toString());
                for (Source source : item.sources) parsed.add(source);
            }
        }
        json.endArray();
    }

    private static void readContent(JsonReader json, Parsed parsed, boolean search) throws IOException {
        json.beginArray();
        while (json.hasNext()) {
            if (json.peek() != JsonToken.BEGIN_OBJECT) {
                json.skipValue();
                continue;
            }
            String type = null;
            String text = null;
            Parsed notes = new Parsed();
            json.beginObject();
            while (json.hasNext()) {
                switch (json.nextName()) {
                    case "type":
                        type = readString(json);
                        break;
                    case "text":
                        text = readString(json);
                        break;
                    case "annotations":
                        if (search && json.peek() == JsonToken.BEGIN_ARRAY) readCitations(json, notes);
                        else json.skipValue();
                        break;
                    default:
                        json.skipValue();
                }
            }
            json.endObject();
            if ("output_text".equals(type) && text != null) {
                parsed.append(text);
                for (Source source : notes.sources) parsed.add(source);
            }
        }
        json.endArray();
    }

    private static void readCitations(JsonReader json, Parsed parsed) throws IOException {
        json.beginArray();
        while (json.hasNext()) {
            if (parsed.sources.size() >= MAX_SOURCES || json.peek() != JsonToken.BEGIN_OBJECT) {
                json.skipValue();
                continue;
            }
            String type = null;
            String title = null;
            String url = null;
            json.beginObject();
            while (json.hasNext()) {
                switch (json.nextName()) {
                    case "type":
                        type = readString(json);
                        break;
                    case "title":
                        title = readString(json);
                        break;
                    case "url":
                        url = readString(json);
                        break;
                    default:
                        json.skipValue();
                }
            }
            json.endObject();
            if (!"url_citation".equals(type) || url == null) continue;
            String valid = AyanamiWebSearch.usableUrl(url);
            if (valid == null) continue;
            String clean = title == null ? "" : AyanamiWebSearch.clean(title, 120);
            if (clean.isEmpty()) clean = "Source";
            parsed.add(new Source(clean, "", valid));
        }
        json.endArray();
    }

    private static String readReason(JsonReader json) throws IOException {
        String reason = null;
        json.beginObject();
        while (json.hasNext()) {
            if ("reason".equals(json.nextName())) reason = readString(json);
            else json.skipValue();
        }
        json.endObject();
        return reason;
    }

    private static Usage readUsage(JsonReader json) throws IOException {
        long input = -1;
        long output = -1;
        long total = -1;
        json.beginObject();
        while (json.hasNext()) {
            switch (json.nextName()) {
                case "input_tokens":
                    input = AyanamiChatApi.readTokenCount(json);
                    break;
                case "output_tokens":
                    output = AyanamiChatApi.readTokenCount(json);
                    break;
                case "total_tokens":
                    total = AyanamiChatApi.readTokenCount(json);
                    break;
                default:
                    json.skipValue();
            }
        }
        json.endObject();
        return new Usage(input, output, total);
    }

    private static String readString(JsonReader json) throws IOException {
        if (json.peek() == JsonToken.STRING) return json.nextString();
        json.skipValue();
        return null;
    }

    private static final class Parsed {

        final StringBuilder text = new StringBuilder();
        final List<Source> sources = new ArrayList<>(MAX_SOURCES);
        final Set<String> seen = new HashSet<>();
        boolean searched;

        void append(String next) throws IOException {
            if (next.isEmpty()) return;
            if (text.length() + next.length() + (text.length() == 0 ? 0 : 1) > AyanamiChatApi.MAX_REPLY_CHARS)
                throw new IOException();
            if (text.length() != 0) text.append('\n');
            text.append(next);
        }

        void add(Source source) {
            if (sources.size() < MAX_SOURCES && seen.add(source.url)) sources.add(source);
        }
    }
}
