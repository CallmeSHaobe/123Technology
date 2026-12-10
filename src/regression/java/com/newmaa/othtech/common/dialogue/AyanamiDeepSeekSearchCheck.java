package com.newmaa.othtech.common.dialogue;

import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.newmaa.othtech.common.dialogue.AyanamiDeepSeekSearch.SearchState;
import com.newmaa.othtech.common.dialogue.AyanamiWebSearch.Source;

/** Offline fixtures for DeepSeek's official Chat Completions Web Tools extension. */
public final class AyanamiDeepSeekSearchCheck {

    private AyanamiDeepSeekSearchCheck() {}

    public static void main(String[] args) {
        run();
        System.out.println("Ayanami DeepSeek search: native request, execution states, citations and Unicode verified");
    }

    static void run() {
        JsonObject request = json(
            "{\"model\":\"deepseek-flash\",\"reasoning_effort\":\"high\","
                + "\"tool_choice\":\"none\",\"max_tool_calls\":1,\"tools\":[{\"type\":\"deepseek_read_url\"}]}");
        AyanamiDeepSeekSearch.addTool(request);
        JsonArray tools = request.getAsJsonArray("tools");
        check(
            tools.size() == 1 && "deepseek_web_search".equals(
                tools.get(0)
                    .getAsJsonObject()
                    .get("type")
                    .getAsString()));
        check(
            "disabled".equals(
                request.getAsJsonObject("thinking")
                    .get("type")
                    .getAsString())
                && !request.get("stream")
                    .getAsBoolean()
                && !request.has("tool_choice")
                && !request.has("reasoning_effort")
                && !request.has("max_tool_calls"));

        expect(SearchState.NOT_RUN, response(""));
        expect(SearchState.NO_RESULTS, response(call("completed", "[]")));
        expect(SearchState.FAILED, response(call("failed", "null")));
        expect(SearchState.FAILED, response(call("completed", "null")));
        expect(SearchState.FAILED, response(call("completed", "[{\"type\":\"url\",\"url\":\"file:///tmp/x\"}]")));
        expect(SearchState.FAILED, json("{\"error\":{\"code\":\"server_error\"},\"usage\":{}}"));
        expect(
            SearchState.FAILED,
            json(
                "{\"choices\":[{\"message\":{\"content\":\"Alpha\"}}],"
                    + "\"usage\":{\"server_tool_use\":{\"tool_search\":1}}}"));

        String sources = "[{\"type\":\"url\",\"url\":\"https://a.example/\",\"title\":\"A\"},"
            + "{\"type\":\"url\",\"url\":\"HTTPS://b.example/\",\"title\":\"B\",\"snippet\":\"hello\\nworld\"},"
            + "{\"type\":\"url\",\"url\":\"https://u:p@invalid.example/\"}]";
        String annotations = ",\"annotations\":["
            + "{\"type\":\"url_citation\",\"url_citation\":{\"url\":\"https://b.example/\",\"title\":\"Official B\","
            + "\"start_index\":0,\"end_index\":2}},"
            + "{\"type\":\"url_citation\",\"url_citation\":{\"url\":\"https://b.example/\","
            + "\"start_index\":0,\"end_index\":2}},"
            + "{\"type\":\"url_citation\",\"url_citation\":{\"url\":\"https://a.example/\","
            + "\"start_index\":2,\"end_index\":500}}]";
        JsonObject result = response(call("completed", sources) + annotations);
        expect(SearchState.HAS_RESULTS, result);
        List<Source> displayed = AyanamiDeepSeekSearch.sources(result);
        check(
            displayed.size() == 2 && displayed.get(0).url.equals("https://b.example/")
                && displayed.get(0).title.equals("Official B")
                && displayed.get(0).snippet.equals("hello world"));
        check("甲😀[1]乙丙".equals(AyanamiDeepSeekSearch.speech(result, displayed)));
        check("甲😀乙丙".equals(AyanamiDeepSeekSearch.speech(result, displayed.subList(1, 2))));
        expect(SearchState.NOT_RUN, response(annotations));
    }

    private static String call(String status, String sources) {
        return ",\"server_tool_calls\":[{\"calls\":[{\"type\":\"deepseek_web_search\",\"kind\":\"search\","
            + "\"action\":{\"type\":\"search\"},\"status\":\""
            + status
            + "\",\"sources\":"
            + sources
            + "}]}]";
    }

    private static JsonObject response(String extra) {
        return json("{\"choices\":[{\"message\":{\"content\":\"甲😀乙丙\"" + extra + "}}]}");
    }

    private static JsonObject json(String value) {
        return new JsonParser().parse(value)
            .getAsJsonObject();
    }

    private static void expect(SearchState expected, JsonObject response) {
        SearchState actual = AyanamiDeepSeekSearch.state(response);
        if (expected != actual) throw new AssertionError("Expected " + expected + ", got " + actual);
        if (expected != SearchState.HAS_RESULTS) check(
            AyanamiDeepSeekSearch.sources(response)
                .isEmpty());
    }

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Unexpected DeepSeek web search fixture output");
    }
}
