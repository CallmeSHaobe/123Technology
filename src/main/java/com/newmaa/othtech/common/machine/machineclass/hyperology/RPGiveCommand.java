package com.newmaa.othtech.common.machine.machineclass.hyperology;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.List;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentTranslation;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.world.RPData;

import gregtech.common.misc.spaceprojects.SpaceProjectManager;

/** Operator-only grant, in particles rather than the ledger's internal eighths. */
public final class RPGiveCommand extends CommandBase {

    @Override
    public String getCommandName() {
        return "rpgive";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "ote.command.rph.usage";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (!canCommandSenderUseCommand(sender) || args.length < 1
            || args.length > 2
            || (args.length == 1 && !(sender instanceof EntityPlayerMP)))
            throw new WrongUsageException(getCommandUsage(sender));

        long eighths = parseEighths(args[0]);
        EntityPlayerMP player = args.length == 2 ? getPlayer(sender, args[1]) : (EntityPlayerMP) sender;
        UUID team = SpaceProjectManager.getLeader(player.getUniqueID());
        RPData data = RPData.get(player.worldObj);
        data.credit(team, eighths);
        String amount = ProbabilityInterference.particles(BigInteger.valueOf(eighths));
        sender.addChatMessage(
            new ChatComponentTranslation(
                "ote.command.rph.given",
                player.getCommandSenderName(),
                amount,
                ProbabilityInterference.particles(data.balance(team))));
        OTHTechnology.LOG.info(
            "{} granted {} RP to {} (GT team {})",
            sender.getCommandSenderName(),
            amount,
            player.getCommandSenderName(),
            team);
    }

    static long parseEighths(String input) {
        try {
            if (!input.matches("[0-9]+(?:\\.[0-9]{1,3})?")) throw new NumberFormatException();
            long eighths = new BigDecimal(input).multiply(BigDecimal.valueOf(ProbabilityInterference.EIGHTHS))
                .longValueExact();
            if (eighths <= 0) throw new NumberFormatException();
            return eighths;
        } catch (NumberFormatException | ArithmeticException invalid) {
            throw new CommandException(
                "ote.command.rph.amount",
                ProbabilityInterference.particles(BigInteger.ONE),
                ProbabilityInterference.particles(BigInteger.valueOf(Long.MAX_VALUE)));
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        return args.length == 2 ? getListOfStringsMatchingLastWord(
            args,
            MinecraftServer.getServer()
                .getAllUsernames())
            : null;
    }
}
