package com.newmaa.othtech.common.dimensions.corona;

import net.minecraft.entity.player.EntityPlayerMP;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import io.netty.buffer.ByteBuf;

/** Server to observer only. The client never supplies coordinates or modifies accident state. */
public final class CoronaSignal implements IMessage {

    private static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel("oth_corona");
    int x;
    int z;
    int age;

    public CoronaSignal() {}

    static void register() {
        CHANNEL.registerMessage(Handler.class, CoronaSignal.class, 0, Side.CLIENT);
    }

    static void send(EntityPlayerMP player, int x, int z, int age) {
        CoronaSignal message = new CoronaSignal();
        message.x = x;
        message.z = z;
        message.age = age;
        CHANNEL.sendTo(message, player);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        x = buf.readInt();
        z = buf.readInt();
        age = buf.readShort();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(x);
        buf.writeInt(z);
        buf.writeShort(age);
    }

    public static final class Handler implements IMessageHandler<CoronaSignal, IMessage> {

        @Override
        public IMessage onMessage(CoronaSignal message, MessageContext ctx) {
            CoronaEffects.accept(message);
            return null;
        }
    }
}
