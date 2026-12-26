package com.newmaa.othtech.common.machine.single;

import java.util.BitSet;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.util.FakePlayer;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;

/** One biome mask per watched chunk. Players arriving later get the normal chunk data. */
public final class WarpTaintPacket implements IMessage {

    private static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel("oth_warp_taint");

    private int dimension;
    private int chunkX;
    private int chunkZ;
    private byte[] columns;

    static void register() {
        CHANNEL.registerMessage(Handler.class, WarpTaintPacket.class, 0, Side.CLIENT);
    }

    static void send(WorldServer world, Chunk chunk, BitSet bits) {
        WarpTaintPacket packet = new WarpTaintPacket();
        packet.dimension = world.provider.dimensionId;
        packet.chunkX = chunk.xPosition;
        packet.chunkZ = chunk.zPosition;
        packet.columns = bits.toByteArray();
        for (Object entry : world.playerEntities) {
            if (entry instanceof EntityPlayerMP player && !(player instanceof FakePlayer)
                && world.getPlayerManager()
                    .isPlayerWatchingChunk(player, packet.chunkX, packet.chunkZ)) {
                CHANNEL.sendTo(packet, player);
            }
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(dimension);
        buf.writeInt(chunkX);
        buf.writeInt(chunkZ);
        buf.writeBytes(columns);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        dimension = buf.readInt();
        chunkX = buf.readInt();
        chunkZ = buf.readInt();
        columns = new byte[Math.min(32, buf.readableBytes())];
        buf.readBytes(columns);
    }

    public static final class Handler implements IMessageHandler<WarpTaintPacket, IMessage> {

        @Override
        public IMessage onMessage(WarpTaintPacket packet, MessageContext ctx) {
            Client.scheduleUpdate(packet);
            return null;
        }
    }

    // Forge registers the packet and handler on both sides. Keep javac's synthetic lambda client-only too.
    @SideOnly(Side.CLIENT)
    private static final class Client {

        static void scheduleUpdate(WarpTaintPacket packet) {
            Minecraft client = Minecraft.getMinecraft();
            client.func_152344_a(() -> {
                World world = client.theWorld;
                if (world == null || world.provider.dimensionId != packet.dimension
                    || !world.getChunkProvider()
                        .chunkExists(packet.chunkX, packet.chunkZ))
                    return;
                Chunk chunk = world.getChunkFromChunkCoords(packet.chunkX, packet.chunkZ);
                if (!chunk.isChunkLoaded || !WarpTaintSavedData.paint(chunk, BitSet.valueOf(packet.columns))) return;
                int x = packet.chunkX << 4;
                int z = packet.chunkZ << 4;
                world.markBlockRangeForRenderUpdate(x, 0, z, x + 15, 255, z + 15);
            });
        }
    }
}
