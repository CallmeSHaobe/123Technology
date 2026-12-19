package com.newmaa.othtech.network.music;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

import com.newmaa.othtech.common.item.itemMisc.ItemPortableMusicPlayer;
import com.newmaa.othtech.common.item.itemMisc.PortablePlayerInventory;
import com.newmaa.othtech.common.music.device.MusicDeviceState;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import ic2.api.item.ElectricItem;
import io.netty.buffer.ByteBuf;

/** No library or track information crosses this channel. Only the server touches item charge. */
public final class PortablePlayerNetwork {

    public static final int START = 0, BEAT = 1, STOP = 2, ALLOW = 3, EMPTY = 4, REMOVED = 5;
    private static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel("oth_player");
    private static final Map<EntityPlayerMP, Request> requests = new ConcurrentHashMap<>();
    private final Map<UUID, Lease> leases = new HashMap<>();
    private final Map<UUID, UUID> owners = new HashMap<>();
    private final Map<UUID, Map<UUID, Integer>> carried = new HashMap<>();
    public static volatile Consumer<Reply> receive = reply -> {};

    public static void register() {
        CHANNEL.registerMessage(Server.class, Request.class, 0, Side.SERVER);
        CHANNEL.registerMessage(Client.class, Reply.class, 1, Side.CLIENT);
        FMLCommonHandler.instance()
            .bus()
            .register(new PortablePlayerNetwork());
    }

    public static void send(UUID device, int token, int op) {
        Request m = new Request();
        m.device = device;
        m.token = token;
        m.op = op;
        CHANNEL.sendToServer(m);
    }

    private static void reply(EntityPlayerMP player, UUID device, int token, int op) {
        Reply r = new Reply();
        r.device = device;
        r.token = token;
        r.op = op;
        CHANNEL.sendTo(r, player);
    }

    public static class Request implements IMessage {

        public UUID device;
        public int token, op;

        public void toBytes(ByteBuf b) {
            b.writeLong(device.getMostSignificantBits())
                .writeLong(device.getLeastSignificantBits())
                .writeInt(token)
                .writeByte(op);
        }

        public void fromBytes(ByteBuf b) {
            device = new UUID(b.readLong(), b.readLong());
            token = b.readInt();
            op = b.readUnsignedByte();
        }
    }

    public static final class Reply extends Request {
    }

    public static final class Server implements IMessageHandler<Request, IMessage> {

        public IMessage onMessage(Request m, MessageContext ctx) {
            if (m.op <= STOP) requests.put(ctx.getServerHandler().playerEntity, m);
            return null;
        }
    }

    public static final class Client implements IMessageHandler<Reply, IMessage> {

        public IMessage onMessage(Reply m, MessageContext ctx) {
            receive.accept(m);
            return null;
        }
    }

    private static final class Lease {

        final MusicDeviceState state;
        ItemStack stack;

        Lease(Request r, ItemStack stack) {
            state = new MusicDeviceState(r.device, r.token);
            this.stack = stack;
        }

        void pay(int eu) {
            if (eu > 0) ElectricItem.manager.discharge(stack, eu, Integer.MAX_VALUE, true, false, false);
        }

        int charge() {
            return (int) ElectricItem.manager.getCharge(stack);
        }
    }

    private void release(UUID owner) {
        Lease lease = leases.remove(owner);
        if (lease != null) lease.pay(lease.state.power.flush());
    }

    private Map<UUID, Integer> forget(UUID owner) {
        Map<UUID, Integer> old = carried.remove(owner);
        if (old != null) for (UUID id : old.keySet()) owners.remove(id, owner);
        return old;
    }

    @SubscribeEvent
    public void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.player instanceof EntityPlayerMP)) return;
        UUID owner = event.player.getUniqueID();
        requests.remove(event.player);
        release(owner);
        forget(owner);
    }

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != Side.SERVER
            || !(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP p = (EntityPlayerMP) event.player;
        UUID owner = p.getUniqueID();
        Lease lease = leases.get(owner);
        Request r = requests.remove(p);
        Map<UUID, Integer> previous = forget(owner);
        ItemStack current = null, requested = null;
        PortablePlayerInventory inventory = new PortablePlayerInventory(p);
        if (p.isEntityAlive()) for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.get(slot);
            if (stack == null || !(stack.getItem() instanceof ItemPortableMusicPlayer)) continue;
            UUID id = ItemPortableMusicPlayer.id(stack);
            if (id == null || owners.containsKey(id)) id = ItemPortableMusicPlayer.assign(stack);
            int charge = inventory.worn(slot) ? (int) ElectricItem.manager.getCharge(stack) : -1;
            if (inventory.worn(slot) && (previous == null || charge != previous.getOrDefault(id, -1)))
                inventory.syncWorn(slot);
            owners.put(id, owner);
            carried.computeIfAbsent(owner, x -> new HashMap<>())
                .put(id, charge);
            if (lease != null && lease.state.id.equals(id)) current = stack;
            if (r != null && r.device.equals(id)) requested = stack;
        }
        if (lease != null && current == null && p.isEntityAlive()) current = inventory.dragged(lease.state.id);
        if (lease != null && current != null) lease.stack = current;
        if (r != null && r.op == START) {
            release(owner);
            lease = null;
            if (requested == null) {
                reply(p, r.device, r.token, REMOVED);
                return;
            }
            lease = new Lease(r, requested);
            if (!p.capabilities.isCreativeMode && lease.charge() < 1) {
                reply(p, r.device, r.token, EMPTY);
                return;
            }
            leases.put(owner, lease);
            reply(p, r.device, r.token, ALLOW);
            return;
        }
        if (lease == null) return;
        MusicDeviceState state = lease.state;
        if (current == null) {
            release(owner);
            reply(p, state.id, state.token, REMOVED);
            return;
        }
        if (r != null && state.matches(r.device, r.token)) {
            if (r.op == STOP) {
                release(owner);
                return;
            }
            state.power.heartbeat();
            reply(p, state.id, state.token, ALLOW);
        }
        lease.pay(state.power.tick(lease.charge(), p.capabilities.isCreativeMode));
        if (state.power.expired() || !p.capabilities.isCreativeMode && lease.charge() < 1) {
            release(owner);
            reply(p, state.id, state.token, state.power.expired() ? REMOVED : EMPTY);
        }
    }
}
