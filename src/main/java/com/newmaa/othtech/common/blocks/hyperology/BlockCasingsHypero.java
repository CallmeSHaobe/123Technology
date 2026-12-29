package com.newmaa.othtech.common.blocks.hyperology;

import static com.newmaa.othtech.common.creativetab.CreativeTabsLoader.tabothtech;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.blocks.deepseiko.BlockDeepSeikoCasing;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IBlockWithActiveOffset;
import gregtech.api.interfaces.IBlockWithClientMeta;
import gregtech.api.interfaces.IBlockWithTextures;
import gregtech.api.interfaces.IHasIndexedTexture;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.net.ClientMetaTrackerRegistry;
import gregtech.api.net.GTCoilTrackerAccess;
import gregtech.api.render.TextureFactory;
import gregtech.common.data.GTCoilTracker;
import gregtech.common.render.GTRendererBlock;

public final class BlockCasingsHypero extends Block
    implements IHasIndexedTexture, IBlockWithTextures, IBlockWithClientMeta, IBlockWithActiveOffset {

    static final String NAME = "hyperologyCasings";
    public static final int RODIN_IV = 0;
    public static final int RODIN_LUV = 1;
    public static final int RODIN_ZPM = 2;
    public static final int PLUTONIUM_ANTIMONY = 3;
    public static final int PLUTONIUM_ANTIMONY_PIPE = 4;
    public static final int EXCITATION = 5;
    public static final int CONCENTRATOR = 6;
    public static final int ELECTRON_GENERATOR = 7;
    public static final int COLLIMATOR = 8;
    public static final int GADOLINIUM_BERYLLIUM = 9;
    public static final int RODIN_UHV = 10;
    public static final int RODIN_UIV = 11;
    public static final int RODIN_UXV = 12;
    public static final int PARTICLE_PIPE = 13;
    public static final int CRITICAL_RESTRAINT = 14;
    public static final int OBSERVATION = 15;
    private static final int COUNT = OBSERVATION + 1;
    private static final int FIRST_TEXTURE = (BlockDeepSeikoCasing.TEXTURE_PAGE << 7) + 64;
    private final IIconContainer[] icons = new IIconContainer[COUNT];
    private final ITexture[][][] textures = new ITexture[COUNT * 2][][];

    BlockCasingsHypero() {
        super(Material.iron);
        setBlockName(NAME);
        setHardness(9.0F);
        setResistance(20.0F);
        setStepSound(soundTypeMetal);
        setHarvestLevel("pickaxe", 2);
        setCreativeTab(tabothtech);
        for (int meta = 0; meta < COUNT; meta++) {
            String path = "hyperology/" + switch (meta) {
                case RODIN_IV, RODIN_LUV, RODIN_ZPM -> "rodin_" + (meta + 1);
                case PLUTONIUM_ANTIMONY -> "pusb_casing";
                case PLUTONIUM_ANTIMONY_PIPE -> "pusb_pipe";
                case EXCITATION -> "nbtimg_exciter";
                case CONCENTRATOR -> "field_concentrator";
                case ELECTRON_GENERATOR -> "electron_generator";
                case COLLIMATOR -> "field_collimator";
                case GADOLINIUM_BERYLLIUM -> "gdbe_casing";
                case RODIN_UHV -> "rodin_4";
                case RODIN_UIV -> "rodin_5";
                case RODIN_UXV -> "rodin_6";
                case PARTICLE_PIPE -> "particle_pipe";
                case CRITICAL_RESTRAINT -> "critical_restraint";
                case OBSERVATION -> "observer";
                default -> throw new IllegalArgumentException("Unknown hyperology casing " + meta);
            };
            icons[meta] = Textures.BlockIcons.custom(OTHTechnology.MODID, path);
            ITexture base = TextureFactory.of(icons[meta]);
            textures[meta] = allSides(base);
            if (isCoil(meta)) {
                IIconContainer glow = Textures.BlockIcons.custom(OTHTechnology.MODID, path + "_glow");
                textures[meta + COUNT] = allSides(
                    base,
                    TextureFactory.builder()
                        .addIcon(glow)
                        .glow()
                        .build());
            } else {
                textures[meta + COUNT] = textures[meta];
            }
            Textures.BlockIcons.setCasingTextureForId(getTextureIndex(meta), base);
        }
        ClientMetaTrackerRegistry.register(this, new GTCoilTrackerAccess());
    }

    private static ITexture[][] allSides(ITexture... layers) {
        return new ITexture[][] { layers, layers, layers, layers, layers, layers };
    }

    @Override
    public int getClientMeta(World world, int x, int y, int z) {
        int meta = world.getBlockMetadata(x, y, z);
        return isCoil(meta) && GTCoilTracker.isCoilActive(world, x, y, z) ? meta + ACTIVE_OFFSET : meta;
    }

    private static boolean isCoil(int meta) {
        return meta <= RODIN_ZPM || (meta >= RODIN_UHV && meta <= RODIN_UXV);
    }

    @Override
    public int getTextureIndex(int meta) {
        int tier = meta % ACTIVE_OFFSET;
        return tier >= 0 && tier < COUNT ? FIRST_TEXTURE + tier : Textures.BlockIcons.ERROR_TEXTURE_INDEX;
    }

    @Override
    public ITexture[][] getTextures(int meta) {
        int tier = meta % ACTIVE_OFFSET;
        if (tier < 0 || tier >= COUNT) return null;
        return textures[tier + (meta >= ACTIVE_OFFSET ? COUNT : 0)];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderType() {
        return GTRendererBlock.RENDER_ID;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        // GT registers both icon containers during its block atlas pass.
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        int tier = meta % ACTIVE_OFFSET;
        return icons[tier >= 0 && tier < COUNT ? tier : 0].getIcon();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        for (int meta = 0; meta < COUNT; meta++) list.add(new ItemStack(item, 1, meta));
    }

    @Override
    public int damageDropped(int meta) {
        return meta % ACTIVE_OFFSET;
    }

    @Override
    public int getDamageValue(World world, int x, int y, int z) {
        return damageDropped(world.getBlockMetadata(x, y, z));
    }
}
