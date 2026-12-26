package com.newmaa.othtech.common.music.codec.json;

import static com.newmaa.othtech.common.music.codec.MusicCodecException.require;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.Writer;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.newmaa.othtech.common.music.codec.MusicCodec;
import com.newmaa.othtech.common.music.codec.MusicCodecException;
import com.newmaa.othtech.common.music.score.MusicEffects;
import com.newmaa.othtech.common.music.score.MusicInstrument;
import com.newmaa.othtech.common.music.score.MusicLayer;
import com.newmaa.othtech.common.music.score.MusicMetadata;
import com.newmaa.othtech.common.music.score.MusicScore;
import com.newmaa.othtech.common.music.score.MusicTrack;
import com.newmaa.othtech.common.music.score.NoteEvent;
import com.newmaa.othtech.common.music.score.TempoMap;
import com.newmaa.othtech.common.music.validation.MusicLimits;
import com.newmaa.othtech.common.music.validation.MusicValidator;

public final class MusicJsonCodec implements MusicCodec {

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping()
        .create();

    @Override
    public byte[] encode(MusicScore score) {
        StringBuilder buffer = new StringBuilder();
        GSON.toJson(score, new Writer() {

            public void write(char[] chars, int start, int size) {
                require(buffer.length() + size <= MusicLimits.BYTES, "JSON exceeds 16 MiB");
                buffer.append(chars, start, size);
            }

            public void flush() {}

            public void close() {}
        });
        byte[] bytes = buffer.toString()
            .getBytes(StandardCharsets.UTF_8);
        require(bytes.length <= MusicLimits.BYTES, "JSON exceeds 16 MiB");
        return bytes;
    }

    public static JsonReader reader(byte[] bytes) {
        require(bytes.length <= MusicLimits.BYTES, "JSON exceeds 16 MiB");
        checkBounds(bytes);
        Reader input = new InputStreamReader(new ByteArrayInputStream(bytes), StandardCharsets.UTF_8.newDecoder());
        return new JsonReader(input);
    }

    // Gson 2.2.4 builds a whole string before returning it. Bound raw tokens before allocation;
    // escaped UTF-16 code units may take six bytes each. Validate decoded UTF-8 separately.
    private static void checkBounds(byte[] bytes) {
        int depth = 0, start = -1;
        for (int i = 0; i < bytes.length; i++) {
            byte b = bytes[i];
            if (start >= 0) {
                require(i - start <= 6 * MusicLimits.STRING_BYTES, "Oversized JSON string");
                require(b < 0 || b >= 32, "Unescaped control character");
                if (b == '\\') i++;
                else if (b == '"') start = -1;
            } else if (b == '"') start = i + 1;
            else if (b == '{' || b == '[') require(++depth <= MusicLimits.DEPTH, "JSON too deep");
            else if (b == '}' || b == ']') require(--depth >= 0, "Unexpected closing delimiter");
        }
        require(start < 0 && depth == 0, "Truncated JSON");
    }

    @Override
    public MusicScore decode(byte[] bytes) {
        try (JsonReader in = reader(bytes)) {
            Fields root = new Fields(in, "root", 1);
            require("OTHMusic".equals(root.string("format")) && root.integer("version") == 1, "Unknown music format");
            MusicScore score = new MusicScore(
                root.take("metadata", MusicMetadata.class),
                root.take("timeline", TempoMap.class),
                root.list("layers"),
                root.list("instruments"),
                root.list("notes"),
                root.optional("oth", null),
                root.optional("nbsSha256", null));
            root.finish();
            require(in.peek() == JsonToken.END_DOCUMENT, "Trailing JSON data");
            return score;
        } catch (MusicCodecException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            throw new MusicCodecException("Invalid OTHMusic JSON: " + e.getMessage(), e);
        }
    }

    public MusicScore attach(MusicScore base, byte[] json) {
        MusicScore side = decode(json);
        require(
            base.nbsSha256 != null && base.nbsSha256.equalsIgnoreCase(side.nbsSha256),
            "Missing or stale NBS digest");
        require(sameBase(base, side), "JSON base score differs from NBS");
        return base.withEnhancement(side.oth, base.nbsSha256);
    }

    private static boolean sameBase(MusicScore a, MusicScore b) {
        if (a.notes.size() != b.notes.size()) return false;
        for (int i = 0; i < a.notes.size(); i++) {
            NoteEvent x = a.notes.get(i), y = b.notes.get(i);
            if (x.position() != y.position() || x.instrument != y.instrument
                || x.key != y.key
                || x.velocity != y.velocity
                || x.panning != y.panning
                || x.pitch != y.pitch) return false;
        }
        return GSON.toJson(a.metadata)
            .equals(GSON.toJson(b.metadata))
            && GSON.toJson(a.timeline)
                .equals(GSON.toJson(b.timeline))
            && GSON.toJson(a.layers)
                .equals(GSON.toJson(b.layers))
            && GSON.toJson(a.instruments)
                .equals(GSON.toJson(b.instruments));
    }

    // Hold only one record's fields at a time; array elements become immutable values immediately.
    private static final class Fields {

        private final Map<String, Object> values = new HashMap<>();

        Fields(JsonReader in, String kind, int depth) throws IOException {
            require(depth <= MusicLimits.DEPTH, "JSON too deep");
            in.beginObject();
            while (in.hasNext()) {
                String key = in.nextName();
                require(
                    key.length() <= 32 && values.size() < 16 && !values.containsKey(key),
                    "Invalid or duplicate property");
                Object value;
                switch (kind + "." + key) {
                    case "root.metadata":
                    case "root.timeline":
                    case "root.oth":
                    case "oth.effects":
                        value = new Fields(in, key, depth + 1).build(key);
                        break;
                    case "root.notes":
                    case "oth.events":
                        value = array(in, key, MusicLimits.NOTES, depth + 1);
                        break;
                    case "root.layers":
                    case "oth.tracks":
                        value = array(in, key, MusicLimits.LAYERS, depth + 1);
                        break;
                    case "root.instruments":
                        value = array(in, key, 240, depth + 1);
                        break;
                    case "tracks.layers":
                        value = array(in, "index", MusicLimits.LAYERS, depth + 1);
                        break;
                    case "oth.sampleMidi":
                        value = array(in, key, 20, depth + 1);
                        break;
                    default:
                        switch (in.peek()) {
                            case BOOLEAN:
                                value = in.nextBoolean();
                                break;
                            case NUMBER:
                                value = number(in);
                                break;
                            case STRING:
                                String text = in.nextString();
                                MusicValidator.text(text);
                                value = text;
                                break;
                            default:
                                throw new MusicCodecException("Invalid value for " + key);
                        }
                }
                values.put(key, value);
            }
            in.endObject();
        }

        private static BigDecimal number(JsonReader in) throws IOException {
            require(in.peek() == JsonToken.NUMBER, "Expected number");
            String literal = in.nextString();
            require(literal.length() <= 64, "Numeric literal too long");
            BigDecimal n = new BigDecimal(literal);
            require(n.scale() >= -308 && n.scale() <= 324 && Double.isFinite(n.doubleValue()), "Number out of range");
            return n;
        }

        private static List<Object> array(JsonReader in, String kind, int limit, int depth) throws IOException {
            require(depth <= MusicLimits.DEPTH, "JSON too deep");
            List<Object> items = new ArrayList<>();
            in.beginArray();
            while (in.hasNext()) {
                require(items.size() < limit, "Too many " + kind);
                if (kind.equals("index")) items.add(number(in).intValueExact());
                else if (kind.equals("sampleMidi")) items.add(number(in).doubleValue());
                else items.add(new Fields(in, kind, depth + 1).build(kind));
            }
            in.endArray();
            return items;
        }

        private Object build(String kind) {
            Object result;
            switch (kind) {
                case "metadata":
                    result = new MusicMetadata(
                        optional("title", ""),
                        optional("author", ""),
                        optional("originalAuthor", ""),
                        optional("description", ""),
                        optional("autoSave", false),
                        integer("autoSaveMinutes", 10),
                        integer("timeSignature", 4),
                        integer("minutesSpent", 0),
                        integer("leftClicks", 0),
                        integer("rightClicks", 0),
                        integer("blocksAdded", 0),
                        integer("blocksRemoved", 0),
                        optional("source", ""));
                    break;
                case "timeline":
                    result = new TempoMap(
                        decimal("tempo").movePointRight(2)
                            .intValueExact(),
                        integer("lengthTicks"),
                        optional("loop", false),
                        integer("maxLoops", 0),
                        integer("loopStart", 0));
                    break;
                case "layers":
                    result = new MusicLayer(
                        integer("id"),
                        optional("name", ""),
                        optional("locked", false),
                        optional("solo", false),
                        integer("volume", 100),
                        integer("panning", 100));
                    break;
                case "instruments":
                    result = new MusicInstrument(
                        string("name"),
                        string("sound"),
                        integer("key", 45),
                        optional("pressKey", false));
                    break;
                case "notes":
                    result = new NoteEvent(
                        integer("tick"),
                        integer("layer"),
                        integer("instrument"),
                        integer("key"),
                        integer("velocity", 100),
                        integer("panning", 100),
                        integer("pitch", 0));
                    break;
                case "oth":
                    result = new MusicEnhancement(
                        decimal("durationUs").longValueExact(),
                        optional("tracks", Collections.emptyList()),
                        optional("events", Collections.emptyList()),
                        optional("effects", new MusicEffects(false, 0, false, "")),
                        optional("tuningHz", BigDecimal.valueOf(440)).doubleValue(),
                        optional("sampleMidi", Collections.emptyList()));
                    break;
                case "tracks":
                    result = new MusicTrack(string("id"), optional("name", ""), list("layers"));
                    break;
                case "events":
                    result = new MusicEnhancement.Event(
                        integer("tick"),
                        integer("layer"),
                        decimal("timeUs").longValueExact(),
                        decimal("durationUs").longValueExact(),
                        decimal("gain").doubleValue(),
                        decimal("pan").doubleValue());
                    break;
                case "effects":
                    result = new MusicEffects(
                        optional("sustain", false),
                        optional("reverb", BigDecimal.ZERO).doubleValue(),
                        optional("compression", false),
                        optional("preset", ""));
                    break;
                default:
                    throw new MusicCodecException("Unknown object " + kind);
            }
            finish();
            return result;
        }

        private void finish() {
            if (!values.isEmpty()) throw new MusicCodecException(
                "Unknown field: " + values.keySet()
                    .iterator()
                    .next());
        }

        private <T> T take(String key, Class<T> type) {
            require(values.containsKey(key), "Missing " + key);
            return type.cast(values.remove(key));
        }

        @SuppressWarnings("unchecked")
        private <T> T optional(String key, T fallback) {
            return values.containsKey(key) ? (T) values.remove(key) : fallback;
        }

        @SuppressWarnings("unchecked")
        private <T> List<T> list(String key) {
            return take(key, List.class);
        }

        private String string(String key) {
            return take(key, String.class);
        }

        private BigDecimal decimal(String key) {
            return take(key, BigDecimal.class);
        }

        private int integer(String key) {
            return decimal(key).intValueExact();
        }

        private int integer(String key, int fallback) {
            return values.containsKey(key) ? integer(key) : fallback;
        }
    }
}
