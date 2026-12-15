package com.newmaa.othtech.common.dialogue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import javax.net.ssl.HttpsURLConnection;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

/** Server-side Brave Search client. Result links are data only; this class never visits them. */
final class AyanamiWebSearch {

    private static final String ENDPOINT = "https://api.search.brave.com/res/v1/web/search";
    private static final int MAX_KEY_CHARS = 512;
    private static final int MAX_QUERY_CHARS = 600;
    private static final int MAX_QUERY_WORDS = 75;
    private static final int MAX_RESPONSE_BYTES = 128 * 1024;
    private static final int MAX_RESULTS = 4;
    private static final int MAX_TITLE_CHARS = 120;
    private static final int MAX_SNIPPET_CHARS = 280;
    private static final int MAX_URL_CHARS = 1024;
    private static final int CONNECT_TIMEOUT_MS = 3000;
    private static final int READ_TIMEOUT_MS = 3500;
    private static final long RESPONSE_TIMEOUT_NS = 6_000_000_000L;
    private static final Pattern TAG = Pattern.compile("<[^<>]*>");
    private static final Pattern UNSAFE_URL_CHARS = Pattern.compile("[%](?:0[0-9a-fA-F]|1[0-9a-fA-F]|7[fF])|§");

    private AyanamiWebSearch() {}

    static List<Source> search(String apiKey, String query) throws IOException {
        if (!validKey(apiKey)) throw new IOException("Web search key is missing or invalid.");
        String encoded = encodeQuery(query);
        HttpsURLConnection connection = null;
        try {
            URL url = new URL(
                ENDPOINT + "?q="
                    + encoded
                    + "&count="
                    + MAX_RESULTS
                    + "&country=ALL&safesearch=strict&result_filter=web&text_decorations=false&extra_snippets=false");
            connection = (HttpsURLConnection) url.openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setUseCaches(false);
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.setRequestMethod("GET");
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("Accept-Encoding", "identity");
            connection.setRequestProperty("X-Subscription-Token", apiKey);
            long started = System.nanoTime();
            // Do not read error bodies, follow Location, or expose the provider's status text.
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK
                || connection.getContentLengthLong() > MAX_RESPONSE_BYTES) throw unavailable();
            try (InputStream input = connection.getInputStream()) {
                return parse(readResponse(input, started));
            }
        } catch (IOException | RuntimeException ignored) {
            // Network and JSON-parser errors can include request URLs or untrusted response text.
            throw unavailable();
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private static boolean validKey(String key) {
        if (key == null || key.isEmpty() || key.length() > MAX_KEY_CHARS) return false;
        for (int i = 0; i < key.length(); i++) {
            char c = key.charAt(i);
            if (c < '!' || c > '~') return false;
        }
        return true;
    }

    static String encodeQuery(String query) throws IOException {
        if (query == null || query.length() > MAX_QUERY_CHARS) throw invalidQuery();
        String normalized = clean(query, MAX_QUERY_CHARS);
        if (normalized.isEmpty() || normalized.split(" ", MAX_QUERY_WORDS + 1).length > MAX_QUERY_WORDS)
            throw invalidQuery();
        return URLEncoder.encode(normalized, StandardCharsets.UTF_8.name());
    }

    private static IOException invalidQuery() {
        return new IOException("Web search query is empty or exceeds its limit.");
    }

    private static IOException unavailable() {
        return new IOException("Web search is unavailable.");
    }

    private static String readResponse(InputStream input, long started) throws IOException {
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        byte[] bytes = new byte[4096];
        int read;
        while ((read = input.read(bytes)) != -1) {
            if (body.size() + read > MAX_RESPONSE_BYTES || System.nanoTime() - started > RESPONSE_TIMEOUT_NS)
                throw unavailable();
            body.write(bytes, 0, read);
        }
        if (System.nanoTime() - started > RESPONSE_TIMEOUT_NS) throw unavailable();
        return StandardCharsets.UTF_8.newDecoder()
            .decode(ByteBuffer.wrap(body.toByteArray()))
            .toString();
    }

    /** Parse only the web result fields used by dialogue. Missing web results are valid. */
    static List<Source> parse(String json) throws IOException {
        if (json == null || json.length() > MAX_RESPONSE_BYTES) throw unavailable();
        List<Source> sources = new ArrayList<>(MAX_RESULTS);
        Set<String> seen = new HashSet<>();
        try (JsonReader reader = new JsonReader(new StringReader(json))) {
            reader.beginObject();
            while (reader.hasNext()) {
                if ("web".equals(reader.nextName()) && reader.peek() == JsonToken.BEGIN_OBJECT) {
                    reader.beginObject();
                    while (reader.hasNext()) {
                        if ("results".equals(reader.nextName()) && reader.peek() == JsonToken.BEGIN_ARRAY) {
                            reader.beginArray();
                            while (reader.hasNext()) {
                                if (sources.size() >= MAX_RESULTS || reader.peek() != JsonToken.BEGIN_OBJECT) {
                                    reader.skipValue();
                                } else {
                                    Source result = readSource(reader);
                                    if (result != null && seen.add(result.url)) sources.add(result);
                                }
                            }
                            reader.endArray();
                        } else {
                            reader.skipValue();
                        }
                    }
                    reader.endObject();
                } else {
                    reader.skipValue();
                }
            }
            reader.endObject();
            if (reader.peek() != JsonToken.END_DOCUMENT) throw unavailable();
        } catch (IOException | RuntimeException ignored) {
            throw unavailable();
        }
        return Collections.unmodifiableList(sources);
    }

    private static Source readSource(JsonReader reader) throws IOException {
        String title = "";
        String snippet = "";
        String url = null;
        reader.beginObject();
        while (reader.hasNext()) {
            String field = reader.nextName();
            if (reader.peek() != JsonToken.STRING) {
                reader.skipValue();
            } else if ("title".equals(field)) {
                title = clean(
                    TAG.matcher(reader.nextString())
                        .replaceAll(""),
                    MAX_TITLE_CHARS);
            } else if ("description".equals(field)) {
                snippet = clean(
                    TAG.matcher(reader.nextString())
                        .replaceAll(""),
                    MAX_SNIPPET_CHARS);
            } else if ("url".equals(field)) {
                url = usableUrl(reader.nextString());
            } else {
                reader.skipValue();
            }
        }
        reader.endObject();
        if (url == null || (title.isEmpty() && snippet.isEmpty())) return null;
        return new Source(title, snippet, url);
    }

    static String usableUrl(String value) {
        if (value == null) return null;
        if (value.isEmpty() || value.length() > MAX_URL_CHARS
            || UNSAFE_URL_CHARS.matcher(value)
                .find())
            return null;
        try {
            URI uri = new URI(value);
            String scheme = uri.getScheme();
            if (!("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme)) || uri.getHost() == null
                || uri.getRawUserInfo() != null
                || uri.getPort() == 0
                || uri.getPort() > 65535
                || uri.getRawAuthority()
                    .endsWith(":"))
                return null;
            String host = uri.getHost()
                .toLowerCase(Locale.ROOT);
            if (host.endsWith(".")) host = host.substring(0, host.length() - 1);
            // Result links can now be opened by the player. Reject IP literals and local-only names without DNS.
            String tld = host.substring(host.lastIndexOf('.') + 1);
            if (host.indexOf('.') < 0 || !tld.matches("[a-z][a-z0-9-]*")
                || host.endsWith(".localhost")
                || host.endsWith(".local")
                || host.endsWith(".internal")
                || host.endsWith(".home.arpa")
                || host.endsWith(".lan")) return null;
            String ascii = uri.toASCIIString();
            return ascii.length() <= MAX_URL_CHARS ? scheme.toLowerCase(Locale.ROOT) + ascii.substring(scheme.length())
                : null;
        } catch (URISyntaxException | IllegalArgumentException ignored) {
            return null;
        }
    }

    /** Keep a single line, cap UTF-16 length without splitting code points, and strip display controls. */
    static String clean(String text, int limit) {
        StringBuilder clean = new StringBuilder(Math.min(text.length(), limit));
        boolean space = false;
        for (int i = 0; i < text.length();) {
            int point = text.codePointAt(i);
            int width = Character.charCount(point);
            i += width;
            if (point == '§') {
                if (i < text.length() && "0123456789abcdefklmnor".indexOf(Character.toLowerCase(text.charAt(i))) >= 0)
                    i++;
                continue;
            }
            int type = Character.getType(point);
            if (type == Character.FORMAT || type == Character.SURROGATE) continue;
            if (Character.isWhitespace(point) || Character.isSpaceChar(point) || Character.isISOControl(point)) {
                space = clean.length() > 0;
                continue;
            }
            if (clean.length() + width + (space ? 1 : 0) > limit) break;
            if (space) clean.append(' ');
            clean.appendCodePoint(point);
            space = false;
        }
        return clean.toString();
    }

    static final class Source {

        final String title;
        final String snippet;
        final String url;

        Source(String title, String snippet, String url) {
            this.title = title;
            this.snippet = snippet;
            this.url = url;
        }
    }
}
