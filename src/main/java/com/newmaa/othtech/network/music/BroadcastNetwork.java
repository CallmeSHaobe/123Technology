package com.newmaa.othtech.network.music;

import static com.newmaa.othtech.network.music.BroadcastPacket.Action.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.newmaa.othtech.Config;
import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.machine.single.OTERedstoneMusicPlayer;
import com.newmaa.othtech.common.music.broadcast.BroadcastCatalog;
import com.newmaa.othtech.common.music.broadcast.BroadcastCatalog.Entry;
import com.newmaa.othtech.common.music.broadcast.BroadcastSong;
import com.newmaa.othtech.common.music.broadcast.ScoreTransfer;
import com.newmaa.othtech.network.music.BroadcastPacket.Reply;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

public final class BroadcastNetwork {

    public static final int PAGE = 8;
    private static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel("oth_music_mv");
    private static final Gson JSON = new GsonBuilder().disableHtmlEscaping()
        .create();
    public static volatile Consumer<Reply> receive = r -> {};
    private static volatile BroadcastNetwork current;
    private final BroadcastCatalog library = new BroadcastCatalog(
        Loader.instance()
            .getConfigDir()
            .toPath(),
        s -> OTHTechnology.LOG.warn(s));
    private final ThreadPoolExecutor worker = new ThreadPoolExecutor(
        1,
        1,
        0,
        TimeUnit.MILLISECONDS,
        new ArrayBlockingQueue<>(8),
        job -> {
            Thread t = new Thread(job, "OTH public scores");
            t.setDaemon(true);
            return t;
        });
    private final Map<EntityPlayerMP, ArrayBlockingQueue<BroadcastPacket>> incoming = new ConcurrentHashMap<>();
    private final Map<EntityPlayerMP, Stream> uploads = new HashMap<>(), downloads = new HashMap<>();
    private final Map<EntityPlayerMP, Long> nextUpload = new HashMap<>();
    private final Set<EntityPlayerMP> busy = new HashSet<>();
    private final ConcurrentLinkedQueue<Runnable> callbacks = new ConcurrentLinkedQueue<>();
    private long ticks, nextScan;
    private static long pausedAt, pausedTime;

    public static void register() {
        CHANNEL.registerMessage(Server.class, BroadcastPacket.class, 0, Side.SERVER);
        CHANNEL.registerMessage(Client.class, Reply.class, 1, Side.CLIENT);
    }

    public static void start() {
        current = new BroadcastNetwork();
        FMLCommonHandler.instance()
            .bus()
            .register(current);
        current.worker.execute(current.library::scan);
    }

    public static void stop() {
        BroadcastNetwork s = current;
        current = null;
        if (s != null) {
            FMLCommonHandler.instance()
                .bus()
                .unregister(s);
            s.worker.shutdownNow();
        }
        pause(false);
    }

    // Only a paused integrated server stops the music clock. Slow world ticks do not.
    public static synchronized void pause(boolean paused) {
        if (paused && pausedAt == 0) pausedAt = System.nanoTime();
        if (!paused && pausedAt != 0) {
            pausedTime += System.nanoTime() - pausedAt;
            pausedAt = 0;
        }
    }

    public static synchronized long now() {
        return (pausedAt == 0 ? System.nanoTime() : pausedAt) - pausedTime;
    }

    public static BroadcastCatalog catalog() {
        BroadcastNetwork s = current;
        return s == null ? null : s.library;
    }

    public static boolean operator(EntityPlayerMP p) {
        MinecraftServer server = MinecraftServer.getServer();
        return p.canCommandSenderUseCommand(2, "othmusic") || server.isSinglePlayer() && p.getCommandSenderName()
            .equalsIgnoreCase(server.getServerOwner());
    }

    public static boolean canUpload(EntityPlayerMP p) {
        return Config.musicUploadLimit > 0 && (Config.allowFreeMusicUploads || operator(p));
    }

    public static void send(BroadcastPacket packet) {
        CHANNEL.sendToServer(packet);
    }

    private static void reply(EntityPlayerMP p, BroadcastPacket packet) {
        CHANNEL.sendTo(new Reply(packet), p);
    }

    public static void sendJson(EntityPlayerMP p, BroadcastPacket packet, Object value) {
        packet.data = JSON.toJson(value)
            .getBytes(StandardCharsets.UTF_8);
        reply(p, packet);
    }

    public static final class Server implements IMessageHandler<BroadcastPacket, IMessage> {

        public IMessage onMessage(BroadcastPacket m, MessageContext context) {
            BroadcastNetwork s = current;
            if (s != null && m.action != null && (m.action == PART || m.data.length == 0))
                s.incoming.computeIfAbsent(context.getServerHandler().playerEntity, p -> new ArrayBlockingQueue<>(16))
                    .offer(m);
            return null;
        }
    }

    public static final class Client implements IMessageHandler<Reply, IMessage> {

        public IMessage onMessage(Reply r, MessageContext context) {
            if (r.action != null) receive.accept(r);
            return null;
        }
    }

    private static final class Stream {

        final BroadcastPacket packet;
        final ScoreTransfer upload;
        final byte[] bytes;
        int cursor;
        long expires;

        Stream(BroadcastPacket packet, ScoreTransfer upload, byte[] bytes, long expires) {
            this.packet = packet;
            this.upload = upload;
            this.bytes = bytes;
            this.expires = expires;
        }
    }

    private static OTERedstoneMusicPlayer machine(EntityPlayerMP p, BroadcastPacket m, boolean listening) {
        if (p.dimension != m.dim || !p.isEntityAlive()
            || m.y < 0
            || m.y >= 256
            || p.getDistanceSq(m.x + .5, m.y + .5, m.z + .5) > (listening ? 16384 : 64)
            || !p.worldObj.blockExists(m.x, m.y, m.z)) return null;
        TileEntity tile = p.worldObj.getTileEntity(m.x, m.y, m.z);
        if (!(tile instanceof IGregTechTileEntity) || tile.isInvalid()) return null;
        Object meta = ((IGregTechTileEntity) tile).getMetaTileEntity();
        if (!(meta instanceof OTERedstoneMusicPlayer)) return null;
        OTERedstoneMusicPlayer player = (OTERedstoneMusicPlayer) meta;
        if (!m.machine.equals(player.identity())) return null;
        if (listening
            && (!player.state.active || !player.state.song.equals(m.key) || !player.within(p, player.state.radius)))
            return null;
        return player;
    }

    @SubscribeEvent
    public void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        incoming.remove(e.player);
        uploads.remove(e.player);
        downloads.remove(e.player);
        busy.remove(e.player);
        nextUpload.remove(e.player);
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        ticks++;
        for (Runnable task; (task = callbacks.poll()) != null;) task.run();
        uploads.entrySet()
            .removeIf(e -> e.getValue().expires < ticks);
        int budget = 4;
        for (Map.Entry<EntityPlayerMP, ArrayBlockingQueue<BroadcastPacket>> entry : incoming.entrySet()) {
            EntityPlayerMP p = entry.getKey();
            for (int i = 0; i < 3; i++) {
                BroadcastPacket m = entry.getValue()
                    .poll();
                if (m == null) break;
                OTERedstoneMusicPlayer tile = machine(p, m, m.action == DOWNLOAD);
                if (tile == null) continue;
                try {
                    process(p, m, tile);
                } catch (IOException | RejectedExecutionException bad) {
                    uploads.remove(p);
                    busy.remove(p);
                    reply(p, m.copy(STATUS, 0, "failed"));
                }
            }
            Stream out = downloads.get(p);
            if (out == null || ticks % 2 != 0 || budget <= 0) continue;
            if (machine(p, out.packet, true) == null || !Config.allowMusicTransfer) {
                downloads.remove(p);
                continue;
            }
            int end = Math.min(out.cursor + BroadcastPacket.CHUNK, out.bytes.length);
            BroadcastPacket part = out.packet.copy(PART, out.cursor, out.packet.key);
            part.data = Arrays.copyOfRange(out.bytes, out.cursor, end);
            reply(p, part);
            out.cursor = end;
            if (end == out.bytes.length) downloads.remove(p);
            budget--;
        }
    }

    private void process(EntityPlayerMP p, BroadcastPacket m, OTERedstoneMusicPlayer tile) throws IOException {
        if (!library.ready) {
            reply(p, m.copy(STATUS, 0, "loading"));
            return;
        }
        if (m.action == LIST || m.action == TRACKS) {
            List<?> rows = library.rows;
            if (m.action == TRACKS) {
                Entry song = library.get(m.key);
                if (song == null || !tile.state.song.equals(m.key)) return;
                rows = song.tracks;
            } else if (m.key.equals("queue")) {
                List<Entry> selected = new ArrayList<>();
                for (String key : tile.queue) if (library.get(key) != null) selected.add(library.get(key));
                rows = selected;
            }
            int start = Math.max(0, Math.min(rows.size(), m.value));
            sendJson(p, m, rows.subList(start, Math.min(rows.size(), start + PAGE)));
        } else if (m.action == REFRESH) {
            if (!tile.owner(p) || ticks < nextScan) {
                reply(p, m.copy(STATUS, 0, "busy"));
                return;
            }
            nextScan = ticks + 200;
            worker.execute(() -> {
                library.scan();
                result(p, m, "refreshed");
            });
        } else if (m.action == DOWNLOAD) {
            Entry song = library.get(m.key);
            if (!Config.allowMusicTransfer || song == null
                || downloads.size() >= 8
                || downloads.containsKey(p)
                || !busy.add(p)) return;
            worker.execute(() -> {
                try {
                    BroadcastSong data = BroadcastSong.read(song.source, false);
                    if (!data.id.equals(m.key)) throw new IOException("Score changed");
                    byte[] bytes = data.pack();
                    callbacks.add(() -> {
                        busy.remove(p);
                        if (!incoming.containsKey(p) || machine(p, m, true) == null || downloads.size() >= 8) return;
                        downloads.put(p, new Stream(m, null, bytes, 0));
                        reply(p, m.copy(DOWNLOAD, bytes.length, m.key));
                    });
                } catch (IOException | RuntimeException bad) {
                    result(p, m, "failed");
                }
            });
        } else if (m.action == UPLOAD || m.action == PART) {
            if (!canUpload(p)) {
                uploads.remove(p);
                reply(p, m.copy(STATUS, 0, "denied"));
                return;
            }
            if (m.action == UPLOAD) {
                if (busy.contains(p) || uploads.size() >= 4 || ticks < nextUpload.getOrDefault(p, 0L)) {
                    reply(p, m.copy(STATUS, 0, "busy"));
                    return;
                }
                nextUpload.put(p, ticks + 200);
                uploads.put(p, new Stream(m, new ScoreTransfer(m.key, m.value), null, ticks + 200));
                reply(p, m);
                return;
            }
            Stream in = uploads.get(p);
            if (in == null || !in.packet.machine.equals(m.machine)) return;
            in.expires = ticks + 200;
            if (!in.upload.accept(m.key, m.value, m.data)) return;
            uploads.remove(p);
            busy.add(p);
            UUID owner = p.getUniqueID();
            worker.execute(() -> {
                try {
                    BroadcastSong song = BroadcastSong.unpack(in.upload.data, m.key);
                    if (current != this || Thread.currentThread()
                        .isInterrupted()) return;
                    String status = library.publish(song, owner, Config.musicUploadLimit);
                    OTHTechnology.LOG.info("Music upload {} by {}: {}", m.key, owner, status);
                    result(p, m, status);
                } catch (IOException | RuntimeException bad) {
                    OTHTechnology.LOG.warn("Rejected score from {}: {}", owner, bad.getMessage());
                    result(p, m, "rejected");
                }
            });
        } else if (m.action == STATE) tile.send(p, STATE);
        else if (tile.owner(p) || tile.state.unlocked) tile.control(m, p);
        else reply(p, m.copy(STATUS, 0, "denied"));
    }

    private void result(EntityPlayerMP p, BroadcastPacket m, String status) {
        callbacks.add(() -> {
            if (m.action != REFRESH) busy.remove(p);
            if (incoming.containsKey(p)) reply(p, m.copy(STATUS, 0, status));
        });
    }
}
