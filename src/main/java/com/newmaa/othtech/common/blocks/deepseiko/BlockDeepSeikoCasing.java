package com.newmaa.othtech.common.blocks.deepseiko;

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

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IHasIndexedTexture;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.GTUtility;

public class BlockDeepSeikoCasing extends Block implements IHasIndexedTexture {

    /** GT casing 贴图页（0-127）：TST 占 115，我们用 114；GT 官方占用低段（0/1/2/8/16/17/20/42）。 */
    public static final byte TEXTURE_PAGE = 114;

    static {
        GTUtility.addTexturePage(TEXTURE_PAGE);
    }

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public BlockDeepSeikoCasing() {
        super(Material.iron);
        this.setBlockName("dsCasing");
        this.setHardness(9.0F);
        this.setResistance(20.0F);
        this.setStepSound(Block.soundTypeMetal);
        this.setHarvestLevel("wrench", 2);
        this.setHarvestLevel("pickaxe", 2);
        // 结构方块自带亮度（约 light 9），鲸体内部不至于黑漆漆
        this.setLightLevel(0.625F);
        for (int i = 0; i < DeepSeikoCasingMeta.TEXTURE_COUNT; i++) {
            Textures.BlockIcons.setCasingTextureForId(getTextureIndex(i), TextureFactory.of(this, i));
        }
    }

    @Override
    public int getTextureIndex(int aMeta) {
        aMeta = DeepSeikoCasingMeta.canonical(aMeta);
        if (aMeta < 0 || aMeta >= DeepSeikoCasingMeta.TEXTURE_COUNT) return Textures.BlockIcons.ERROR_TEXTURE_INDEX;
        return (TEXTURE_PAGE << 7) + aMeta;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        icons = new IIcon[DeepSeikoCasingMeta.TEXTURE_COUNT];
        for (int i = 0; i < DeepSeikoCasingMeta.TEXTURE_COUNT; i++) {
            icons[i] = register.registerIcon("123technology:deepseiko/casing_" + i);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        meta = DeepSeikoCasingMeta.canonical(meta);
        return icons[meta >= 0 && meta < icons.length ? meta : 0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        for (int meta : DeepSeikoCasingMeta.ACTIVE) {
            list.add(new ItemStack(item, 1, meta));
        }
    }

    @Override
    public int damageDropped(int meta) {
        return DeepSeikoCasingMeta.canonical(meta);
    }

    @Override
    public int getDamageValue(World world, int x, int y, int z) {
        return damageDropped(world.getBlockMetadata(x, y, z));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public CreativeTabs getCreativeTabToDisplayOn() {
        return tabothtech;
    }
}
