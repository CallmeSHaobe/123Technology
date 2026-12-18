package com.newmaa.othtech.common.dimensions.corona;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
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

    enum Kind {

        GATE("gate"),
        CREATIVE_GATE("creative_gate"),
        RETURN_GATE("return_gate"),
        RELAY("relay");

        final String key;

        Kind(String key) {
            this.key = key;
        }
    }

    private final Kind kind;
    @SideOnly(Side.CLIENT)
    private IIcon active;

    BlockCorona(Kind kind) {
        super(Material.iron);
        this.kind = kind;
        setBlockName("oth.corona." + kind.key);
        setBlockTextureName(CoronaLoader.TEXTURES + (kind == Kind.CREATIVE_GATE ? "active" : kind.key));
        setStepSound(soundTypeMetal);
        setHardness(kind == Kind.RETURN_GATE ? -1F : 4F);
        setResistance(6000000F);
        setLightLevel(1F);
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
        return kind == Kind.GATE ? Item.getItemFromBlock(this) : null;
    }

    @Override
    protected boolean canSilkHarvest() {
        return false;
    }

    @Override
    public boolean removedByPlayer(World world, EntityPlayer player, int x, int y, int z, boolean harvest) {
        if (kind == Kind.RETURN_GATE) return false;
        if (kind == Kind.CREATIVE_GATE) return super.removedByPlayer(world, player, x, y, z, harvest);
        if (world.isRemote) return world.setBlockToAir(x, y, z);
        if (world.getBlock(x, y, z) != this) return false;
        CoronaSavedData data = CoronaSavedData.get(world);
        Door door = Door.at(world, x, y, z);
        Site site;
        if (kind == Kind.GATE) {
            site = data.doors.get(door);
            if (site == null) return super.removedByPlayer(world, player, x, y, z, harvest);
        } else {
            if (!(world.provider instanceof WorldProviderRoss123b)) return false;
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
        if (kind == Kind.GATE) data.doors.remove(door);
        if (!world.setBlockToAir(x, y, z)) {
            if (kind == Kind.GATE) data.doors.put(door, site);
            return false;
        }
        if (kind == Kind.GATE) {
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
        if (kind == Kind.RELAY) {
            CoronaLoader.say(player, "record");
            return true;
        }
        if (player.ridingEntity != null || player.riddenByEntity != null) {
            CoronaLoader.say(player, "dismount");
            return true;
        }
        if (kind == Kind.RETURN_GATE) {
            if (SolarCoreLoader.isCore(world) && y == CoronaSites.FLOOR + 1) InstituteLanding.leave(mp, x, z);
            return true;
        }
        if (SolarCoreLoader.isCore(world)) {
            CoronaLoader.say(player, "exterior");
            return true;
        }
        Door door = Door.at(world, x, y, z);
        if (kind == Kind.CREATIVE_GATE) {
            if (player.capabilities.isCreativeMode) InstituteLanding.enterCreative(mp, door);
            else CoronaLoader.say(player, "creative_only");
            return true;
        }
        CoronaSavedData data = CoronaSavedData.get(world);
        Site site = data.doors.get(door);
        if (site != null) {
            InstituteLanding.enter(mp, site);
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
            else if (world.setBlock(x, y, z, CoronaLoader.CREATIVE_GATE, 0, 3)) CoronaLoader.say(player, "linked");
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
        site.linked = true;
        site.door = door;
        data.doors.put(door, site);
        data.markDirty();
        player.inventory.decrStackSize(player.inventory.currentItem, 1);
        player.inventory.markDirty();
        world.setBlockMetadataWithNotify(x, y, z, 1, 2);
        CoronaLoader.say(player, "linked");
        return true;
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        super.onBlockAdded(world, x, y, z);
        if (kind == Kind.RETURN_GATE) SolarCoreLoader.setGate(world, x, y, z, true);
        if (kind == Kind.GATE && !world.isRemote) {
            CoronaSavedData data = CoronaSavedData.get(world);
            Site site = data.doors.get(Door.at(world, x, y, z));
            if (site != null && site.recoverableDoor) {
                site.recoverableDoor = false;
                site.linked = true;
                world.setBlockMetadataWithNotify(x, y, z, 1, 2);
                data.markDirty();
            }
        }
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        if (!world.isRemote && !world.restoringBlockSnapshots) {
            if (kind == Kind.RETURN_GATE) SolarCoreLoader.setGate(world, x, y, z, false);
            if (kind == Kind.RELAY && world.provider instanceof WorldProviderRoss123b) {
                CoronaSavedData data = CoronaSavedData.get(world);
                Site site = data.sites.get(CoronaSites.idAt(x, z));
                if (site != null && site.isRelay(x, y, z)) InstituteEventHandler.missingRelay(data, site);
            }
            if (kind == Kind.GATE) {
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
        if (kind == Kind.GATE) active = register.registerIcon(CoronaLoader.TEXTURES + "active");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return kind == Kind.GATE && meta == 1 ? active : blockIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(World world, int x, int y, int z, Random random) {
        if (kind == Kind.GATE && world.getBlockMetadata(x, y, z) == 0) return;
        for (int i = 0; i < 3; i++) {
            double a = random.nextFloat() * Math.PI * 2;
            world.spawnParticle(
                kind == Kind.RELAY ? "flame" : "portal",
                x + .5 + .8 * Math.sin(a),
                y + random.nextDouble(),
                z + .5 + .8 * Math.cos(a),
                0,
                .2,
                0);
        }
    }
}
