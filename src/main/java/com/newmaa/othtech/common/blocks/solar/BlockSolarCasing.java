package com.newmaa.othtech.common.blocks.solar;

import java.util.List;

import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.blocks.deepseiko.BlockDeepSeikoCasing;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IHasIndexedTexture;
import gregtech.api.render.TextureFactory;

final class BlockSolarCasing extends BlockSolarStructure implements IHasIndexedTexture {

    // DeepSeikoBlocks reserves this OTH page before SolarMachineBlockLoader is loaded. Its low slots belong to
    // dsCasing.
    private static final int FIRST_TEXTURE = (BlockDeepSeikoCasing.TEXTURE_PAGE << 7) + 96;

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    BlockSolarCasing() {
        super(Material.iron);
        setBlockName("solarCasing");
        setStepSound(soundTypeMetal);
        for (SolarCasing type : SolarCasing.VALUES) {
            Textures.BlockIcons.setCasingTextureForId(getTextureIndex(type.meta), TextureFactory.of(this, type.meta));
        }
    }

    @Override
    public int getTextureIndex(int meta) {
        return meta >= 0 && meta < SolarCasing.VALUES.length ? FIRST_TEXTURE + meta
            : Textures.BlockIcons.ERROR_TEXTURE_INDEX;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        icons = new IIcon[SolarCasing.VALUES.length];
        for (SolarCasing type : SolarCasing.VALUES) {
            icons[type.meta] = register.registerIcon(OTHTechnology.MODID + ":solar/" + type.texture);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        if (side == 0 || side == 1) {
            if (meta == SolarCasing.LAGRANGE_PHASE_LOCKER.meta) {
                return icons[SolarCasing.SOLAR_PHASE_SEPARATOR.meta];
            }
            if (meta == SolarCasing.EVENT_HORIZON_CONFLUENCE_VALVE.meta) {
                return icons[SolarCasing.GRAVITATIONAL_LENS.meta];
            }
        }
        return icons[SolarCasing.validMeta(meta)];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        for (SolarCasing type : SolarCasing.VALUES) {
            list.add(new ItemStack(item, 1, type.meta));
        }
    }

    @Override
    public int damageDropped(int meta) {
        return SolarCasing.validMeta(meta);
    }
}
