package com.newmaa.othtech.common.dialogue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.newmaa.othtech.common.dialogue.AyanamiWebSearch.Source;

/** Non-streaming DeepSeek Chat Completions Web Tools wire format. Does not perform network I/O. */
final class AyanamiDeepSeekSearch {

    private static final String TOOL = "deepseek_web_search";
    private static final int MAX_SOURCES = 4;
    private static final int MAX_ENTRIES = 64;
    private static final int MAX_SPANS_PER_SOURCE = 8;
    private static final int MAX_TEXT_CHARS = 8192;

    enum SearchState {
        NOT_RUN,
        NO_RESULTS,
        HAS_RESULTS,
        FAILED
    }

    private AyanamiDeepSeekSearch() {}

    static void addTool(JsonObject request) {
        JsonObject tool = new JsonObject();
        tool.addProperty("type", TOOL);
        JsonArray tools = new JsonArray();
        tools.add(tool);
        request.add("tools", tools);
        // Thinking mode also opens result pages. Non-thinking uses the normal text search path.
        JsonObject thinking = new JsonObject();
        thinking.addProperty("type", "disabled");
        request.add("thinking", thinking);
        request.addProperty("stream", false);
        request.remove("reasoning_effort");
        request.remove("web_search_options");
        // Native search cannot be forced. max_tool_calls is not a Chat Completions control.
        request.remove("tool_choice");
        request.remove("max_tool_calls");
    }

    static SearchState state(JsonObject response) {
        return inspect(response).state;
    }

    static List<Source> sources(JsonObject response) {
        return inspect(response).sources;
    }

    /** Adds only validated annotation positions, numbered against the exact list to display. */
    static String speech(JsonObject response, List<Source> displayed) {
        JsonObject message = firstAssistant(response);
        String text = string(message, "content");
        if (text.isEmpty() || text.length() > MAX_TEXT_CHARS || displayed == null || displayed.isEmpty()) return text;
        JsonArray annotations = array(message, "annotations");
        Map<String, Integer> numbers = new LinkedHashMap<>();
        for (int i = 0; i < displayed.size() && i < MAX_SOURCES; i++) numbers.put(displayed.get(i).url, i + 1);
        int[] counts = new int[MAX_SOURCES + 1];
        Map<Integer, Set<Integer>> positions = new TreeMap<>();
        int pointCount = text.codePointCount(0, text.length());
        for (int i = 0; i < size(annotations); i++) {
            JsonObject citation = citation(annotations.get(i));
            Integer number = numbers.get(url(citation));
            if (number == null || counts[number] >= MAX_SPANS_PER_SOURCE) continue;
            int start = nonNegativeInt(citation, "start_index");
            int end = nonNegativeInt(citation, "end_index");
            if (start < 0 || end <= start || end > pointCount) continue;
            int offset = text.offsetByCodePoints(0, end);
            if (positions.computeIfAbsent(offset, ignored -> new LinkedHashSet<>())
                .add(number)) counts[number]++;
        }
        if (positions.isEmpty()) return text;
        StringBuilder rendered = new StringBuilder(text.length());
        int from = 0;
        for (Map.Entry<Integer, Set<Integer>> entry : positions.entrySet()) {
            int offset = entry.getKey();
            rendered.append(text, from, offset);
            for (int number : entry.getValue()) rendered.append('[')
                .append(number)
                .append(']');
            from = offset;
        }
        return rendered.append(text, from, text.length())
            .toString();
    }

    private static Inspection inspect(JsonObject response) {
        JsonObject message = firstAssistant(response);
        if (message == null || object(response.get("error")) != null) return Inspection.empty(SearchState.FAILED);
        JsonArray steps = array(message, "server_tool_calls");
        Map<String, Source> indexed = new LinkedHashMap<>();
        boolean completed = false;
        boolean explicitEmpty = false;
        boolean failed = false;
        int visited = 0;
        for (int i = 0; i < size(steps) && visited < MAX_ENTRIES; i++) {
            JsonArray calls = array(object(steps.get(i)), "calls");
            for (int j = 0; j < size(calls) && visited < MAX_ENTRIES; j++, visited++) {
                JsonObject call = object(calls.get(j));
                if (!TOOL.equals(string(call, "type")) || !"search".equals(string(object(call.get("action")), "type")))
                    continue;
                String kind = string(call, "kind");
                if (!("search".equals(kind) || "deep_search".equals(kind))) continue;
                if (!"completed".equals(string(call, "status"))) {
                    failed = true;
                    continue;
                }
                completed = true;
                JsonArray values = array(call, "sources");
                if (values == null) {
                    failed = true;
                    continue;
                }
                if (values.size() == 0) explicitEmpty = true;
                int usable = 0;
                for (int k = 0; k < size(values) && indexed.size() < MAX_ENTRIES; k++) {
                    JsonObject source = object(values.get(k));
                    if (!"url".equals(string(source, "type"))) continue;
                    String url = url(source);
                    if (url == null) continue;
                    usable++;
                    indexed.putIfAbsent(url, new Source(title(source, url), clean(source, "snippet", 280), url));
                }
                if (values.size() > 0 && usable == 0 && indexed.size() < MAX_ENTRIES) failed = true;
            }
        }
        JsonObject usage = object(response.get("usage"));
        JsonObject toolUsage = usage == null ? null : object(usage.get("server_tool_use"));
        boolean counted = nonNegativeInt(toolUsage, "tool_search") > 0;
        if (!completed) return Inspection.empty(failed || counted ? SearchState.FAILED : SearchState.NOT_RUN);

        Map<String, Source> display = new LinkedHashMap<>();
        if (!indexed.isEmpty() || counted && !explicitEmpty) {
            JsonArray annotations = array(message, "annotations");
            for (int i = 0; i < size(annotations) && display.size() < MAX_SOURCES; i++) {
                JsonObject citation = citation(annotations.get(i));
                String url = url(citation);
                if (url == null) continue;
                Source source = indexed.get(url);
                // An annotation can refer to a result not among the returned search cards.
                String title = title(citation, url);
                if (title.equals(url) && source != null) title = source.title;
                display.putIfAbsent(url, new Source(title, source == null ? "" : source.snippet, url));
            }
        }
        for (Source source : indexed.values()) {
            if (display.size() >= MAX_SOURCES) break;
            display.putIfAbsent(source.url, source);
        }
        if (!display.isEmpty()) return new Inspection(
            SearchState.HAS_RESULTS,
            Collections.unmodifiableList(new ArrayList<>(display.values())));
        return Inspection.empty(explicitEmpty && !failed ? SearchState.NO_RESULTS : SearchState.FAILED);
    }

    private static JsonObject firstAssistant(JsonObject response) {
        JsonArray choices = array(response, "choices");
        JsonObject choice = choices == null || choices.size() == 0 ? null : object(choices.get(0));
        return choice == null ? null : object(choice.get("message"));
    }

    private static JsonObject citation(JsonElement element) {
        JsonObject annotation = object(element);
        return "url_citation".equals(string(annotation, "type")) ? object(annotation.get("url_citation")) : null;
    }

    private static String url(JsonObject object) {
        return AyanamiWebSearch.usableUrl(string(object, "url"));
    }

    private static String title(JsonObject entry, String url) {
        String title = clean(entry, "title", 120);
        return title.isEmpty() ? url : title;
    }

    private static String clean(JsonObject entry, String key, int max) {
        return AyanamiWebSearch.clean(string(entry, key), max);
    }

    private static int size(JsonArray value) {
        return value == null ? 0 : Math.min(MAX_ENTRIES, value.size());
    }

    private static JsonObject object(JsonElement value) {
        return value != null && value.isJsonObject() ? value.getAsJsonObject() : null;
    }

    private static JsonArray array(JsonObject object, String key) {
        JsonElement value = object == null ? null : object.get(key);
        return value != null && value.isJsonArray() ? value.getAsJsonArray() : null;
    }

    private static String string(JsonObject object, String key) {
        JsonElement value = object == null ? null : object.get(key);
        return value != null && value.isJsonPrimitive()
            && value.getAsJsonPrimitive()
                .isString() ? value.getAsString() : "";
    }

    private static int nonNegativeInt(JsonObject object, String key) {
        JsonElement value = object == null ? null : object.get(key);
        if (value == null || !value.isJsonPrimitive()
            || !value.getAsJsonPrimitive()
                .isNumber())
            return -1;
        String digits = value.getAsString();
        if (digits.length() > 9) return -1;
        for (int i = 0; i < digits.length(); i++) {
            if (digits.charAt(i) < '0' || digits.charAt(i) > '9') return -1;
        }
        return digits.isEmpty() ? -1 : Integer.parseInt(digits);
    }

    private static final class Inspection {

        final SearchState state;
        final List<Source> sources;

        Inspection(SearchState state, List<Source> sources) {
            this.state = state;
            this.sources = sources;
        }

        static Inspection empty(SearchState state) {
            return new Inspection(state, Collections.emptyList());
        }
    }
}
