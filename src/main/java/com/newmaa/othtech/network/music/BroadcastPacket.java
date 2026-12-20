package com.newmaa.othtech.network.music;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import io.netty.buffer.ByteBuf;

/** One bounded frame. Coordinates and identity are checked again on the server thread. */
public class BroadcastPacket implements IMessage {

    public enum Action {
        OPEN,
        STATE,
        STATUS,
        LIST,
        TRACKS,
        DOWNLOAD,
        UPLOAD,
        PART,
        REFRESH,
        PLAY,
        TOGGLE,
        STOP,
        STEP,
        SEEK,
        MODE,
        ENHANCE,
        ADD,
        REMOVE,
        CLEAR,
        MIX,
        RESET,
        RADIUS,
        VOLUME,
        ACCESS,
        LABEL,
        RESUME,
        EMPTY,
        SIGNAL,
        COMPARATOR
    }

    public static final int CHUNK = 24 * 1024;
    public int dim, x, y, z, value;
    public UUID machine;
    public Action action;
    public String key = "";
    public byte[] data = new byte[0];

    public BroadcastPacket() {}

    public BroadcastPacket(IGregTechTileEntity tile, UUID id, Action action) {
        dim = tile.getWorld().provider.dimensionId;
        x = tile.getXCoord();
        y = tile.getYCoord();
        z = tile.getZCoord();
        machine = id;
        this.action = action;
    }

    public BroadcastPacket copy(Action next, int arg, String text) {
        BroadcastPacket p = new BroadcastPacket();
        p.dim = dim;
        p.x = x;
        p.y = y;
        p.z = z;
        p.machine = machine;
        p.action = next;
        p.value = arg;
        p.key = text;
        return p;
    }

    public void toBytes(ByteBuf b) {
        byte[] bytes = key.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > 512 || data.length > CHUNK) throw new IllegalArgumentException("Oversized broadcast");
        b.writeInt(dim)
            .writeInt(x)
            .writeInt(y)
            .writeInt(z)
            .writeLong(machine.getMostSignificantBits())
            .writeLong(machine.getLeastSignificantBits())
            .writeByte(action.ordinal())
            .writeInt(value)
            .writeShort(bytes.length)
            .writeBytes(bytes)
            .writeBytes(data);
    }

    public void fromBytes(ByteBuf b) {
        if (b.readableBytes() < 39) return;
        dim = b.readInt();
        x = b.readInt();
        y = b.readInt();
        z = b.readInt();
        machine = new UUID(b.readLong(), b.readLong());
        int op = b.readUnsignedByte();
        value = b.readInt();
        int len = b.readUnsignedShort();
        if (op >= Action.values().length || len > 512 || len > b.readableBytes() || b.readableBytes() - len > CHUNK)
            return;
        key = b.toString(b.readerIndex(), len, StandardCharsets.UTF_8);
        b.skipBytes(len);
        data = new byte[b.readableBytes()];
        b.readBytes(data);
        action = Action.values()[op];
    }

    public static final class Reply extends BroadcastPacket {

        public Reply() {}

        Reply(BroadcastPacket p) {
            dim = p.dim;
            x = p.x;
            y = p.y;
            z = p.z;
            machine = p.machine;
            action = p.action;
            value = p.value;
            key = p.key;
            data = p.data;
        }
    }
}
