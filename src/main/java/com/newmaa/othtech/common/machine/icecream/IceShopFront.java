package com.newmaa.othtech.common.machine.icecream;

import java.util.Arrays;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;

import com.newmaa.othtech.client.effects.IceShopRenderer;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import io.netty.buffer.ByteBuf;

/** Per-controller display feed. Clients never submit orders, diagnoses or player data through this channel. */
public final class IceShopFront {

    public static final int OPEN = 0, MAKING = 1, REVIEW = 2, FAULT = 3, PAUSED = 4;
    private static SimpleNetworkWrapper channel;
    private int[] previous;

    public static void register() {
        channel = NetworkRegistry.INSTANCE.newSimpleChannel("oth_ice_front");
        channel.registerMessage(Handler.class, Snapshot.class, 0, Side.CLIENT);
    }

    /** Numbers, service status, self-service flag and trim from the last scan. Null removes a broken-up shop. */
    public void update(IGregTechTileEntity base, int[] state, long tick) {
        if (channel == null || !(base.getWorld() instanceof WorldServer world)) return;
        // Replay once per second for new observers, even when a machine has been idle for hours.
        if (Arrays.equals(state, previous) && (state == null || tick % 20 != 0)) return;
        previous = state == null ? null : state.clone();
        Snapshot message = new Snapshot();
        message.dimension = world.provider.dimensionId;
        message.x = base.getXCoord();
        message.y = base.getYCoord();
        message.z = base.getZCoord();
        if (state != null) {
            message.left = state[0];
            message.right = state[1];
            message.status = state[2];
            message.automatic = state[3] != 0;
            message.decorTier = state[4];
        }
        for (Object entry : world.playerEntities) {
            if (entry instanceof EntityPlayerMP player && !(player instanceof FakePlayer)
                && world.getPlayerManager()
                    .isPlayerWatchingChunk(player, message.x >> 4, message.z >> 4)) {
                channel.sendTo(message, player);
            }
        }
    }

    public static final class Snapshot implements IMessage {

        public int dimension, x, y, z;
        public int left, right, status = -1, decorTier;
        public boolean automatic;

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(dimension);
            buf.writeInt(x);
            buf.writeShort(y);
            buf.writeInt(z);
            buf.writeInt(left);
            buf.writeInt(right);
            buf.writeByte(status);
            buf.writeBoolean(automatic);
            buf.writeByte(decorTier);
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            dimension = buf.readInt();
            x = buf.readInt();
            y = buf.readShort();
            z = buf.readInt();
            left = buf.readInt();
            right = buf.readInt();
            status = buf.readByte();
            automatic = buf.readBoolean();
            // A counter-only server does not advertise a skin. Keep the original blocks in that case.
            decorTier = buf.isReadable() ? buf.readUnsignedByte() : 0;
        }
    }

    public static final class Handler implements IMessageHandler<Snapshot, IMessage> {

        @Override
        public IMessage onMessage(Snapshot message, MessageContext ctx) {
            IceShopRenderer.receive(message);
            return null;
        }
    }
}
