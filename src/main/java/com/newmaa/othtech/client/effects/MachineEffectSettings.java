package com.newmaa.othtech.client.effects;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.StatCollector;
import net.minecraftforge.client.ClientCommandHandler;

import com.newmaa.othtech.OTHTechnology;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Local preferences only. The synchronized controller switch still takes precedence. */
@SideOnly(Side.CLIENT)
public final class MachineEffectSettings extends CommandBase {

    enum Quality {
        OFF,
        LOW,
        AUTO,
        HIGH,
        ULTRA
    }

    private static Quality quality = Quality.AUTO;
    private static MachineEffectProfiler sample;
    private final Path file = Loader.instance()
        .getConfigDir()
        .toPath()
        .resolve("123technology-fx.txt");

    private MachineEffectSettings() {}

    static void init() {
        MachineEffectSettings command = new MachineEffectSettings();
        command.load();
        ClientCommandHandler.instance.registerCommand(command);
        FMLCommonHandler.instance()
            .bus()
            .register(command);
    }

    private void load() {
        if (!Files.isRegularFile(file)) return;
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String value = reader.readLine();
            if (value != null) quality = parseQuality(value.trim());
        } catch (IOException | IllegalArgumentException | SecurityException ex) {
            OTHTechnology.LOG.warn("Cannot read OTHFX quality, using auto", ex);
        }
    }

    private static Quality parseQuality(String name) {
        return Quality.valueOf(name.toUpperCase(Locale.ROOT));
    }

    static Quality quality() {
        return quality;
    }

    static long beginFrame() {
        return sample == null ? 0 : System.nanoTime();
    }

    static void endFrame(long start, int tracked, int visible, int drawn, int detailed, int lenses, int volumes) {
        if (sample != null && start != 0) {
            sample.submit(System.nanoTime() - start, tracked, visible, drawn, detailed, lenses, volumes);
        }
    }

    @SubscribeEvent
    public void renderTick(TickEvent.RenderTickEvent event) {
        if (sample == null || event.phase != TickEvent.Phase.START) return;
        if (!sample.next(Minecraft.getMinecraft(), System.nanoTime())) sample = null;
    }

    @Override
    public String getCommandName() {
        return "othfx";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "oth.fx.usage";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length != 1) return null;
        return getListOfStringsMatchingLastWord(args, "off", "low", "auto", "high", "ultra", "sample", "stop");
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length == 0) {
            status(sender);
            message(sender, "usage");
            return;
        }
        if (args.length <= 2 && "sample".equalsIgnoreCase(args[0])) {
            int frames = args.length == 1 ? 600 : parseIntBounded(sender, args[1], 30, 3600);
            if (sample == null) {
                sample = new MachineEffectProfiler(Minecraft.getMinecraft(), frames);
                message(sender, "started", frames);
            } else status(sender);
            return;
        }
        if (args.length != 1) throw new WrongUsageException(getCommandUsage(sender));
        if ("stop".equalsIgnoreCase(args[0])) {
            if (sample == null) message(sender, "idle");
            else sample.report(sender);
            sample = null;
            return;
        }
        try {
            quality = parseQuality(args[0]);
        } catch (IllegalArgumentException badQuality) {
            throw new WrongUsageException(getCommandUsage(sender));
        }
        try {
            Files.write(file, Collections.singletonList(quality.name()), StandardCharsets.UTF_8);
        } catch (IOException | SecurityException ex) {
            OTHTechnology.LOG.warn("Cannot save OTHFX quality", ex);
            message(sender, "unsaved");
        }
        status(sender);
    }

    private static void status(ICommandSender sender) {
        message(sender, "status", quality, ShaderPackStatus.current(), sample == null ? "-" : sample.progress());
    }

    static void message(ICommandSender sender, String key, Object... args) {
        String line = "[OTHFX] " + StatCollector.translateToLocalFormatted("oth.fx." + key, args);
        if (sender != null) sender.addChatMessage(new ChatComponentText(line));
        OTHTechnology.LOG.info(line);
    }
}
