package com.newmaa.othtech.client.music.portable;

import static com.newmaa.othtech.client.music.portable.PlayerSkin.*;
import static com.newmaa.othtech.network.music.BroadcastPacket.Action.*;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import com.cleanroommc.modularui.api.UpOrDown;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.factory.ClientGUI;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.ModularScreen;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.StringValue;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;
import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.client.music.portable.BroadcastClient.Station;
import com.newmaa.othtech.common.music.broadcast.BroadcastCatalog.Entry;
import com.newmaa.othtech.common.music.broadcast.BroadcastSong;
import com.newmaa.othtech.common.music.broadcast.BroadcastState;
import com.newmaa.othtech.network.music.BroadcastNetwork;
import com.newmaa.othtech.network.music.BroadcastPacket;
import com.newmaa.othtech.network.music.BroadcastPacket.Action;
import com.newmaa.othtech.utils.OTHLocalization;

/** Client-side MUI terminal. Commands, access rights, power and queue live on the server. */
final class BroadcastScreen extends ModularScreen {

    private static final int NOW = 0, LIBRARY = 1, MIXER = 2, SETTINGS = 3;
    private static final String[] TABS = { "now", "library", "mix", "settings" };
    private final ParentWidget<?>[] pages = new ParentWidget<?>[4];
    private final BroadcastClient client;
    private final Station station;
    private final List<Entry> catalog = new ArrayList<>(), visible = new ArrayList<>();
    private final List<String> names = new ArrayList<>();
    private List<Entry> local;
    private int page, source, sort, scroll, ticks, offset, timeout, sequence;
    private String query = "", message = "", trackSong = "", uploading = "";
    private Entry selected, confirm;
    private boolean sending, closed;
    private byte[] upload;
    private Fader drag;

    static void open(BroadcastClient client, Station station) {
        UISettings settings = new UISettings();
        settings.getRecipeViewerSettings()
            .disable();
        ClientGUI.open(new BroadcastScreen(client, station), settings);
    }

    private BroadcastScreen(BroadcastClient client, Station station) {
        super(OTHTechnology.MODID, ModularPanel.defaultPanel("mv_music", 284, 218));
        this.client = client;
        this.station = station;
        pausesGame(false);
        ModularPanel panel = getMainPanel().background((ctx, x, y, w, h, theme) -> paint())
            .disableHoverBackground();
        for (int i = 0; i < 4; i++) {
            int tab = i;
            pages[i] = new ParentWidget<>().size(284, 218)
                .pos(0, 0);
            pages[i].setEnabled(i == 0);
            panel.child(pages[i]);
            panel.child(control(9 + i * 67, 21, 65, 18, () -> {
                key(0, 0, 65, 18, tab == page);
                center(mv(TABS[tab]), 1, 5, 63, tab == page ? GREEN : WHITE);
            }, () -> show(tab)));
        }
        now();
        library();
        mixer();
        settings();
        if (s().song.isEmpty()) show(LIBRARY);
    }

    private BroadcastState s() {
        return station.state;
    }

    private static String mv(String key) {
        return OTHLocalization.text("oth.mv." + key);
    }

    private static String tr(String key) {
        return OTHLocalization.text("oth.music." + key);
    }

    private void show(int next) {
        pages[page].setEnabled(false);
        page = next;
        pages[page].setEnabled(true);
        scroll = 0;
        confirm = null;
        drag = null;
        if (page == LIBRARY) list();
        if (page == MIXER) tracks();
    }

    private void command(Action op, int arg, String key) {
        if (!s().edit) {
            message = "denied";
            return;
        }
        message = "";
        station.send(op, arg, key);
    }

    private void command(Action op, int arg) {
        command(op, arg, s().song);
    }

    private void paint() {
        bevel(1, 1, 282, 216, BASE, LIGHT, SHADOW, 3);
        icon(NOTE, 16, 11);
        label(OTHLocalization.text("ote.tn.redstone_music_player"), 28, 8, 186, INK, .92f, false);
        icon(BOLT, 224, 11);
        text("MV " + s().energy / 1280 + "%", 234, 8, 45, INK);
        well(9, 42, 266, page == NOW ? 97 : 121);
        if (page == NOW) {
            center(s().song.isEmpty() ? tr("select") : s().title, 14, 50, 256, WHITE);
            center(s().author, 14, 63, 256, MUTED);
            center(
                (s().enhanced ? "OTH+" : "NBS") + "  /  "
                    + s().instruments
                    + " "
                    + tr("sounds")
                    + "  /  "
                    + s().mix.length
                    + " "
                    + tr("tracks"),
                14,
                76,
                256,
                BLUE);
            spectrum(client.bands(station));
            text(BroadcastClient.time(station.position()), 15, 123, 42, GREEN);
            text(BroadcastClient.time(s().length), 230, 123, 42, GREEN);
            icon(SPEAKER, 18, 178);
            text(s().volume + "%", 137, 175, 30, INK);
        } else if (page == SETTINGS) {
            text(mv("radius") + ": " + s().radius + " m", 16, 49, 142, WHITE);
            text(mv("nearby") + ": " + s().listeners, 16, 147, 128, BLUE);
            text(s().energy + " / 128000 EU", 150, 147, 119, GREEN);
        } else if (page == LIBRARY && visible.isEmpty()) center(tr("empty"), 15, 90, 252, MUTED);
        else if (page == MIXER && s().mix.length == 0) center(tr("select"), 15, 90, 252, MUTED);
        rect(9, 194, 266, 1, DIM);
        String status = !uploading.isEmpty()
            ? mv("sending") + (upload == null ? "" : " " + offset * 100 / upload.length + "%")
            : confirm != null ? mv("confirm") + " " + confirm.title
                : !message.isEmpty() ? mv(message)
                    : s().lowPower ? mv("power") : s().active ? tr("playing") : mv("paused");
        if (page == LIBRARY) {
            rect(12, 138, 259, 22, 0x172b46);
            if (!message.isEmpty() || !uploading.isEmpty() || confirm != null) text(status, 16, 145, 212, GOLD);
            else text(
                (visible.isEmpty() ? 0 : scroll + 1) + "-"
                    + Math.min(scroll + 4, visible.size())
                    + " / "
                    + visible.size()
                    + "   "
                    + (source == 2 ? mv(s().upload ? "canUpload" : "noUpload") : tr("search")),
                16,
                145,
                212,
                MUTED);
        } else {
            text(status, 10, 201, 174, INK);
            text((s().active ? s().radius : 0) + " EU/t  " + s().radius + " m", 187, 201, 89, INK);
        }
    }

    private static ButtonWidget<?> control(int x, int y, int w, int h, Runnable draw, Runnable click) {
        ButtonWidget<?> b = new ButtonWidget<>().pos(x, y)
            .size(w, h);
        b.background((ctx, a, c, width, height, theme) -> {
            draw.run();
            if (b.isHovering()) com.cleanroommc.modularui.drawable.GuiDraw.drawRect(1, 1, w - 2, h - 2, 0x22ffffff);
        })
            .disableHoverBackground()
            .onMousePressed(mouse -> {
                if (mouse != 0) return false;
                click.run();
                return true;
            });
        return b;
    }

    private void button(int tab, int x, int y, int w, Supplier<String> label, Runnable click) {
        pages[tab].child(control(x, y, w, 18, () -> {
            key(0, 0, w, 18, false);
            center(label.get(), 2, 5, w - 4, WHITE);
        }, click));
    }

    private final class Fader extends ButtonWidget<Fader> {

        final int width, max;
        final IntConsumer submit;
        int value;

        Fader(int x, int y, int width, int max, IntSupplier read, IntConsumer submit) {
            this.width = width;
            this.max = max;
            this.submit = submit;
            pos(x, y).size(width, 12)
                .playClickSound(false);
            background((ctx, a, b, w, h, theme) -> {
                int n = drag == this ? value : read.getAsInt();
                if (n < 0) return;
                int px = (width - 6) * Math.min(n, max) / max;
                bevel(0, 4, width, 5, INK, SHADOW, LIGHT, 1);
                rect(1, 5, px + 2, 2, BLUE);
                bevel(px, 1, 6, 10, isHovering() ? GOLD : LIGHT, WHITE, INK, 1);
            }).disableHoverBackground()
                .onMousePressed(b -> {
                    if (b != 0 || read.getAsInt() < 0) return false;
                    drag = this;
                    move();
                    return true;
                });
        }

        private void move() {
            value = (int) Math.round(max * Math.min(1, Math.max(0, (getContext().getMouseX() - 3.0) / (width - 6))));
        }

        @Override
        public void onMouseDrag(int button, long elapsed) {
            if (drag == this) move();
        }
    }

    @Override
    public boolean onMouseRelease(int button) {
        if (button == 0 && drag != null) {
            drag.submit.accept(drag.value);
            drag = null;
        }
        return super.onMouseRelease(button);
    }

    private void now() {
        pages[NOW].child(
            new Fader(
                56,
                121,
                167,
                10000,
                () -> s().length == 0 ? 0 : (int) (station.position() * 10000 / s().length),
                n -> command(SEEK, n)));
        String[] hints = { "prev", "toggle", "stop", "next" };
        for (int i = 0; i < 4; i++) {
            int j = i;
            pages[NOW].child(control(10 + i * 39, 143, 36, 22, () -> {
                key(0, 0, 36, 22, false);
                icon(
                    j == 0 ? PREV : j == 1 ? s().enabled ? PAUSE : PlayerSkin.PLAY : j == 2 ? PlayerSkin.STOP : NEXT,
                    17,
                    10);
            }, () -> command(j == 1 ? TOGGLE : j == 2 ? Action.STOP : STEP, j == 0 ? -1 : 1))
                .tooltip(t -> t.addLine(IKey.lang("oth.music." + hints[j]))));
        }
        button(NOW, 168, 145, 105, () -> tr("mode" + s().mode), () -> command(MODE, (s().mode + 1) % 4));
        pages[NOW].child(new Fader(30, 173, 101, 100, () -> s().volume, v -> command(VOLUME, v)));
        button(
            NOW,
            168,
            170,
            105,
            () -> s().hasEnhancement ? tr(s().enhanced ? "enhanced" : "standard") : "NBS",
            () -> { if (s().hasEnhancement) command(ENHANCE, 0); });
    }

    private void library() {
        for (int i = 0; i < 4; i++) {
            int row = i;
            pages[LIBRARY].child(control(13, 46 + i * 23, 257, 22, () -> {
                if (row + scroll >= visible.size()) return;
                Entry e = visible.get(row + scroll);
                if (selected == e) rect(0, 0, 257, 22, 0x183c64);
                text(e.title, 3, 2, 165, e.id.isEmpty() ? RED : e.id.equals(s().song) ? GREEN : WHITE);
                text(e.author.isEmpty() ? e.file : e.author, 3, 12, 192, MUTED);
                text(BroadcastClient.time(e.length), 173, 2, 43, GOLD);
                text(e.id.isEmpty() ? "!" : e.enhancedLength > 0 ? "NBS+" : "NBS", 218, 2, 38, BLUE);
            }, () -> {
                if (row + scroll >= visible.size()) return;
                selected = visible.get(scroll + row);
                confirm = null;
                message = selected.id.isEmpty() ? "broken" : "";
            }));
        }
        button(LIBRARY, 232, 140, 17, () -> "<", () -> {
            scroll -= 4;
            clamp();
        });
        button(LIBRARY, 251, 140, 17, () -> ">", () -> {
            scroll += 4;
            clamp();
        });
        pages[LIBRARY].child(
            new TextFieldWidget().pos(9, 168)
                .size(92, 19)
                .setMaxLength(80)
                .autoUpdateOnChange(true)
                .setTextColor(0xffffffff)
                .background((ctx, x, y, w, h, theme) -> well(0, 0, w, h))
                .disableHoverBackground()
                .value(new StringValue.Dynamic(() -> query, v -> {
                    query = v;
                    scroll = 0;
                    filter();
                })));
        button(LIBRARY, 104, 168, 65, () -> mv("source" + source), () -> {
            source = (source + 1) % 3;
            list();
        });
        button(LIBRARY, 172, 168, 48, () -> tr("sort" + sort), () -> {
            sort = (sort + 1) % 3;
            filter();
        });
        button(LIBRARY, 223, 168, 51, () -> tr("refresh"), () -> {
            if (source == 0 && s().owner) station.send(REFRESH, 0, "");
            else list();
        });
        button(
            LIBRARY,
            10,
            198,
            76,
            () -> source == 2 ? mv(confirm == null ? "upload" : "publish") : mv("play"),
            () -> {
                if (selected == null || selected.id.isEmpty()) return;
                if (source == 2) publish();
                else if (s().edit) {
                    command(Action.PLAY, 0, selected.id);
                    show(NOW);
                } else message = "denied";
            });
        button(LIBRARY, 89, 198, 82, () -> source == 2 ? mv("cancel") : tr(source == 0 ? "enqueue" : "unqueue"), () -> {
            if (source == 2) {
                confirm = null;
                endUpload("");
            } else if (selected != null && !selected.id.isEmpty()) {
                command(source == 0 ? ADD : REMOVE, 0, selected.id);
                if (source == 1) list();
            }
        });
        button(LIBRARY, 174, 198, 100, () -> source == 1 ? mv("clear") : mv("queue"), () -> {
            if (source == 1) command(CLEAR, 0);
            source = 1;
            list();
        });
    }

    private void list() {
        sequence++;
        scroll = 0;
        selected = confirm = null;
        visible.clear();
        catalog.clear();
        if (source == 2) {
            local = null;
            client.scan();
        } else station.send(LIST, 0, source == 1 ? "queue" : String.valueOf(sequence));
    }

    private void filter() {
        visible.clear();
        String q = query.toLowerCase(Locale.ROOT);
        for (Entry e : catalog) if ((e.title + " " + e.author + " " + e.file).toLowerCase(Locale.ROOT)
            .contains(q)) visible.add(e);
        if (source != 1) visible.sort(
            sort == 2 ? Comparator.comparingLong(e -> e.length)
                : Comparator.comparing(e -> sort == 1 ? e.author : e.title, String.CASE_INSENSITIVE_ORDER));
        if (!visible.contains(selected)) selected = confirm = null;
        clamp();
    }

    private void publish() {
        if (!s().upload) {
            message = "denied";
            return;
        }
        if (!uploading.isEmpty()) return;
        if (confirm != selected) {
            confirm = selected;
            return;
        }
        Entry e = confirm;
        confirm = null;
        uploading = e.id;
        timeout = ticks + 1200;
        client.io.execute(() -> {
            try {
                BroadcastSong raw = BroadcastSong.read(e.source, true);
                if (!raw.id.equals(e.id)) throw new IllegalStateException("Score changed");
                BroadcastSong song = raw.forPublication(e.title);
                byte[] bytes = song.pack();
                client.tasks.add(() -> {
                    if (closed || !e.id.equals(uploading)) return;
                    uploading = song.id;
                    upload = bytes;
                    station.send(UPLOAD, bytes.length, song.id);
                });
            } catch (Exception ex) {
                client.tasks.add(() -> endUpload("failed"));
            }
        });
    }

    private void endUpload(String result) {
        uploading = "";
        upload = null;
        sending = false;
        offset = 0;
        message = result;
    }

    void receive(BroadcastPacket p) {
        if (!station.address.machine.equals(p.machine)) return;
        if (p.action == STATUS) {
            endUpload(p.key);
            if (message.equals("published") || message.equals("refreshed") || message.equals("duplicate")) {
                source = 0;
                query = "";
                list();
            }
        } else if (p.action == UPLOAD && upload != null && p.key.equals(uploading) && p.value == upload.length)
            sending = true;
        else if (p.action == LIST && source != 2
            && p.value == catalog.size()
            && p.key.equals(source == 1 ? "queue" : String.valueOf(sequence))) {
                Entry[] batch = BroadcastClient.JSON
                    .fromJson(new String(p.data, StandardCharsets.UTF_8), Entry[].class);
                catalog.addAll(Arrays.asList(batch));
                if (batch.length == BroadcastNetwork.PAGE) station.send(LIST, catalog.size(), p.key);
                filter();
            } else if (p.action == TRACKS && p.key.equals(trackSong) && p.value == names.size()) {
                String[] batch = BroadcastClient.JSON
                    .fromJson(new String(p.data, StandardCharsets.UTF_8), String[].class);
                names.addAll(Arrays.asList(batch));
                if (batch.length == BroadcastNetwork.PAGE && names.size() < s().mix.length)
                    station.send(TRACKS, names.size(), trackSong);
            }
    }

    private void tracks() {
        names.clear();
        trackSong = s().song;
        if (!trackSong.isEmpty()) station.send(TRACKS, 0, trackSong);
    }

    private void mixer() {
        for (int i = 0; i < 5; i++) {
            int row = i, y = 48 + i * 23;
            pages[MIXER].child(control(15, y, 93, 17, () -> {
                int n = row + scroll;
                if (n < s().mix.length) {
                    text(n < names.size() ? names.get(n) : "#" + n, 0, 4, 61, WHITE);
                    text((s().mix[n] & 255) + "%", 62, 4, 31, BLUE);
                }
            }, () -> {}));
            pages[MIXER].child(
                new Fader(
                    110,
                    y + 2,
                    108,
                    150,
                    () -> row + scroll >= s().mix.length ? -1 : s().mix[row + scroll] & 255,
                    v -> {
                        int n = row + scroll;
                        if (n < s().mix.length) command(MIX, (n << 16) | (s().mix[n] & 768) | v);
                    }));
            for (int j = 0; j < 2; j++) {
                int bit = 256 << j;
                pages[MIXER].child(control(223 + j * 23, y, 21, 17, () -> {
                    int n = row + scroll;
                    if (n >= s().mix.length) return;
                    boolean down = (s().mix[n] & bit) != 0;
                    key(0, 0, 21, 17, down);
                    center(bit == 256 ? "M" : "S", 0, 5, 21, down ? GOLD : WHITE);
                }, () -> {
                    int n = row + scroll;
                    if (n < s().mix.length) command(MIX, (n << 16) | (s().mix[n] ^ bit));
                }));
            }
        }
        button(MIXER, 12, 169, 53, () -> "<", () -> {
            scroll -= 5;
            clamp();
        });
        button(MIXER, 69, 169, 145, () -> tr("reset"), () -> command(RESET, 0));
        button(MIXER, 218, 169, 53, () -> ">", () -> {
            scroll += 5;
            clamp();
        });
    }

    private void settings() {
        pages[SETTINGS].child(new Fader(154, 47, 111, 127, () -> s().radius - 1, n -> command(RADIUS, n + 1)));
        button(SETTINGS, 16, 66, 123, () -> mv("signal" + s().signal), () -> command(SIGNAL, (s().signal + 1) % 7));
        button(
            SETTINGS,
            144,
            66,
            123,
            () -> mv("out" + s().comparator),
            () -> command(COMPARATOR, (s().comparator + 1) % 4));
        button(SETTINGS, 16, 91, 123, () -> mv(s().unlocked ? "public" : "private"), () -> {
            if (s().owner) command(ACCESS, 0);
            else message = "denied";
        });
        button(SETTINGS, 144, 91, 123, () -> check(s().label, "label"), () -> command(LABEL, 0));
        button(SETTINGS, 16, 116, 123, () -> check(s().resume, "resume"), () -> command(RESUME, 0));
        button(SETTINGS, 144, 116, 123, () -> check(s().autoPause, "empty"), () -> command(EMPTY, 0));
        button(SETTINGS, 15, 169, 254, () -> mv(s().upload ? "canUpload" : "noUpload"), () -> {
            source = 2;
            show(LIBRARY);
        });
    }

    private static String check(boolean value, String id) {
        return (value ? "[x] " : "[ ] ") + mv(id);
    }

    @Override
    public void onUpdate() {
        if (!station.exists() || station.distance() > 8) {
            ClientGUI.close();
            return;
        }
        if (++ticks % 20 == 0) station.send(STATE, 0, "");
        if (page == MIXER && !trackSong.equals(s().song)) {
            drag = null;
            scroll = 0;
            tracks();
        }
        if (source == 2 && local != client.local.rows) {
            local = client.local.rows;
            catalog.clear();
            catalog.addAll(local);
            filter();
        }
        if (!uploading.isEmpty() && ticks > timeout) endUpload("failed");
        if (sending && ticks % 2 == 0 && offset < upload.length) {
            int end = Math.min(offset + BroadcastPacket.CHUNK, upload.length);
            BroadcastPacket p = station.address.copy(PART, offset, uploading);
            p.data = Arrays.copyOfRange(upload, offset, end);
            BroadcastNetwork.send(p);
            offset = end;
        }
        super.onUpdate();
    }

    private void clamp() {
        scroll = Math.max(0, Math.min(scroll, page == MIXER ? s().mix.length - 5 : visible.size() - 4));
    }

    @Override
    public boolean onMouseScroll(UpOrDown dir, int amount) {
        if (super.onMouseScroll(dir, amount)) return true;
        if (drag == null) {
            scroll += dir.isUp() ? -1 : 1;
            clamp();
        }
        return true;
    }

    @Override
    public void onClose() {
        closed = true;
        super.onClose();
    }
}
