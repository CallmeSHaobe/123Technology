package com.newmaa.othtech.common.machine.gui;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static com.newmaa.othtech.utils.OTHChatFormatting.BOLD;
import static com.newmaa.othtech.utils.OTHChatFormatting.ITALIC;
import static com.newmaa.othtech.utils.OTHLocalization.format;
import static com.newmaa.othtech.utils.OTHLocalization.text;
import static gregtech.api.modularui2.GTGuiTextures.BUTTON_STANDARD;
import static gregtech.api.modularui2.GTGuiTextures.BUTTON_STANDARD_PRESSED;
import static gregtech.api.modularui2.GTGuiTextures.PICTURE_INFO;

import java.util.List;
import java.util.Locale;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.util.StatCollector;
import net.minecraft.util.StringUtils;

import com.cleanroommc.modularui.api.IPanelHandler;
import com.cleanroommc.modularui.api.UpOrDown;
import com.cleanroommc.modularui.api.drawable.IDrawable;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.drawable.DynamicDrawable;
import com.cleanroommc.modularui.drawable.ItemDrawable;
import com.cleanroommc.modularui.drawable.Rectangle;
import com.cleanroommc.modularui.drawable.UITexture;
import com.cleanroommc.modularui.drawable.text.TextRenderer;
import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.ModularScreen;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.value.sync.BooleanSyncValue;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.LongSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.value.sync.StringSyncValue;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widget.scroll.VerticalScrollData;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.ListWidget;
import com.cleanroommc.modularui.widgets.TextWidget;
import com.newmaa.othtech.common.machine.OTEEnvironmentalBureau;
import com.newmaa.othtech.common.machine.bureau.BureauDistrict;
import com.newmaa.othtech.common.machine.bureau.BureauNoticeText;

import cpw.mods.fml.common.FMLCommonHandler;
import gregtech.common.modularui2.factory.GTBaseGuiBuilder;

public final class OTEEnvironmentalBureauGui extends OTHMultiMachineGui<OTEEnvironmentalBureau> {

    private static final String PAPER = "ote.eb.paper.";
    private static final String GUI = "ote.eb.gui.";
    private static final String REVIEW = "ebRequestReview";
    private static final int WHITE = 0xFFF0F6FF, GRAY = 0xFFB7CDDF, AMBER = 0xFFFFC576;
    private static final int MINT = 0xFF9FECB9, RED = 0xFFFF8E86, FIELD = 0xFF0F1B2C, EDGE = 0xFF6185A7;
    private static final int VERMILION = 0xFFA51C1C;
    private static final int NAVY = 0xFF163A5E;
    private static final int INK = 0xFF28221B;
    private static final int BRASS = 0xFFE3C588;
    private static final int LIGHT = 0xFFF9F6ED;
    private final LongSyncValue usage;
    private final BooleanSyncValue formed;
    private final StringSyncValue notice;
    private final StringSyncValue feedback;
    private final BooleanSyncValue overdue;
    private final IntSyncValue time;
    private final StringSyncValue status;
    private final StringSyncValue output;
    private final LongSyncValue total;
    private final IntSyncValue smog;
    private final IntSyncValue districtTier;

    public OTEEnvironmentalBureauGui(OTEEnvironmentalBureau multiblock) {
        super(multiblock);
        usage = new LongSyncValue(() -> multiblock.lEUt);
        formed = new BooleanSyncValue(() -> multiblock.mMachine);
        notice = new StringSyncValue(multiblock::noticeData);
        feedback = new StringSyncValue(multiblock::reviewKey);
        overdue = new BooleanSyncValue(multiblock::overdue);
        time = new IntSyncValue(multiblock::secondsLeft);
        status = new StringSyncValue(multiblock::statusKey);
        output = new StringSyncValue(multiblock::outputKey);
        total = new LongSyncValue(multiblock::districtPollution);
        smog = new IntSyncValue(multiblock::lastSmog);
        districtTier = new IntSyncValue(multiblock::districtTier);
    }

    @Override
    protected void registerSyncValues(PanelSyncManager sync) {
        super.registerSyncValues(sync);
        sync.syncValue("ebDraw", usage);
        sync.syncValue("ebFormed", formed);
        sync.syncValue("ebStatus", status);
        sync.syncValue("ebOutputs", output);
        sync.syncValue("ebTime", time);
        sync.syncValue("ebTotal", total);
        sync.syncValue("ebSmog", smog);
        sync.syncValue("ebDistrictTier", districtTier);
        sync.syncValue("ebNotice", notice);
        sync.syncValue("ebFeedback", feedback);
        sync.syncValue("ebOverdue", overdue);
        sync.registerServerSyncedAction(REVIEW, buf -> {
            if (sync.isClient() || buf.readableBytes() != Long.BYTES) return;
            EntityPlayer player = sync.getPlayer();
            if (player != null && player.openContainer == sync.getContainer()
                && baseMetaTileEntity != null
                && baseMetaTileEntity.getMetaTileEntity() == multiblock
                && baseMetaTileEntity.isUseableByPlayer(player)) multiblock.requestReview(buf.readLong());
        });
    }

    // ===================== Office console =====================

    @Override
    public ModularPanel build(PosGuiData data, PanelSyncManager sync, UISettings settings) {
        setMachineModeIcons();
        registerSyncValues(sync);
        ModularPanel panel = new GTBaseGuiBuilder(multiblock, data, sync, settings).setWidth(198)
            .setHeight(235)
            .doesAddTitle(false)
            .doesAddGregTechLogo(false)
            .doesBindPlayerInventory(false)
            .build()
            .background(UITexture.fullImage("123technology", "gui/bureau/air_monitor"))
            .disableHoverThemeBackground(true);
        initPanelMap(panel, sync);
        IPanelHandler file = IPanelHandler.simple(panel, (parent, player) -> new NoticePanel(sync), true);
        panel.child(
            new ParentWidget<>().pos(4, 152)
                .size(190, 76)
                .child(createInventoryRow(panel, sync)));
        // The switch, structure refresh, inventory and optional GT features keep their own native handlers.
        panel.child(
            new ParentWidget<>().pos(4, 125)
                .size(190, 22)
                .child(createPanelGap(panel, sync)));
        if (multiblock.canBeMuffled()) panel.child(
            createMuffleButton().top(103)
                .right(38)
                .size(18));
        ParentWidget<?> office = readout();
        ParentWidget<?> diagnostics = createTerminalParentWidget(panel, sync).pos(4, 4);
        diagnostics.setEnabled(false);
        panel.child(office);
        panel.child(diagnostics);
        panel.child(
            new ButtonWidget<>().pos(172, 103)
                .size(18)
                .background(
                    new DynamicDrawable(() -> diagnostics.isEnabled() ? BUTTON_STANDARD_PRESSED : BUTTON_STANDARD))
                .overlay(PICTURE_INFO)
                .tooltip(t -> t.addLine(IKey.lang(GUI + "diagnostics")))
                .onMousePressed(mouse -> {
                    if (mouse != 0) return false;
                    boolean show = !diagnostics.isEnabled();
                    diagnostics.setEnabled(show);
                    office.setEnabled(!show);
                    return true;
                }));
        panel.child(
            new ButtonWidget<>().pos(8, 103)
                .size(18)
                .background(BUTTON_STANDARD)
                .overlay(new ItemDrawable(Items.paper))
                .tooltip(t -> t.addLine(IKey.lang(PAPER + "open")))
                .onMousePressed(mouse -> {
                    if (mouse != 0) return false;
                    file.openPanel();
                    return true;
                }));
        panel.child(
            new ButtonWidget<>().pos(30, 103)
                .size(106, 18)
                .background(solid(FIELD), new DynamicDrawable(() -> solid(activeCase() ? AMBER : EDGE).hollow()))
                .hoverBackground(solid(FIELD), solid(AMBER).hollow())
                .overlay(
                    type(() -> text(PAPER + "open") + (activeCase() ? "  " + clock() : ""), WHITE, Alignment.Center, 1))
                .tooltip(t -> t.addLine(IKey.lang(GUI + "notice")))
                .onMousePressed(mouse -> {
                    if (mouse != 0) return false;
                    file.openPanel();
                    return true;
                }));
        panel.child(
            type(() -> text(GUI + "circuit"), AMBER, Alignment.Center, 1).asWidget()
                .pos(100, 127)
                .size(62, 18)
                .background(solid(FIELD), solid(EDGE).hollow())
                .tooltip(t -> t.addLine(IKey.lang(GUI + "notice"))));
        return panel;
    }

    /** Show the complete reading, including units and handling instructions, on hover. */
    private ParentWidget<?> readout() {
        ParentWidget<?> face = new ParentWidget<>().pos(4, 4)
            .size(190, 94);
        face.child(
            reading(
                12,
                () -> BureauNoticeText.office(tier()),
                this::shortStatus,
                WHITE,
                () -> formed.getBoolValue() && usage.getLongValue() < 0 ? MINT : RED,
                () -> text("ote.tn.eb") + "   " + officeStatus()));
        face.child(
            reading(
                24,
                () -> format(GUI + "district", BureauDistrict.span(tier())),
                () -> formatNumber(total.getLongValue()),
                GRAY,
                () -> total.getLongValue() >= BureauDistrict.LIMIT ? AMBER : WHITE,
                () -> format(GUI + "area", BureauDistrict.radius(tier()), BureauDistrict.span(tier()))));
        face.child(
            reading(
                35,
                () -> text(GUI + "threshold"),
                () -> formatNumber(BureauDistrict.LIMIT),
                GRAY,
                () -> WHITE,
                () -> format(GUI + "limit", formatNumber(BureauDistrict.LIMIT))));
        Supplier<String> smogTip = () -> format(
            GUI + "smog",
            formatNumber(BureauDistrict.capacity(tier())),
            formatNumber(smog.getIntValue()));
        face.child(
            reading(
                46,
                () -> text(GUI + "liquefy"),
                () -> formatNumber(BureauDistrict.capacity(tier())),
                GRAY,
                () -> WHITE,
                smogTip));
        face.child(
            reading(
                57,
                () -> text(GUI + "budget"),
                () -> formatNumber(BureauDistrict.budget(tier())),
                GRAY,
                () -> MINT,
                () -> text(GUI + "shared")));
        face.child(
            reading(
                68,
                () -> text(GUI + "yield"),
                () -> formatNumber(smog.getIntValue()) + " L",
                GRAY,
                () -> smog.getIntValue() > 0 ? MINT : GRAY,
                smogTip));
        face.child(
            reading(
                79,
                () -> text(GUI + "rewards"),
                this::rewardStatus,
                GRAY,
                () -> ready() ? MINT : AMBER,
                this::outputStatus));
        face.child(
            solid(0xFF436987).asWidget()
                .pos(1, 80)
                .size(188, 1));
        face.child(
            reading(
                91,
                () -> text(GUI + "draw"),
                () -> formatNumber(Math.abs(usage.getLongValue())) + " EU/t",
                GRAY,
                () -> usage.getLongValue() == 0 ? GRAY : AMBER,
                this::officeStatus));
        return face;
    }

    private int tier() {
        // Before the initial sync the client has no district reading yet.
        int tier = districtTier.getIntValue();
        return BureauDistrict.validTier(tier) ? tier : BureauDistrict.MIN_TIER;
    }

    private String shortStatus() {
        String key = status.getValue();
        if (!formed.getBoolValue()) return text(GUI + "state.structure");
        return key == null || !key.startsWith(GUI) ? "" : text(GUI + "state." + key.substring(GUI.length()));
    }

    private boolean ready() {
        return "ote.eb.output.0".equals(output.getValue());
    }

    private String rewardStatus() {
        return text(GUI + (ready() ? "ready" : "blocked"));
    }

    private static IWidget reading(int y, Supplier<String> name, Supplier<String> value, int color, IntSupplier tint,
        Supplier<String> details) {
        IDrawable row = (context, x, top, w, h, theme) -> {
            String label = name.get(), number = value.get();
            int left = Math.min(
                TextRenderer.getFontRenderer()
                    .getStringWidth(label),
                Math.max(
                    72,
                    171 - TextRenderer.getFontRenderer()
                        .getStringWidth(number)));
            IKey.str(fit(label, left))
                .alignment(Alignment.CenterLeft)
                .color(color)
                .shadow(false)
                .draw(context, x + 4, top, left, h, theme);
            IKey.str(fit(number, 171 - left))
                .alignment(Alignment.CenterRight)
                .color(tint.getAsInt())
                .shadow(false)
                .draw(context, x + 182 - (171 - left), top, 171 - left, h, theme);
        };
        return row.asWidget()
            .pos(2, y - 10)
            .size(186, 11)
            .tooltipAutoUpdate(true)
            .tooltipBuilder(t -> {
                t.addLine(IKey.str(name.get() + "   " + value.get()));
                String hint = details.get();
                if (!hint.isEmpty()) t.addLine(IKey.str(hint));
            });
    }

    private static String fit(String value, int space) {
        if (TextRenderer.getFontRenderer()
            .getStringWidth(value) <= space) return value;
        int available = space - TextRenderer.getFontRenderer()
            .getStringWidth("…");
        return available <= 0 ? ""
            : TextRenderer.getFontRenderer()
                .trimStringToWidth(value, available) + "…";
    }

    private String pollution() {
        return format(GUI + "total", formatNumber(total.getLongValue()));
    }

    private String officeStatus() {
        String key = status.getValue();
        return key == null || key.isEmpty() ? "" : format(key, time.getIntValue());
    }

    private String outputStatus() {
        String key = output.getValue();
        return key == null || key.isEmpty() ? "" : text(key);
    }

    private boolean activeCase() {
        String data = notice.getValue();
        return data != null && !data.isEmpty() && !data.startsWith("done;");
    }

    private String clock() {
        int seconds = Math.max(0, time.getIntValue());
        return String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60);
    }

    private static Rectangle solid(int color) {
        return new Rectangle().color(color)
            .canApplyTheme(false);
    }

    private static boolean useLetter() {
        return !FMLCommonHandler.instance()
            .getCurrentLanguage()
            .startsWith("zh");
    }

    private static IDrawable type(Supplier<String> value, int color, Alignment align, int lines) {
        return (context, x, y, w, h, theme) -> {
            String title = value.get();
            if (title == null || title.isEmpty() || w <= 4) return;
            int width = w - 4;
            float scale = 1;
            if (lines == 1) {
                scale = Math.min(
                    1F,
                    (float) width / Math.max(
                        1,
                        TextRenderer.getFontRenderer()
                            .getStringWidth(title)));
            } else {
                while (scale > .65F && TextRenderer.getFontRenderer()
                    .listFormattedStringToWidth(title, (int) (width / scale))
                    .size() > lines) scale -= .05F;
            }
            IKey.str(title)
                .alignment(align)
                .scale(scale)
                .color(color)
                .shadow(false)
                .draw(context, x + 2, y, width, h, theme);
        };
    }

    private static IWidget label(int x, int y, int w, int h, int color, Supplier<String> value) {
        return type(value, color, Alignment.CenterLeft, Math.max(1, h / 9)).asWidget()
            .pos(x, y)
            .size(w, h);
    }

    // Draw the caption with the fill in both paint states. There is no independently hoverable label or overlay.
    private static ButtonWidget<?> action(Supplier<String> title, IntSupplier fill, Runnable press) {
        IDrawable caption = type(title, LIGHT, Alignment.Center, 1);
        IDrawable face = (context, x, y, w, h, theme) -> {
            solid(fill.getAsInt()).draw(context, x, y, w, h, theme);
            caption.draw(context, x, y, w, h, theme);
        };
        return new ButtonWidget<>().disableThemeBackground(true)
            .disableHoverThemeBackground(true)
            .background(face)
            .hoverBackground(face, solid(BRASS).hollow())
            .onMousePressed(mouse -> {
                if (mouse == 0) press.run();
                return true;
            });
    }

    private static TextWidget<?> caption(IKey key, int color) {
        return key.asWidget()
            .alignment(Alignment.Center)
            .shadow(false)
            .color(color);
    }

    /** Keep the text and the attachment on independent scroll tracks. Scroll by whole lines. */
    private static final class NoticePage extends ListWidget<IWidget, NoticePage> {

        private static final int LINE = 12;
        private static final int WIDTH = 270;
        private static final int STAMP = 68;
        private static final UITexture SEAL = UITexture.fullImage("123technology", "gui/eb_official_seal");

        NoticePage() {
            VerticalScrollData scroll = new VerticalScrollData(false, 4);
            scroll.setScrollSpeed(3 * LINE);
            scrollDirection(scroll).pos(10, 42)
                .size(280, 11 * LINE)
                .crossAxisAlignment(Alignment.CrossAxis.START)
                .showScrollShadows(false);
        }

        @Override
        public int getScrollY() {
            // Keep glyphs whole even when dragging the scrollbar between two rows.
            return Math.round((float) super.getScrollY() / LINE) * LINE;
        }

        void clearPage() {
            removeAll();
            if (isValid()) getScrollData().scrollTo(getScrollArea(), 0);
        }

        void title(String value) {
            // Compensate for the scrollbar gutter so the title aligns with the masthead.
            addLines(BOLD + value, Alignment.Center, INK, 10, 0);
        }

        private void gap() {
            child(new ParentWidget<>().size(WIDTH, LINE));
        }

        private void left(String value) {
            addLines(value, Alignment.CenterLeft, INK, 0, 0);
        }

        /** An external letter uses block paragraphs, a reply reference and a closing before the enclosure. */
        void letter(String data, String date, boolean enclosed, List<String> paragraphs) {
            addLines(date, Alignment.Center, INK, 10, 0);
            left(format(PAPER + "reference", BureauNoticeText.number(data, true)));
            gap();
            left(BOLD + text(PAPER + "delivery"));
            left(text(PAPER + "recipient"));
            left(text(PAPER + "district"));
            gap();
            left(BOLD + BureauNoticeText.title(data));
            gap();
            for (String paragraph : paragraphs) {
                boolean heading = BureauNoticeText.heading(paragraph);
                left((heading ? BOLD : "") + paragraph.trim());
                if (!heading) gap();
            }
            String signer = text(PAPER + "signer");
            left(text("ote.eb.doc.end"));
            gap();
            addLines(ITALIC + format(PAPER + "signature", signer), Alignment.CenterLeft, NAVY, 0, 0);
            left(signer);
            left(format(PAPER + "director", text(PAPER + "division")));
            if (enclosed) {
                gap();
                left(text(PAPER + "enclosure"));
            }
        }

        void document(String data, boolean letter, boolean enclosed, int tier) {
            String date = BureauNoticeText.signingDate(data, letter);
            List<String> paragraphs = BureauNoticeText.paragraphs(data, tier);
            if (date.isEmpty()) {
                for (String p : paragraphs) paragraph("    " + p);
            } else if (letter) {
                letter(data, date, enclosed, paragraphs);
            } else {
                title(BureauNoticeText.title(data));
                for (String p : paragraphs) paragraph(p);
                paragraph("    " + BureauNoticeText.composed(text("ote.eb.doc.end")));
                if (enclosed) paragraph("    " + BureauNoticeText.composed(text(PAPER + "enclosure")));
                sign(date);
            }
        }

        private void paragraph(String value) {
            boolean heading = BureauNoticeText.heading(value);
            if (value.startsWith("    ")) {
                // Give every line a legal break. Vanilla wrapping can leave a comma or full stop on its own.
                String rest = value.substring(4);
                int indent = 18;
                boolean chinese = !rest.isEmpty()
                    && Character.UnicodeScript.of(rest.codePointAt(0)) == Character.UnicodeScript.HAN;
                while (!rest.isEmpty()) {
                    int cut = Math.max(
                        1,
                        TextRenderer.getFontRenderer()
                            .trimStringToWidth(rest, WIDTH - indent - 2)
                            .length());
                    if (cut < rest.length()) {
                        if (chinese) cut = chineseBreak(rest, cut);
                        else if (rest.lastIndexOf(' ', cut) > 0) cut = rest.lastIndexOf(' ', cut);
                    }
                    addLines(
                        rest.substring(0, cut)
                            .trim(),
                        Alignment.CenterLeft,
                        INK,
                        indent,
                        0);
                    rest = rest.substring(cut)
                        .trim();
                    indent = 0;
                }
                return;
            }
            addLines(heading ? BOLD + value : value, Alignment.CenterLeft, INK, heading ? 18 : 0, 0);
        }

        /** One clipped block so that the imprint, issuer and signing date always scroll together. */
        private void sign(String date) {
            String issuer = text(PAPER + "issuer");
            int width = Math.max(
                STAMP,
                Math.max(
                    TextRenderer.getFontRenderer()
                        .getStringWidth(issuer),
                    TextRenderer.getFontRenderer()
                        .getStringWidth(date))
                    + 4);
            int left = WIDTH - 12 - width;
            ParentWidget<?> block = new ParentWidget<>().size(WIDTH, 6 * LINE);
            // Leave the black strokes intact where the translucent ink crosses the printed text.
            block.child(
                SEAL.asWidget()
                    .pos(left + (width - STAMP) / 2, 2)
                    .size(STAMP));
            block.child(
                caption(IKey.str(issuer), INK).pos(left, 33)
                    .size(width, LINE));
            block.child(
                caption(IKey.str(date), INK).pos(left, 45)
                    .size(width, LINE));
            child(block);
        }

        private static int chineseBreak(String value, int cut) {
            while (cut > 1) {
                char next = value.charAt(cut);
                char previous = value.charAt(cut - 1);
                if ("，。；：、）】！？号".indexOf(next) >= 0 || "（【".indexOf(previous) >= 0
                    || Character.isDigit(next) && Character.isDigit(previous)
                    || next == '类' && previous >= 'A' && previous <= 'C') {
                    cut--;
                } else break;
            }
            return cut;
        }

        void tableRow(String value, int index, boolean letter) {
            boolean coordinates = index % 2 != 0;
            boolean even = index / 2 % 2 == 0;
            int background = letter ? (even ? 0xFFE4EDF5 : 0xFFF4F7FB) : (even ? 0xFFEDE5D6 : 0xFFF9F1E4);
            addLines(value, Alignment.CenterLeft, coordinates ? 0xFF4D4539 : INK, coordinates ? 14 : 5, background);
        }

        private void addLines(String value, Alignment alignment, int color, int inset, int background) {
            // Wrap once with the player's actual font. The vanilla glyph height leaves space between baselines.
            int available = WIDTH - inset - 2;
            for (String line : TextRenderer.getFontRenderer()
                .listFormattedStringToWidth(value, available)) {
                TextWidget<?> row = new TextWidget<>(line).color(color)
                    .shadow(false)
                    .alignment(alignment)
                    .size(WIDTH, LINE);
                row.paddingLeft(inset);
                if (background != 0) row.background(solid(background));
                child(row);
            }
        }
    }

    // ===================== Document viewer =====================

    /** The text and enclosure retain independent scroll positions while the deadline stays on screen. */
    private final class NoticePanel extends ModularPanel {

        private final NoticePage body = new NoticePage();
        private final NoticePage appendix = new NoticePage();
        private final ParentWidget<?> masthead = new ParentWidget<>().pos(10, 2)
            .size(280, 38);
        private final ParentWidget<?> footer = new ParentWidget<>().pos(10, 177)
            .size(280, 41);
        private final PanelSyncManager sync;
        private boolean letter;
        private boolean hasAppendix;
        private boolean readingAppendix;
        private boolean late;
        private String displayed;
        private int displayedTier;
        private long caseId;
        private long translationTime;

        NoticePanel(PanelSyncManager sync) {
            super("ebPaper");
            this.sync = sync;
            size(300, 224).center()
                .disableHoverBackground();
            child(masthead);
            child(body);
            child(appendix);
            child(footer);
            child(
                action(() -> "×", this::accent, this::closeIfOpen).pos(278, 6)
                    .size(15));
            refresh();
        }

        private int accent() {
            return letter ? NAVY : VERMILION;
        }

        private void header(String number) {
            masthead.removeAll();
            if (letter) {
                masthead.child(
                    UITexture.fullImage("123technology", "gui/eb_air_office")
                        .asWidget()
                        .pos(4, 1)
                        .size(32));
                masthead.child(
                    caption(IKey.dynamic(() -> BOLD + text(PAPER + "issuer")), NAVY).scale(1.25F)
                        .pos(38, 0)
                        .size(218, 13));
                masthead.child(
                    caption(IKey.lang(PAPER + "office"), NAVY).pos(38, 13)
                        .size(218, 10));
                masthead.child(
                    caption(IKey.lang(PAPER + "division"), INK).pos(38, 24)
                        .size(218, 10));
            } else {
                // An unfiled case has no dispatch number. The console action is not part of the stationery.
                masthead.child(
                    caption(IKey.lang(PAPER + "office"), VERMILION).scale(1.4F)
                        .pos(16, number.isEmpty() ? 7 : 1)
                        .size(248, 18));
                if (!number.isEmpty()) masthead.child(
                    caption(IKey.str(number), INK).pos(4, 20)
                        .size(272, 11));
            }
            masthead.child(
                solid(accent()).asWidget()
                    .pos(0, 33)
                    .size(280, 2));
            masthead.child(
                solid(accent()).asWidget()
                    .pos(0, 36)
                    .size(280, 1));
        }

        private boolean current() {
            return displayed != null && displayed.equals(notice.getValue());
        }

        private boolean canApply() {
            return caseId != 0 && !overdue.getBoolValue() && current();
        }

        private void showAppendix(boolean show) {
            readingAppendix = show && hasAppendix;
            body.setEnabled(!readingAppendix);
            appendix.setEnabled(readingAppendix);
        }

        private void controls() {
            // Rebuild actual children on state changes. Empty and settled cases have no dormant button hitboxes.
            footer.removeAll();
            footer.child(
                solid(letter ? 0xFF9EB0C1 : 0xFFCEBEA2).asWidget()
                    .pos(0, 0)
                    .size(280, 1));
            if (displayed.isEmpty()) {
                footer.child(
                    label(
                        6,
                        5,
                        268,
                        13,
                        INK,
                        () -> pollution() + "   /   " + format(GUI + "limit", formatNumber(BureauDistrict.LIMIT))));
                // These messages also appear on the dark terminal. Keep its chat colours off the paper.
                Supplier<String> reward = () -> BureauNoticeText
                    .composed(StringUtils.stripControlCodes(outputStatus()));
                IDrawable available = type(reward, INK, Alignment.CenterLeft, 2);
                IDrawable blocked = type(reward, accent(), Alignment.CenterLeft, 2);
                footer.child(
                    new DynamicDrawable(() -> ready() ? available : blocked).asWidget()
                        .pos(6, 18)
                        .size(268, 22));
                return;
            }
            footer.child(type(() -> {
                String key = feedback.getValue();
                return key == null || key.isEmpty() ? "" : BureauNoticeText.composed(text(key));
            }, accent(), Alignment.Center, 2).asWidget()
                .pos(0, 2)
                .size(280, caseId == 0 ? 37 : 18));
            if (caseId == 0) return;
            footer.child(label(0, 22, 92, 18, INK, () -> format(PAPER + (late ? "late" : "time"), clock())));
            if (hasAppendix) {
                footer.child(
                    action(
                        () -> text(PAPER + (readingAppendix ? "return" : "appendix")),
                        () -> letter ? 0xFF435C70 : 0xFF625844,
                        () -> { if (current()) showAppendix(!readingAppendix); }).pos(late ? 188 : 94, 22)
                            .size(92, 18));
            }
            if (!late) {
                footer.child(
                    action(
                        () -> text(PAPER + "apply"),
                        this::accent,
                        () -> { if (canApply()) sync.callSyncedAction(REVIEW, buf -> buf.writeLong(caseId)); })
                            .pos(188, 22)
                            .size(92, 18));
            }
        }

        @Override
        public boolean disablePanelsBelow() {
            return true;
        }

        // Offer input to the document widgets first, then consume clicks and scrolling on the sheet itself.
        @Override
        public boolean onMousePressed(int mouse) {
            super.onMousePressed(mouse);
            return true;
        }

        @Override
        public boolean onMouseRelease(int mouse) {
            super.onMouseRelease(mouse);
            return true;
        }

        @Override
        public boolean onMouseScroll(UpOrDown direction, int amount) {
            super.onMouseScroll(direction, amount);
            return true;
        }

        @Override
        public boolean onMouseDrag(int mouse, long duration) {
            super.onMouseDrag(mouse, duration);
            return true;
        }

        @Override
        public void onOpen(ModularScreen screen) {
            super.onOpen(screen);
            // A cached sheet can outlive its case. Refresh before its first frame after reopening.
            refresh();
        }

        @Override
        public void onUpdate() {
            super.onUpdate();
            refresh();
        }

        private void refresh() {
            String data = notice.getValue() == null ? "" : notice.getValue();
            long updated = StatCollector.getLastTranslationUpdateTimeInMilliseconds();
            boolean nextLetter = useLetter();
            boolean changed = !data.equals(displayed) || translationTime != updated
                || letter != nextLetter
                || displayedTier != tier();
            if (!changed && late == overdue.getBoolValue()) return;
            late = overdue.getBoolValue();
            if (changed) {
                boolean keepAppendix = data.equals(displayed) && readingAppendix;
                displayed = data;
                displayedTier = tier();
                translationTime = updated;
                letter = nextLetter;
                caseId = BureauNoticeText.id(data);
                background(solid(letter ? 0xFFFEFEFF : 0xFFFFF9EB), solid(letter ? 0xFF98AABA : 0xFFB7A78B).hollow());
                String number = BureauNoticeText.number(data, letter);
                header(number);
                body.clearPage();
                appendix.clearPage();
                List<String> entries = BureauNoticeText.appendix(data);
                hasAppendix = !entries.isEmpty();
                if (data.isEmpty()) body.title(text(PAPER + "guide"));
                body.document(data, letter, hasAppendix, displayedTier);
                if (hasAppendix) {
                    appendix.title(text(PAPER + "table"));
                    if (letter) appendix.left(format(PAPER + "reference", number));
                    for (int i = 0; i < entries.size(); i++) appendix.tableRow(entries.get(i), i, letter);
                }
                showAppendix(keepAppendix);
            }
            controls();
            if (isValid()) scheduleResize();
        }
    }
}
