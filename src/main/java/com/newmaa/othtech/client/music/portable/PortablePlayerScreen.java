package com.newmaa.othtech.client.music.portable;

import static com.newmaa.othtech.client.music.portable.PlayerSkin.*;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;

import com.cleanroommc.modularui.api.UpOrDown;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.drawable.GuiDraw;
import com.cleanroommc.modularui.factory.ClientGUI;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.ModularScreen;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.StringValue;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;
import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.client.music.engine.MusicEngine;
import com.newmaa.othtech.client.music.engine.MusicMixer;
import com.newmaa.othtech.client.music.engine.MusicScheduler;
import com.newmaa.othtech.client.music.portable.PortablePlayerClient.Song;
import com.newmaa.othtech.client.music.sample.InstrumentSample;
import com.newmaa.othtech.client.music.sample.SampleResolver;
import com.newmaa.othtech.client.music.sample.VanillaAssetDownloader;
import com.newmaa.othtech.common.ModConfigDirectory;
import com.newmaa.othtech.utils.OTHLocalization;

/** A local ModularUI screen: no container, inventory slots or score synchronization. */
public final class PortablePlayerScreen extends ModularScreen {

    private static final int LIBRARY = 0, NOW = 1, MIX = 2, SETTINGS = 3, SAMPLES = 4, CONSENT = 5;
    private static final String[] TITLES = { "library", "now", "mix", "settings", "samples", "grant" };
    private static final int WIDTH = 292, HEIGHT = 218;
    private final PortablePlayerClient player;
    private final ParentWidget<?>[] pages = new ParentWidget<?>[TITLES.length];
    private final List<Song> rows = new ArrayList<>();
    private int page, previous, scroll, sort, filter, indexed = -1;
    private String query = "", selected = "";
    private double seek = -1;
    private MusicEngine seeking;

    static void open(PortablePlayerClient player) {
        UISettings settings = new UISettings();
        settings.getRecipeViewerSettings()
            .disable();
        ClientGUI.open(new PortablePlayerScreen(player), settings);
    }

    static void closeIfOpen() {
        if (ModularScreen.getCurrent() instanceof PortablePlayerScreen) ClientGUI.close();
    }

    private PortablePlayerScreen(PortablePlayerClient player) {
        super(OTHTechnology.MODID, ModularPanel.defaultPanel("portable_music", WIDTH, HEIGHT));
        this.player = player;
        pausesGame(false);
        selected = player.prefs.selected;
        page = player.engine == null ? LIBRARY : NOW;
        ModularPanel panel = getMainPanel().background((ctx, x, y, w, h, theme) -> drawPanel())
            .disableHoverBackground();
        for (int i = 0; i < pages.length; i++) {
            pages[i] = new ParentWidget<>().size(WIDTH, HEIGHT)
                .pos(0, 0);
            pages[i].setEnabled(i == page);
            panel.child(pages[i]);
        }
        for (int i = 0; i < 4; i++) {
            int tab = i;
            panel.child(
                control(249, 31 + 30 * i, 31, 28, () -> drawTab(tab), () -> { if (page != CONSENT) show(tab); })
                    .tooltip(t -> t.addLine(IKey.lang("oth.music." + TITLES[tab]))));
        }
        library();
        now();
        mix();
        settings();
        samples();
        consent();
    }

    private static String tr(String id) {
        return OTHLocalization.text("oth.music." + id);
    }

    private void show(int next) {
        getContext().removeFocus();
        pages[page].setEnabled(false);
        previous = page;
        page = next;
        scroll = 0;
        seeking = null;
        pages[page].setEnabled(true);
        if (page == LIBRARY) refreshRows();
    }

    @Override
    public void onUpdate() {
        if (page != CONSENT && player.bank != null
            && !player.settings.asked
            && !player.bank.missing()
                .isEmpty())
            show(CONSENT);
        if (page == LIBRARY && indexed != player.songs.size()) refreshRows();
        if (seeking != player.engine) seeking = null;
        clamp();
        super.onUpdate();
    }

    @Override
    public void onClose() {
        player.save();
        super.onClose();
    }

    private void clamp() {
        int max = page == LIBRARY ? rows.size() - 5
            : page == SAMPLES ? 15
                : page == MIX && player.engine != null ? player.engine.mixer.channels.length - 10 : 0;
        scroll = Math.max(0, Math.min(scroll, max));
    }

    @Override
    public boolean onMouseScroll(UpOrDown direction, int amount) {
        if (super.onMouseScroll(direction, amount)) return true;
        scroll += direction.isUp() ? -1 : 1;
        clamp();
        return true;
    }

    @Override
    public boolean onMouseRelease(int button) {
        if (button == 0 && seeking != null) {
            if (seeking == player.engine && !player.loading) player.seek((long) (seeking.schedule.length * seek));
            seeking = null;
        }
        return super.onMouseRelease(button);
    }

    private static ButtonWidget<?> control(int x, int y, int w, int h, Runnable paint, Runnable click) {
        return surface(x, y, w, h, paint).onMousePressed(mouse -> {
            if (mouse != 0) return false;
            click.run();
            return true;
        });
    }

    private static ButtonWidget<?> surface(int x, int y, int w, int h, Runnable paint) {
        ButtonWidget<?> button = new ButtonWidget<>().pos(x, y)
            .size(w, h);
        button.background((ctx, a, b, width, height, theme) -> {
            paint.run();
            if (button.isHovering()) GuiDraw.drawRect(1, 1, w - 2, h - 2, 0x24ffffff);
        })
            .disableHoverBackground();
        return button;
    }

    private static ButtonWidget<?> button(int x, int y, int w, Supplier<String> caption, BooleanSupplier active,
        Runnable action) {
        return control(x, y, w, 19, () -> {
            boolean on = active.getAsBoolean();
            key(0, 0, w, 19, on);
            center(caption.get(), 2, 6, w - 4, on ? GREEN : WHITE);
        }, action);
    }

    private static ButtonWidget<?> button(int x, int y, int w, String id, Runnable action) {
        return button(x, y, w, () -> tr(id), () -> false, action);
    }

    private static final class Fader extends ButtonWidget<Fader> {

        private final DoubleConsumer change;
        private final int width;

        Fader(int x, int y, int width, int color, DoubleSupplier value, DoubleConsumer change) {
            this.change = change;
            this.width = width;
            pos(x, y - 3).size(width, 11)
                .playClickSound(false);
            background((ctx, a, b, w, h, theme) -> {
                int offset = (int) Math.round(Math.max(0, Math.min(1, value.getAsDouble())) * (w - 6));
                bevel(0, 3, w, 5, INK, SHADOW, LIGHT, 1);
                rect(1, 4, offset + 2, 2, color);
                bevel(offset, 1, 6, 9, isHovering() ? GOLD : MUTED, WHITE, INK, 1);
                rect(offset + 2, 3, 1, 5, DIM);
            }).disableHoverBackground()
                .onMousePressed(mouse -> {
                    if (mouse != 0) return false;
                    move();
                    return true;
                });
        }

        private void move() {
            change.accept(Math.max(0, Math.min(1, (getContext().getMouseX() - 3.0) / (width - 6))));
        }

        @Override
        public void onMouseDrag(int button, long elapsed) {
            if (button == 0) move();
        }
    }

    private void drawTab(int index) {
        boolean active = index == page || index == SETTINGS && page >= SAMPLES;
        bevel(3, 0, 28, 28, active ? BASE : DIM, active ? LIGHT : BASE, SHADOW, 2);
        if (active) {
            rect(0, 2, 6, 24, BASE);
            rect(0, 9, 2, 10, 0x223d90);
        } else key(6, 3, 21, 22, false);
        icon(index, 16, 13);
    }

    private void drawPanel() {
        bevel(10, 4, 174, 22, BASE, LIGHT, SHADOW, 3);
        icon(NOTE, 22, 14);
        text(OTHLocalization.text("item.itemPortableMusicPlayer.name"), 33, 11, 145, SHADOW);
        bevel(10, 23, 242, 190, BASE, LIGHT, SHADOW, 3);
        well(16, 29, 230, page == MIX || page == CONSENT ? 137 : 109);
        rect(24, 49, 214, 1, 0x303748);
        if (page == NOW) icon(player.playing ? PLAY : IDLE, 29, 40);
        String title = page == NOW && !player.playing ? player.pcm != null ? "loading" : "idle" : TITLES[page];
        text(tr(title), page == NOW ? 40 : 24, 36, 117, GREEN);
        icon(BOLT, 165, 40);
        text("LV", 176, 36, 15, GOLD);
        int pct = Math.max(0, Math.min(100, player.charge / 1000));
        rect(193, 36, 23, 9, MUTED);
        rect(216, 39, 2, 3, MUTED);
        rect(194, 37, 21, 7, 0);
        for (int i = 0; i < 5; i++) rect(195 + i * 4, 38, 3, 5, pct > i * 20 ? pct < 15 ? RED : GREEN : 0x364652);
        center(pct + "%", 218, 36, 27, WHITE);
        rect(17, 193, 227, 1, DIM);
        rect(17, 194, 227, 1, LIGHT);
        text(player.message.isEmpty() ? "OTH DIGITAL AUDIO" : tr(player.message), 19, 198, 125, SHADOW);
        if (player.engine != null) {
            text(player.engine.active + " / " + player.settings.polyphony, 148, 198, 52, SHADOW);
            text(
                (player.pcm == null ? 0 : player.pcm.output.buffered() * 1000 / MusicScheduler.RATE) + " ms",
                205,
                198,
                39,
                SHADOW);
        }
        switch (page) {
            case LIBRARY:
                if (rows.isEmpty()) center(tr("empty"), 20, 89, 221, MUTED);
                scrollbar(rows.size(), 5, 241, 52, 80);
                break;
            case NOW:
                drawNow();
                break;
            case MIX:
                drawMixer();
                break;
            case SETTINGS:
                drawSettings();
                break;
            case SAMPLES:
                drawSamples();
                break;
            case CONSENT:
                drawConsent();
                break;
        }
    }

    private static String time(long us) {
        long s = us / 1000000;
        return (s < 600 ? "0" : "") + s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60;
    }

    private void refreshRows() {
        rows.clear();
        indexed = player.songs.size();
        String q = query.toLowerCase(Locale.ROOT);
        for (Song song : player.songs.values()) {
            if (filter == 1 && !player.list.favorites.contains(song.id)
                || filter == 2 && !player.list.queue.contains(song.id)) continue;
            if ((song.id + " " + song.title + " " + song.author).toLowerCase(Locale.ROOT)
                .contains(q)) rows.add(song);
        }
        if (filter == 2) rows.sort(Comparator.comparingInt(s -> player.list.queue.indexOf(s.id)));
        else if (sort == 2) rows.sort(Comparator.comparingLong(s -> s.duration));
        else rows.sort(Comparator.comparing(s -> sort == 0 ? s.title : s.author, String.CASE_INSENSITIVE_ORDER));
        if (!rows.isEmpty() && rows.stream()
            .noneMatch(s -> s.id.equals(selected))) selected = rows.get(0).id;
        clamp();
    }

    private void favorite(String id) {
        if (id.isEmpty()) return;
        if (!player.list.favorites.remove(id)) player.list.favorites.add(id);
        indexed = -1;
    }

    private Song row(int n) {
        return scroll + n < rows.size() ? rows.get(scroll + n) : null;
    }

    private void library() {
        ParentWidget<?> p = pages[LIBRARY];
        p.child(
            new TextFieldWidget().pos(17, 142)
                .size(117, 19)
                .setMaxLength(80)
                .autoUpdateOnChange(true)
                .hintText(tr("search"))
                .hintColor(0xffa9b1cd)
                .setTextColor(0xffffffff)
                .background((ctx, x, y, w, h, theme) -> well(0, 0, w, h))
                .disableHoverBackground()
                .value(new StringValue.Dynamic(() -> query, value -> {
                    query = value;
                    scroll = 0;
                    refreshRows();
                })));
        p.child(button(136, 142, 52, () -> tr("sort" + sort), () -> false, () -> {
            sort = (sort + 1) % 3;
            scroll = 0;
            refreshRows();
        }));
        p.child(button(190, 142, 55, "refresh", () -> {
            indexed = -1;
            player.reload();
        }));
        for (int i = 0; i < 3; i++) {
            int f = i;
            p.child(button(17 + 54 * i, 168, 52, () -> tr("filter" + f), () -> filter == f, () -> {
                filter = f;
                scroll = 0;
                refreshRows();
            }));
        }
        p.child(
            button(
                179,
                168,
                66,
                () -> tr(player.list.queue.contains(selected) ? "unqueue" : "enqueue"),
                () -> false,
                () -> {
                    if (rows.isEmpty()) return;
                    if (!player.list.queue.remove(selected)) player.list.queue.add(selected);
                    refreshRows();
                }));
        for (int i = 0; i < 5; i++) {
            int n = i;
            p.child(surface(21, 51 + 16 * i, 199, 15, () -> {
                Song song = row(n);
                if (song == null) return;
                boolean current = song.id.equals(selected);
                if (current) rect(0, 0, 199, 15, 0x142857);
                if (current) icon(PLAY, 8, 7);
                else text(Integer.toString(scroll + n + 1), 2, 4, 17, MUTED);
                text(song.title, 20, 4, 106, song.broken ? RED : current ? GREEN : WHITE);
                text(
                    song.broken ? "ERR"
                        : (song.enhanced ? "OTH" : "NBS") + (song.compatible ? "*" : "") + (song.missing ? "!" : ""),
                    128,
                    4,
                    30,
                    song.broken ? RED : song.missing ? 0xff9933 : song.compatible ? GOLD : GREEN);
                text(time(song.duration), 162, 4, 37, WHITE);
            }).setEnabledIf(w -> row(n) != null)
                .onMousePressed(mouse -> selectRow(n, mouse))
                .tooltipAutoUpdate(true)
                .tooltipDynamic(t -> {
                    Song song = row(n);
                    if (song == null) return;
                    t.addLine(IKey.str(song.broken ? tr("broken") : song.title + " / " + song.author))
                        .addLine(IKey.str(song.id + ".nbs"));
                    if (song.compatible) t.addLine(IKey.lang("oth.music.compatible"));
                    if (song.missing) t.addLine(IKey.lang("oth.music.fallback"));
                }));
            p.child(control(221, 51 + 16 * i, 17, 15, () -> {
                Song song = row(n);
                if (song != null) icon(player.list.favorites.contains(song.id) ? HEART : EMPTY_HEART, 8, 7);
            }, () -> {
                Song song = row(n);
                if (song != null) favorite(song.id);
            }).setEnabledIf(w -> row(n) != null)
                .tooltip(t -> t.addLine(IKey.lang("oth.music.filter1"))));
        }
    }

    private boolean selectRow(int n, int mouse) {
        Song song = row(n);
        if (song == null || song.broken || mouse > 1) return false;
        selected = song.id;
        if (mouse == 0) {
            player.select(selected, true);
            show(NOW);
        }
        return true;
    }

    private void now() {
        ParentWidget<?> p = pages[NOW];
        p.child(new Fader(61, 124, 140, BLUE, this::progress, value -> {
            if (player.engine == null || player.loading || player.engine.schedule.length == 0) return;
            seeking = player.engine;
            seek = value;
        }));
        String[] tips = { "prev", "toggle", "stop", "next", "filter1" };
        Runnable[] actions = { () -> player.step(-1, false), player::toggle, () -> player.stop(true),
            () -> player.step(1, false), () -> favorite(player.prefs.selected) };
        for (int i = 0; i < actions.length; i++) {
            int n = i;
            p.child(control(17 + 28 * n, 141, 26, 23, () -> {
                key(0, 0, 26, 23, false);
                int symbol = PREV + n;
                if (n == 1 && player.pcm == null) symbol = PLAY;
                if (n == 4 && !player.list.favorites.contains(player.prefs.selected)) symbol = EMPTY_HEART;
                icon(symbol, 12, 11);
            }, actions[i]).tooltip(t -> t.addLine(IKey.lang("oth.music." + tips[n]))));
        }
        p.child(control(161, 141, 84, 23, () -> {
            key(0, 0, 84, 23, false);
            icon(LOOP, 14, 11);
            center(tr("mode" + player.list.mode), 24, 8, 58, WHITE);
        }, () -> player.list.mode = (player.list.mode + 1) % 4));
        for (int i = 0; i < 2; i++) {
            boolean enhanced = i == 1;
            p.child(control(17 + 71 * i, 169, 69, 19, () -> {
                boolean active = player.enhanced == enhanced;
                key(0, 0, 69, 19, active);
                rect(4, 6, 6, 7, INK);
                rect(5, 7, 4, 4, active ? GREEN : MUTED);
                center(
                    tr(enhanced ? "enhanced" : "standard"),
                    11,
                    6,
                    56,
                    active ? GREEN : canChangeMode() ? WHITE : MUTED);
            }, () -> { if (canChangeMode() && player.enhanced != enhanced) player.mode(); }));
        }
        p.child(
            new Fader(176, 176, 44, 0x3274db, () -> player.settings.volume, f -> player.settings.volume = (float) f));
    }

    private boolean canChangeMode() {
        return !player.loading && player.score != null && player.score.oth != null;
    }

    private double progress() {
        if (player.engine == null || player.engine.schedule.length <= 0) return 0;
        return seeking == player.engine ? seek : player.position / (double) player.engine.schedule.length;
    }

    private void drawNow() {
        MusicEngine engine = player.engine;
        Song song = player.songs.get(player.prefs.selected);
        String name = song == null ? player.prefs.selected : song.title;
        if (player.loading) name = tr("loading");
        else if (engine == null) name = tr("select");
        int pixels = Minecraft.getMinecraft().fontRenderer.getStringWidth(name);
        float scale = pixels <= 107 ? 2 : pixels <= 142 ? 1.5f : 1;
        label(name, 25, scale > 1 ? 54 : 58, 214, WHITE, scale, false);
        if (engine != null && !player.loading) {
            text(song == null ? "NBS" : "NBS v" + song.version, 25, 77, 49, GOLD);
            if (song != null) text(song.count + " " + tr("sounds"), 76, 77, 58, BLUE);
            text(engine.schedule.tracks.size() + " " + tr("tracks"), 136, 77, 62, BLUE);
            if (player.score.oth != null) text(player.score.oth.effects.preset, 201, 77, 37, MUTED);
            spectrum(player.pcm == null ? null : player.pcm.bands);
        }
        long length = engine == null ? 0 : engine.schedule.length;
        text(time(MusicScheduler.micros((long) (progress() * length))), 22, 122, 38, WHITE);
        text(time(MusicScheduler.micros(length)), 206, 122, 37, WHITE);
        icon(SPEAKER, 166, 178);
        center(percent(player.settings.volume), 220, 175, 27, INK);
    }

    private static String percent(float value) {
        return Math.round(value * 100) + "%";
    }

    private MusicMixer.Channel channel(int n) {
        if (player.engine == null || scroll + n >= player.engine.mixer.channels.length) return null;
        return player.engine.mixer.channels[scroll + n];
    }

    private void mix() {
        ParentWidget<?> p = pages[MIX];
        for (int i = 0; i < 10; i++) {
            int n = i, x = 22 + 110 * (i / 5), y = 54 + 22 * (i % 5);
            p.child(new Fader(x, y + 13, 60, BLUE, () -> channel(n) == null ? 0 : channel(n).gain / 1.5, f -> {
                MusicMixer.Channel ch = channel(n);
                if (ch != null) ch.gain = (float) (f * 1.5);
            }).setEnabledIf(w -> channel(n) != null)
                .tooltipAutoUpdate(true)
                .tooltipDynamic(t -> {
                    if (channel(n) == null) return;
                    String name = player.engine.schedule.tracks.get(scroll + n);
                    if (Minecraft.getMinecraft().fontRenderer.getStringWidth(name + percent(channel(n).gain)) > 60)
                        t.addLine(IKey.str(name));
                }));
            for (int j = 0; j < 2; j++) {
                boolean solo = j == 1;
                p.child(control(x + 65 + j * 18, y + 1, 16, 17, () -> {
                    MusicMixer.Channel ch = channel(n);
                    if (ch == null) return;
                    boolean on = solo ? ch.solo : ch.mute;
                    key(0, 0, 16, 17, on);
                    center(solo ? "S" : "M", 0, 5, 16, on ? solo ? GREEN : RED : WHITE);
                }, () -> {
                    MusicMixer.Channel ch = channel(n);
                    if (ch == null) return;
                    if (solo) ch.solo = !ch.solo;
                    else ch.mute = !ch.mute;
                }).setEnabledIf(w -> channel(n) != null)
                    .tooltip(t -> t.addLine(IKey.lang(solo ? "oth.music.solo" : "oth.music.mute"))));
            }
        }
        p.child(
            button(
                17,
                169,
                113,
                "restore",
                () -> {
                    if (player.engine != null)
                        for (MusicMixer.Channel ch : player.engine.mixer.channels) ch.mute = ch.solo = false;
                }));
        p.child(button(132, 169, 113, "reset", () -> { if (player.engine != null) player.engine.mixer.reset(); }));
    }

    private void drawMixer() {
        if (player.engine == null) {
            center(tr("select"), 20, 104, 220, MUTED);
            return;
        }
        rect(127, 54, 1, 105, 0x303748);
        for (int i = 0; i < 10; i++) {
            MusicMixer.Channel ch = channel(i);
            if (ch == null) break;
            int x = 22 + 110 * (i / 5), y = 56 + 22 * (i % 5);
            String gain = percent(ch.gain);
            int split = 61 - Minecraft.getMinecraft().fontRenderer.getStringWidth(gain);
            text(player.engine.schedule.tracks.get(scroll + i), x, y, split - 1, ch.mute ? MUTED : WHITE);
            text(gain, x + split, y, 61 - split, ch.mute ? MUTED : BLUE);
        }
        scrollbar(player.engine.mixer.channels.length, 10, 242, 54, 106);
    }

    private void scrollbar(int total, int visible, int x, int y, int height) {
        if (total <= visible) return;
        int size = Math.max(3, height * visible / total);
        rect(x, y, 2, height, INK);
        rect(x, y + scroll * (height - size) / (total - visible), 2, size, MUTED);
    }

    private void settings() {
        ParentWidget<?> p = pages[SETTINGS];
        p.child(new Fader(89, 58, 110, BLUE, () -> player.settings.volume, v -> player.settings.volume = (float) v));
        p.child(new Fader(89, 75, 110, BLUE, () -> player.settings.duck, v -> player.settings.duck = (float) v));
        p.child(control(85, 87, 34, 16, () -> {
            key(0, 0, 34, 16, false);
            center(Integer.toString(player.settings.polyphony), 0, 4, 34, GOLD);
        }, () -> {
            player.settings.polyphony = player.settings.polyphony == 256 ? 32 : player.settings.polyphony * 2;
            player.reload();
        }));
        p.child(button(17, 142, 113, "samples", () -> show(SAMPLES)));
        p.child(button(132, 142, 113, "refresh", player::reload));
        p.child(button(17, 168, 113, () -> tr(player.settings.online ? "revoke" : "grant"), () -> false, () -> {
            if (player.settings.online) player.authorize(false);
            else show(CONSENT);
        }));
        p.child(button(132, 168, 113, "clear", player::clearCache));
    }

    private void drawSettings() {
        text(tr("volume"), 24, 56, 63, WHITE);
        text(percent(player.settings.volume), 210, 56, 32, BLUE);
        text(tr("duck"), 24, 73, 63, WHITE);
        text(percent(player.settings.duck), 210, 73, 32, BLUE);
        text(tr("voices"), 24, 91, 60, WHITE);
        int missing = player.bank == null ? -1
            : player.bank.missing()
                .size();
        text(tr("missing"), 125, 91, 78, WHITE);
        text(missing < 0 ? "..." : missing + "/20", 209, 91, 32, missing == 0 ? GREEN : GOLD);
        rect(24, 105, 214, 1, 0x303748);
        text(tr("official"), 24, 116, 125, WHITE);
        String status = player.downloading ? tr("downloaded") + " " + player.downloaded
            : tr(player.settings.online ? "allowed" : "denied");
        text(status, 155, 116, 84, player.settings.online ? GREEN : GOLD);
    }

    private void samples() {
        ParentWidget<?> p = pages[SAMPLES];
        for (int i = 0; i < 5; i++) {
            int n = i;
            p.child(control(195, 52 + 16 * i, 43, 15, () -> {
                key(0, 0, 43, 15, false);
                center(tr("preview"), 0, 4, 43, WHITE);
            }, () -> player.preview(scroll + n)).tooltipAutoUpdate(true)
                .tooltipDynamic(
                    t -> {
                        if (player.bank != null)
                            t.addLine(IKey.str(SampleResolver.name(scroll + n) + ": " + source(scroll + n)));
                    }));
        }
        p.child(button(17, 142, 113, "retry", () -> {
            if (player.settings.online) player.fill();
            else show(CONSENT);
        }));
        p.child(button(132, 142, 113, "refresh", player::reload));
        p.child(button(17, 168, 228, "back", () -> show(SETTINGS)));
    }

    private String source(int id) {
        InstrumentSample sample = player.bank.get(id);
        return (sample.id == id ? "" : sample.id == -1 ? "! " : "! " + SampleResolver.name(sample.id) + " / ")
            + sample.source;
    }

    private void drawSamples() {
        if (player.bank == null) return;
        for (int i = 0; i < 5; i++) {
            int id = scroll + i, y = 56 + 16 * i;
            text(SampleResolver.name(id), 23, y, 87, WHITE);
            text(source(id), 112, y, 81, player.bank.get(id).id == id ? BLUE : GOLD);
        }
        scrollbar(20, 5, 241, 52, 80);
    }

    private void consent() {
        pages[CONSENT].child(button(17, 169, 113, "offline", () -> {
            player.authorize(false);
            show(previous);
        }))
            .child(button(132, 169, 113, "grant", () -> {
                player.authorize(true);
                show(previous);
            }));
    }

    private void drawConsent() {
        if (player.bank == null) return;
        List<Integer> missing = player.bank.missing();
        int bytes = missing.stream()
            .mapToInt(VanillaAssetDownloader::bytes)
            .sum();
        text("Mojang / Minecraft 26.1", 23, 55, 218, GOLD);
        text(
            tr("missing") + ": " + missing.size() + "   ~" + ((bytes + 1023) / 1024) + " KiB + 536 KiB",
            23,
            68,
            218,
            WHITE);
        text("resources.download.minecraft.net", 23, 81, 218, BLUE);
        text("config/" + ModConfigDirectory.NAME + "/music-cache/", 23, 94, 218, MUTED);
        text("vanilla/26.1/", 23, 104, 218, MUTED);
        Minecraft.getMinecraft().fontRenderer.drawSplitString(tr("confirm"), 23, 119, 215, WHITE);
    }
}
