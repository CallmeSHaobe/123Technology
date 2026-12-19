package com.newmaa.othtech.common.machine.gui.blacksun;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.LongConsumer;

import com.cleanroommc.modularui.api.UpOrDown;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.Interactable;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.value.sync.StringSyncValue;
import com.cleanroommc.modularui.widget.Widget;
import com.newmaa.othtech.common.machine.machineclass.blacksun.BlackSunConsole;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Local navigation never mutates a machine. Only a single explicit setting crosses the wire. */
final class BlackSunBoard extends Widget<BlackSunBoard> implements Interactable {

    static final int WIDTH = 198, HEIGHT = 235;

    interface Slide {

        void move(int x, int y);
    }

    static final class Region {

        final int x, y, w, h;
        final String tip;
        final Runnable left;
        Runnable right;
        IntConsumer scroll;
        Slide slide;

        Region(int x, int y, int w, int h, String tip, Runnable left) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.tip = tip;
            this.left = left;
        }

        Region adjust(IntConsumer fn) {
            scroll = fn;
            return this;
        }

        Region reset(Runnable fn) {
            right = fn;
            return this;
        }

        Region drag(Slide fn) {
            slide = fn;
            return this;
        }

        boolean contains(int px, int py) {
            return px >= x && py >= y && px < x + w && py < y + h;
        }
    }

    final int kind;
    private final StringSyncValue state, command;
    private final List<Region> controls = new ArrayList<>();
    private BlackSunConsole.State live = new BlackSunConsole.State();
    private String previous = "", hint = "", lastDrag;
    private Slide dragging;
    boolean diagnostics, invalidInput;
    int picker = -1, page;
    String focus = "", heading = "", draft = "0";
    long min, max = 1;
    private LongConsumer submit;

    BlackSunBoard(int kind, StringSyncValue state, StringSyncValue command) {
        this.kind = kind;
        this.state = state;
        this.command = command;
        tooltipDynamic(t -> { if (!hint.isEmpty()) for (String row : hint.split("\n")) t.addLine(IKey.str(row)); });
    }

    void send(int key, Object value) {
        String request = key + ":" + value;
        if (dragging != null && request.equals(lastDrag)) return;
        lastDrag = request;
        command.setStringValue(request, false, true);
    }

    void open(int next) {
        cancel();
        picker = picker == next ? -1 : next;
        page = 0;
    }

    void edit(String title, long value, long low, long high, LongConsumer save) {
        cancel();
        picker = -1;
        heading = title;
        min = low;
        max = high;
        invalidInput = false;
        draft = Long.toString(value);
        submit = save;
    }

    boolean editing() {
        return submit != null;
    }

    boolean effectsEnabled() {
        return live.effects;
    }

    void toggleDiagnostics() {
        boolean show = !diagnostics;
        cancel();
        picker = -1;
        diagnostics = show;
    }

    void cancel() {
        getContext().removeFocus();
        submit = null;
        diagnostics = false;
    }

    void confirm() {
        getContext().removeFocus();
        if (submit == null) return;
        try {
            long n = Long.parseLong(draft);
            if (n >= min && n <= max) {
                submit.accept(n);
                submit = null;
            }
        } catch (NumberFormatException ignored) {
            // Leave incomplete values in the editor.
        }
        invalidInput = editing();
    }

    void lockSettings() {
        controls.clear();
        dragging = null;
    }

    Region region(int x, int y, int w, int h, String tip, Runnable action) {
        Region r = new Region(x, y, w, h, tip, action);
        controls.add(r);
        return r;
    }

    private Region hovered() {
        int x = getContext().getMouseX(), y = getContext().getMouseY();
        for (int i = controls.size() - 1; i >= 0; i--) {
            Region r = controls.get(i);
            if (r.contains(x, y)) return r;
        }
        return null;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void draw(ModularGuiContext context, WidgetThemeEntry<?> theme) {
        String raw = state.getStringValue();
        if (raw != null && !raw.equals(previous)) {
            live = BlackSunConsole.decode(raw);
            previous = raw;
        }
        controls.clear();
        BlackSunDisplay.page(this, live)
            .render();
        Region current = hovered();
        String text = current == null ? "" : current.tip;
        if (!text.equals(hint)) {
            hint = text;
            markTooltipDirty();
        }
        if (current != null && (current.left != null || current.slide != null)) BlackSunDisplay.highlight(current);
    }

    @Override
    public Result onMousePressed(int button) {
        dragging = null;
        lastDrag = null;
        Region r = hovered();
        if (r == null) return Result.IGNORE;
        if (button == 1 && r.right != null) r.right.run();
        if (button == 0) {
            if (r.slide != null) {
                dragging = r.slide;
                dragging.move(getContext().getMouseX(), getContext().getMouseY());
            } else if (r.left != null) r.left.run();
        }
        return Result.SUCCESS;
    }

    @Override
    public void onMouseDrag(int button, long time) {
        if (button == 0 && dragging != null) dragging.move(getContext().getMouseX(), getContext().getMouseY());
    }

    @Override
    public boolean onMouseRelease(int button) {
        boolean handled = dragging != null && button == 0;
        dragging = null;
        return handled;
    }

    @Override
    public boolean onMouseScroll(UpOrDown dir, int amount) {
        Region r = hovered();
        if (r == null || r.scroll == null) return false;
        r.scroll.accept(dir.modifier);
        return true;
    }
}
