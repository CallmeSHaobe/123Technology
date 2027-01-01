package com.newmaa.othtech.common.machine.icecream;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.creativetab.CreativeTabsLoader;
import com.newmaa.othtech.common.machine.OTEIceCreamMachine;

import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.GregTechAPI;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

/** A passive service door. Tools, parts and fault records are handled exclusively by its controller. */
public final class IceServiceCover extends Block {

    private static final String NAME = "ice_service_cover";
    public static final IceServiceCover INSTANCE = new IceServiceCover();

    private IceServiceCover() {
        super(Material.iron);
        setBlockName(NAME);
        setBlockTextureName(OTHTechnology.MODID + ":" + NAME);
        setCreativeTab(CreativeTabsLoader.tabothtech);
        setHardness(3F);
        setResistance(10F);
        setHarvestLevel("pickaxe", 1);
        setStepSound(soundTypeMetal);
    }

    public static void register() {
        GameRegistry.registerBlock(INSTANCE, NAME);
        GregTechAPI.registerMachineBlock(INSTANCE, 1);
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        super.onBlockAdded(world, x, y, z);
        GregTechAPI.causeMachineUpdate(world, x, y, z);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        GregTechAPI.causeMachineUpdate(world, x, y, z);
        super.breakBlock(world, x, y, z, block, meta);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        if (world.isRemote) return true;
        if (player.getDistanceSq(x + 0.5D, y + 0.5D, z + 0.5D) > 64D) return true;

        // Look only at possible controller positions for this door. Never load a neighbouring chunk to repair it.
        for (ForgeDirection front : ForgeDirection.VALID_DIRECTIONS) {
            if (front.offsetY != 0) continue;
            for (int port = 0; port < 4; port++) {
                // Viewed from the street, left front/rear = motor/probe, right front/rear = gearbox/scraper.
                int left = port < 2 ? 3 : -3;
                int depth = 1 + (port & 1);
                int cx = x + front.offsetX * depth + front.offsetZ * left;
                int cz = z + front.offsetZ * depth - front.offsetX * left;
                if (!world.blockExists(cx, y, cz)) continue;
                TileEntity tile = world.getTileEntity(cx, y, cz);
                if (!(tile instanceof IGregTechTileEntity gt) || gt.getFrontFacing() != front
                    || !(gt.getMetaTileEntity() instanceof OTEIceCreamMachine machine)
                    || !machine.mMachine) continue;
                if (gt.isUseableByPlayer(player)) {
                    if (player.getHeldItem() == null) {
                        player.addChatMessage(new ChatComponentTranslation("ote.icm.port." + port));
                    } else if (!machine.service(port, player)) {
                        player.addChatMessage(
                            new ChatComponentTranslation(
                                "ote.icm.port.failed",
                                new ChatComponentTranslation("ote.icm.port." + port)));
                    }
                }
                // Consume even rejected interactions, preventing vanilla item use after a failed repair.
                return true;
            }
        }
        player.addChatMessage(new ChatComponentTranslation("ote.cm.icm.5"));
        return true;
    }
}
