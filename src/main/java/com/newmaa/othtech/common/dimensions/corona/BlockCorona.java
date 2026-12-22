package com.newmaa.othtech.common.dimensions.corona;

import static com.newmaa.othtech.common.dimensions.corona.CoronaLoader.ACTIVE;
import static com.newmaa.othtech.common.dimensions.corona.CoronaLoader.CREATIVE_GATE;
import static com.newmaa.othtech.common.dimensions.corona.CoronaLoader.EMPTY;
import static com.newmaa.othtech.common.dimensions.corona.CoronaLoader.RELAY;
import static com.newmaa.othtech.common.dimensions.corona.CoronaLoader.RETURN_GATE;

import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;

import com.newmaa.othtech.common.dimensions.corona.CoronaSavedData.Door;
import com.newmaa.othtech.common.dimensions.corona.CoronaSavedData.Site;
import com.newmaa.othtech.common.dimensions.ross123b.WorldProviderRoss123b;
import com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

final class BlockCorona extends Block {

    @SideOnly(Side.CLIENT)
    private IIcon active, endpoint, relay;

    BlockCorona() {
        super(Material.iron);
        setBlockName("oth.corona.gate");
        setBlockTextureName(CoronaLoader.TEXTURES + "gate");
        setStepSound(soundTypeMetal);
        setHardness(4F);
        setResistance(6000000F);
        setLightLevel(1F);
    }

    private static boolean isGate(int meta) {
        return meta == EMPTY || meta == ACTIVE;
    }

    @Override
    public float getBlockHardness(World world, int x, int y, int z) {
        return world.getBlockMetadata(x, y, z) == RETURN_GATE ? -1F : super.getBlockHardness(world, x, y, z);
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        list.add(new ItemStack(item, 1, EMPTY));
        list.add(new ItemStack(item, 1, CREATIVE_GATE));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public Item getItem(World world, int x, int y, int z) {
        int meta = world.getBlockMetadata(x, y, z);
        return isGate(meta) || meta == CREATIVE_GATE ? Item.getItemFromBlock(this) : null;
    }

    @Override
    public int getDamageValue(World world, int x, int y, int z) {
        return world.getBlockMetadata(x, y, z) == CREATIVE_GATE ? CREATIVE_GATE : EMPTY;
    }

    @Override
    public int getMobilityFlag() {
        return 2;
    }

    @Override
    public boolean canEntityDestroy(IBlockAccess world, int x, int y, int z, Entity entity) {
        return false;
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return isGate(meta) ? Item.getItemFromBlock(this) : null;
    }

    @Override
    protected boolean canSilkHarvest() {
        return false;
    }

    @Override
    public boolean removedByPlayer(World world, EntityPlayer player, int x, int y, int z, boolean harvest) {
        int meta = world.getBlockMetadata(x, y, z);
        if (meta == RETURN_GATE) return false;
        if (meta == CREATIVE_GATE) return super.removedByPlayer(world, player, x, y, z, harvest);
        if (world.isRemote) return world.setBlockToAir(x, y, z);
        if (world.getBlock(x, y, z) != this) return false;
        CoronaSavedData data = CoronaSavedData.get(world);
        Door door = Door.at(world, x, y, z);
        Site site;
        if (isGate(meta)) {
            site = data.doors.get(door);
            if (site == null) return super.removedByPlayer(world, player, x, y, z, harvest);
        } else {
            if (meta != RELAY || !(world.provider instanceof WorldProviderRoss123b)) return false;
            site = data.sites.get(CoronaSites.idAt(x, z));
            if (site == null || !site.available() || !site.isRelay(x, y, z)) return false;
        }
        if (!(player instanceof EntityPlayerMP) || player instanceof FakePlayer) return false;
        // The core cannot stack. Vanilla's addItemStackToInventory silently voids creative overflow.
        int slot = player.inventory.getFirstEmptyStack();
        if (slot < 0) {
            CoronaLoader.say(player, "inventory_full");
            return false;
        }
        // Reserve the bound core before breakBlock runs, so the block cannot also drop a second copy.
        if (isGate(meta)) data.doors.remove(door);
        if (!world.setBlockToAir(x, y, z)) {
            if (isGate(meta)) data.doors.put(door, site);
            return false;
        }
        if (isGate(meta)) {
            site.linked = false;
            site.recoverableDoor = false;
            data.markDirty();
        } else {
            InstituteEventHandler.activate(world, site);
            CoronaLoader.say(player, "alarm");
        }
        player.inventory.setInventorySlotContents(slot, CoronaLoader.core(site));
        player.inventory.markDirty();
        return true;
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        if (world.isRemote || !(player instanceof EntityPlayerMP mp) || player instanceof FakePlayer) return true;
        int meta = world.getBlockMetadata(x, y, z);
        if (meta == RELAY) {
            CoronaLoader.say(player, "record");
            return true;
        }
        if (player.ridingEntity != null || player.riddenByEntity != null) {
            CoronaLoader.say(player, "dismount");
            return true;
        }
        if (meta == RETURN_GATE) {
            if (SolarCoreLoader.isCore(world) && y == CoronaSites.FLOOR + 1) InstituteLanding.leave(mp, x, z);
            return true;
        }
        if (SolarCoreLoader.isCore(world)) {
            CoronaLoader.say(player, "exterior");
            return true;
        }
        Door door = Door.at(world, x, y, z);
        if (meta == CREATIVE_GATE) {
            if (player.capabilities.isCreativeMode) InstituteLanding.enterCreative(mp, door);
            else CoronaLoader.say(player, "creative_only");
            return true;
        }
        if (!isGate(meta)) return true;
        CoronaSavedData data = CoronaSavedData.get(world);
        Site site = data.doors.get(door);
        if (site != null) {
            InstituteLanding.enter(mp, site);
            return true;
        }
        if (meta != EMPTY) {
            CoronaLoader.say(player, "invalid");
            return true;
        }
        ItemStack stack = player.getCurrentEquippedItem();
        if (stack == null || stack.getItem() != CoronaLoader.CORE || stack.stackSize <= 0) {
            CoronaLoader.say(player, "need_core");
            return true;
        }
        NBTTagCompound tag = stack.getTagCompound();
        // A creative inventory core has no institute. Never turn a stale bound core into a test gate.
        if (tag == null || (!tag.hasKey("Institute") && !tag.hasKey("Started")
            && !tag.hasKey("OriginX")
            && !tag.hasKey("OriginZ"))) {
            if (!player.capabilities.isCreativeMode) CoronaLoader.say(player, "creative_only");
            else if (world.setBlockMetadataWithNotify(x, y, z, CREATIVE_GATE, 3)) CoronaLoader.say(player, "linked");
            else CoronaLoader.say(player, "blocked");
            return true;
        }
        site = data.sites.get(tag.getLong("Institute"));
        if (site == null || site.start < 0
            || site.linked
            || site.recoverableDoor
            || site.retired
            || !tag.hasKey("Institute")
            || !tag.hasKey("Started")
            || tag.getLong("Started") != site.start
            || tag.getInteger("OriginX") != site.plan.x()
            || tag.getInteger("OriginZ") != site.plan.z()) {
            CoronaLoader.say(player, "invalid");
            return true;
        }
        if (!world.setBlockMetadataWithNotify(x, y, z, ACTIVE, 2)) {
            CoronaLoader.say(player, "blocked");
            return true;
        }
        site.linked = true;
        site.door = door;
        data.doors.put(door, site);
        data.markDirty();
        player.inventory.decrStackSize(player.inventory.currentItem, 1);
        player.inventory.markDirty();
        CoronaLoader.say(player, "linked");
        return true;
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        super.onBlockAdded(world, x, y, z);
        int meta = world.getBlockMetadata(x, y, z);
        if (meta == RETURN_GATE) SolarCoreLoader.setGate(world, x, y, z, true);
        if (isGate(meta) && !world.isRemote) {
            CoronaSavedData data = CoronaSavedData.get(world);
            Site site = data.doors.get(Door.at(world, x, y, z));
            if (site != null && site.recoverableDoor
                && (meta == ACTIVE || world.setBlockMetadataWithNotify(x, y, z, ACTIVE, 2))) {
                site.recoverableDoor = false;
                site.linked = true;
                data.markDirty();
            }
        }
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        if (!world.isRemote && !world.restoringBlockSnapshots) {
            if (meta == RETURN_GATE) SolarCoreLoader.setGate(world, x, y, z, false);
            if (meta == RELAY && world.provider instanceof WorldProviderRoss123b) {
                CoronaSavedData data = CoronaSavedData.get(world);
                Site site = data.sites.get(CoronaSites.idAt(x, z));
                if (site != null && site.isRelay(x, y, z)) InstituteEventHandler.missingRelay(data, site);
            }
            if (isGate(meta)) {
                CoronaSavedData data = CoronaSavedData.get(world);
                Door door = Door.at(world, x, y, z);
                Site site = data.doors.remove(door);
                if (site != null) {
                    // A non-player removal returns the inserted core independently of doTileDrops.
                    EntityItem core = new EntityItem(world, x + .5, y + .5, z + .5, CoronaLoader.core(site));
                    core.delayBeforeCanPickup = 10;
                    // Replacing the gate at the same position recovers a vetoed drop. The missing
                    // gate must never continue powering the solar field in the meantime.
                    site.linked = false;
                    site.recoverableDoor = !world.spawnEntityInWorld(core);
                    if (site.recoverableDoor) data.doors.put(door, site);
                    data.markDirty();
                }
            }
        }
        super.breakBlock(world, x, y, z, block, meta);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        super.registerBlockIcons(register);
        active = register.registerIcon(CoronaLoader.TEXTURES + "active");
        endpoint = register.registerIcon(CoronaLoader.TEXTURES + "return_gate");
        relay = register.registerIcon(CoronaLoader.TEXTURES + "relay");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return switch (meta) {
            case ACTIVE, CREATIVE_GATE -> active;
            case RETURN_GATE -> endpoint;
            case RELAY -> relay;
            default -> blockIcon;
        };
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(World world, int x, int y, int z, Random random) {
        int meta = world.getBlockMetadata(x, y, z);
        if (meta == EMPTY) return;
        for (int i = 0; i < 3; i++) {
            double a = random.nextFloat() * Math.PI * 2;
            world.spawnParticle(
                meta == RELAY ? "flame" : "portal",
                x + .5 + .8 * Math.sin(a),
                y + random.nextDouble(),
                z + .5 + .8 * Math.cos(a),
                0,
                .2,
                0);
        }
    }
}
