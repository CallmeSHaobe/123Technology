package com.newmaa.othtech.common.machine.machineclass.microcosm;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;

import com.newmaa.othtech.common.machine.OTEMicrocosmCabinet;

import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

public final class MicrocosmReviewCommand extends CommandBase {

    @Override
    public String getCommandName() {
        return "mccreview";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "ote.mcc.review.usage";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (!(sender instanceof EntityPlayerMP player) || !canCommandSenderUseCommand(sender)
            || (args.length != 4 && args.length != 7 && !(args.length == 8 && "confirm".equals(args[7]))))
            throw new WrongUsageException(getCommandUsage(sender));
        int x = parseInt(sender, args[0]), y = parseIntBounded(sender, args[1], 0, 255), z = parseInt(sender, args[2]);
        int index = parseIntBounded(sender, args[3], 1, 8) - 1;
        var world = player.worldObj;
        if (!world.blockExists(x, y, z) || !(world.getTileEntity(x, y, z) instanceof IGregTechTileEntity tile)
            || !(tile.getMetaTileEntity() instanceof OTEMicrocosmCabinet cabinet)) {
            sender.addChatMessage(new ChatComponentTranslation("ote.mcc.offline"));
            return;
        }
        String evidence = cabinet.reviewEvidence(index);
        if (evidence.isEmpty()) {
            sender.addChatMessage(new ChatComponentTranslation("ote.mcc.review.denied"));
            return;
        }
        sender.addChatMessage(new ChatComponentText(evidence));
        if (args.length == 4) return;
        try {
            long batch = Long.parseLong(args[4]), amount = Long.parseLong(args[6]);
            String result = cabinet.reviewColumn(index, player.getUniqueID(), batch, args[5], amount, args.length == 8);
            if ("done".equals(result)) com.newmaa.othtech.OTHTechnology.LOG.warn(
                "Microcosm review by {} at {} [{},{},{}] column {} {} applied={}",
                player.getUniqueID(),
                world.provider.dimensionId,
                x,
                y,
                z,
                index + 1,
                evidence,
                amount);
            sender.addChatMessage(new ChatComponentTranslation("ote.mcc.review." + result, amount));
        } catch (NumberFormatException invalid) {
            throw new WrongUsageException(getCommandUsage(sender));
        }
    }
}
