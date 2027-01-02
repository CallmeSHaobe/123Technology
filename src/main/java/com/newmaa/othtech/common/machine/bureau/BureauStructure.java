package com.newmaa.othtech.common.machine.bureau;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.defer;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.isAir;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlockUnlocalizedName;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;
import static gregtech.api.enums.Mods.Chisel;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.structurelib.StructureLibAPI;
import com.gtnewhorizon.structurelib.structure.AutoPlaceEnvironment;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.newmaa.othtech.common.machine.OTEEnvironmentalBureau;
import com.newmaa.othtech.utils.ShapeLoader;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.HatchElement;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.metatileentity.implementations.MTEHatchMuffler;
import gregtech.api.metatileentity.implementations.MTEHatchOutput;
import gregtech.api.metatileentity.implementations.MTEHatchOutputBus;
import gregtech.api.util.GTUtility;
import gregtech.common.blocks.ItemMachines;

/** The 23 x 12 x 13 building has one extra row for the vent. The floor, service wall and roof are mandatory. */
public final class BureauStructure {

    public static final String MAIN = "main";
    public static final String PORCH = "porch";
    public static final int X = 11;
    public static final int Y = 11;
    public static final int Z = 4;

    private BureauStructure() {}

    public static int casingIndex() {
        return GTUtility.getCasingTextureIndex(GregTechAPI.sBlockCasings1, 1);
    }

    public static IStructureDefinition<OTEEnvironmentalBureau> definition() {
        return Definition.INSTANCE;
    }

    private static final class Definition {

        private static final int REVERSE_STAIRS = 1;
        private static final IStructureElement<OTEEnvironmentalBureau> BRICK = new SafePlacement(
            ofBlock(Blocks.stonebrick, 0));
        private static final IStructureElement<OTEEnvironmentalBureau> LIQUID = hatch(
            HatchElement.OutputHatch,
            MTEHatchOutput.class,
            3);
        private static final IStructureDefinition<OTEEnvironmentalBureau> INSTANCE = StructureDefinition
            .<OTEEnvironmentalBureau>builder()
            // Register first so StructureLib's default air element cannot clear occupied positions in creative.
            .addElement('-', new SafePlacement(isAir()))
            .addShape(
                MAIN,
                ShapeLoader
                    .loadCompressed("/assets/123technology/structures/ote/OTEEnvironmentalBureau_shapeMain.shape.gz"))
            .addShape(
                PORCH,
                ShapeLoader
                    .loadCompressed("/assets/123technology/structures/ote/OTEEnvironmentalBureau_shapePorch.shape.gz"))
            .addElement('A', new SafePlacement(ofBlock(Blocks.stone, 0)))
            .addElement('B', BRICK)
            .addElement('C', administrativeCasing())
            .addElement('E', new SafePlacement(ofBlock(Blocks.planks, 1)))
            .addElement('F', placedBlock(Blocks.stone_brick_stairs, 0))
            .addElement('I', placedBlock(Blocks.stone_brick_stairs, 4))
            .addElement('J', new SafePlacement(ofBlock(Blocks.stained_glass, 9)))
            .addElement('K', placedBlock(Blocks.leaves, 4))
            .addElement('N', placedBlock(Blocks.stone_brick_stairs, REVERSE_STAIRS))
            .addElement('R', new SafePlacement(ofBlock(Blocks.wool, 14)))
            .addElement('S', new SafePlacement(ofBlock(Blocks.glowstone, 0)))
            .addElement('V', placedBlock(Blocks.stone_slab, 5))
            .addElement('W', placedBlock(Blocks.stone_slab, 13))
            .addElement('a', chiselTrim("marble", 5, Blocks.wool, 0))
            .addElement('b', chiselTrim("stonebricksmooth", 4, Blocks.stonebrick, 0))
            .addElement('c', chiselTrim("spruce_planks", 3, Blocks.planks, 1))
            .addElement('d', chiselTrim("glass", 2, Blocks.glass, 0))
            .addElement('e', chiselTrim("marble", 9, Blocks.wool, 0))
            .addElement('P', hatch(HatchElement.Energy, MTEHatchEnergy.class, 1))
            .addElement('O', hatch(HatchElement.OutputBus, MTEHatchOutputBus.class, 2))
            .addElement('L', LIQUID)
            .addElement('T', ofChain(BRICK, LIQUID))
            .addElement('M', hatch(HatchElement.Muffler, MTEHatchMuffler.class, 4))
            .build();
    }

    /** The controller and structure scan both read the floor cell directly under the controller. */
    public static int casingTier(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        return casingTier(block == GregTechAPI.sBlockCasings1, block == Blocks.stone, world.getBlockMetadata(x, y, z));
    }

    static int casingTier(boolean machineCasing, boolean oldFloor, int meta) {
        if (oldFloor && meta == 0) return BureauDistrict.MIN_TIER;
        return machineCasing && BureauDistrict.validTier(meta) ? meta : 0;
    }

    static int placementTier(int count) {
        return Math.max(BureauDistrict.MIN_TIER, Math.min(BureauDistrict.MAX_TIER, count));
    }

    private static IStructureElement<OTEEnvironmentalBureau> administrativeCasing() {
        // Only an empty cell uses the requested tier. A legal floor stays in place across repeated builds.
        return new SafePlacement(
            defer(
                (bureau, trigger) -> ofBlock(
                    GregTechAPI.sBlockCasings1,
                    placementTier(trigger == null ? 1 : trigger.stackSize)))) {

            @Override
            public boolean check(OTEEnvironmentalBureau bureau, World world, int x, int y, int z) {
                int tier = casingTier(world, x, y, z);
                if (tier == 0) return false;
                bureau.setCasingTier(tier);
                return true;
            }

            @Override
            public boolean couldBeValid(OTEEnvironmentalBureau bureau, World world, int x, int y, int z,
                ItemStack trigger) {
                return casingTier(world, x, y, z) != 0;
            }
        };
    }

    /** Called after checkPiece(MAIN) has populated the lists through the position-specific hatch adders. */
    public static boolean hasRequiredHatches(OTEEnvironmentalBureau bureau) {
        return bureau.mEnergyHatches.size() == 1 && bureau.mOutputBusses.size() == 1
            && bureau.mMufflerHatches.size() == 1
            && bureau.mOutputHatches.size() >= 2
            && bureau.mOutputHatches.size() <= 3;
    }

    private static boolean allowed(IMetaTileEntity tile, Class<? extends MTEHatch> type) {
        // Exact classes exclude ME, void and other specialized variants inherited from the ordinary GT ports.
        return tile != null && tile.getClass() == type
            && (type == MTEHatchOutput.class || ((MTEHatch) tile).mTier == 1);
    }

    private static IStructureElement<OTEEnvironmentalBureau> hatch(HatchElement kind, Class<? extends MTEHatch> type,
        int hint) {
        IStructureElement<OTEEnvironmentalBureau> element = buildHatchAdder(OTEEnvironmentalBureau.class).anyOf(kind)
            .hatchItemFilterAnd(bureau -> stack -> allowed(ItemMachines.getMetaTileEntity(stack), type))
            .casingIndex(casingIndex())
            .hint(hint)
            .exclusive()
            .build();
        return new SafePlacement(element) {

            @Override
            public boolean couldBeValid(OTEEnvironmentalBureau bureau, World world, int x, int y, int z,
                ItemStack trigger) {
                TileEntity tile = world.getTileEntity(x, y, z);
                if (!(tile instanceof IGregTechTileEntity gt) || !allowed(gt.getMetaTileEntity(), type)) return false;
                return kind != HatchElement.Muffler || gt.getFrontFacing() == ForgeDirection.UP;
            }

            @Override
            public boolean check(OTEEnvironmentalBureau bureau, World world, int x, int y, int z) {
                return couldBeValid(bureau, world, x, y, z, null) && element.check(bureau, world, x, y, z);
            }

            @Override
            void afterPlacement(OTEEnvironmentalBureau bureau, World world, int x, int y, int z) {
                if (world.getTileEntity(x, y, z) instanceof IGregTechTileEntity gt
                    && allowed(gt.getMetaTileEntity(), type)) {
                    gt.setFrontFacing(
                        kind == HatchElement.Muffler ? ForgeDirection.UP
                            : bureau.getExtendedFacing()
                                .getRelativeBackInWorld());
                }
            }
        };
    }

    /** Resolve each optional facade block lazily, including when individual Chisel features are disabled. */
    private static IStructureElement<OTEEnvironmentalBureau> chiselTrim(String name, int meta, Block fallback,
        int fallbackMeta) {
        return new SafePlacement(ofBlockUnlocalizedName(Chisel.ID, name, meta, ofBlock(fallback, fallbackMeta)));
    }

    /** Slab items retain the stone variant. Orientation, upper half and persistent leaves are world flags. */
    private static IStructureElement<OTEEnvironmentalBureau> placedBlock(Block block, int flags) {
        int itemDamage = block == Blocks.stone_slab ? flags & 7 : 0;
        return new SafePlacement(ofBlock(block, itemDamage)) {

            private int metadata(OTEEnvironmentalBureau bureau) {
                if (block != Blocks.stone_brick_stairs) return flags;
                ForgeDirection back = bureau.getExtendedFacing()
                    .getRelativeBackInWorld();
                // Bit 0 swaps east/west and north/south for the opposite roof slope. Bit 2 inverts the stair.
                return flags ^ switch (back) {
                    case EAST -> 0;
                    case WEST -> 1;
                    case SOUTH -> 2;
                    case NORTH -> 3;
                    default -> throw new IllegalStateException("Bureau stairs require horizontal alignment");
                };
            }

            @Override
            public boolean check(OTEEnvironmentalBureau bureau, World world, int x, int y, int z) {
                return world.getBlock(x, y, z) == block && world.getBlockMetadata(x, y, z) == metadata(bureau);
            }

            @Override
            public boolean couldBeValid(OTEEnvironmentalBureau bureau, World world, int x, int y, int z,
                ItemStack trigger) {
                return check(bureau, world, x, y, z);
            }

            @Override
            public boolean spawnHint(OTEEnvironmentalBureau bureau, World world, int x, int y, int z,
                ItemStack trigger) {
                StructureLibAPI.hintParticle(world, x, y, z, block, metadata(bureau));
                return true;
            }

            @Override
            public PlaceResult survivalPlaceBlock(OTEEnvironmentalBureau bureau, World world, int x, int y, int z,
                ItemStack trigger, AutoPlaceEnvironment env) {
                // ItemSlab tries to merge the slab one block above StructureLib's UP click, even on empty targets.
                if (block == Blocks.stone_slab && world.getBlock(x, y, z) == Blocks.air
                    && world.getBlock(x, y + 1, z) == block
                    && (world.getBlockMetadata(x, y + 1, z) & 7) == itemDamage) return PlaceResult.REJECT;
                return super.survivalPlaceBlock(bureau, world, x, y, z, trigger, env);
            }

            @Override
            void afterPlacement(OTEEnvironmentalBureau bureau, World world, int x, int y, int z) {
                if (world.getBlock(x, y, z) == block) world.setBlockMetadataWithNotify(x, y, z, metadata(bureau), 2);
            }
        };
    }

    /** Delegate item consumption and hints to GT/StructureLib. Only edit cells newly filled by this placement. */
    private static class SafePlacement implements IStructureElement<OTEEnvironmentalBureau> {

        private final IStructureElement<OTEEnvironmentalBureau> delegate;

        SafePlacement(IStructureElement<OTEEnvironmentalBureau> delegate) {
            this.delegate = delegate;
        }

        @Override
        public boolean check(OTEEnvironmentalBureau bureau, World world, int x, int y, int z) {
            return delegate.check(bureau, world, x, y, z);
        }

        @Override
        public boolean couldBeValid(OTEEnvironmentalBureau bureau, World world, int x, int y, int z,
            ItemStack trigger) {
            return delegate.couldBeValid(bureau, world, x, y, z, trigger);
        }

        @Override
        public boolean spawnHint(OTEEnvironmentalBureau bureau, World world, int x, int y, int z, ItemStack trigger) {
            return delegate.spawnHint(bureau, world, x, y, z, trigger);
        }

        @Override
        public List<String> getDescription(OTEEnvironmentalBureau bureau) {
            return delegate.getDescription(bureau);
        }

        @Override
        public BlocksToPlace getBlocksToPlace(OTEEnvironmentalBureau bureau, World world, int x, int y, int z,
            ItemStack trigger, AutoPlaceEnvironment env) {
            return delegate.getBlocksToPlace(bureau, world, x, y, z, trigger, env);
        }

        @Override
        public boolean placeBlock(OTEEnvironmentalBureau bureau, World world, int x, int y, int z, ItemStack trigger) {
            if (world.getBlock(x, y, z) != Blocks.air) return couldBeValid(bureau, world, x, y, z, trigger);
            if (!delegate.placeBlock(bureau, world, x, y, z, trigger)) return false;
            afterPlacement(bureau, world, x, y, z);
            return true;
        }

        @Override
        public PlaceResult survivalPlaceBlock(OTEEnvironmentalBureau bureau, World world, int x, int y, int z,
            ItemStack trigger, AutoPlaceEnvironment env) {
            if (world.getBlock(x, y, z) != Blocks.air) {
                return couldBeValid(bureau, world, x, y, z, trigger) ? PlaceResult.SKIP : PlaceResult.REJECT;
            }
            PlaceResult result = delegate.survivalPlaceBlock(bureau, world, x, y, z, trigger, env);
            if (result == PlaceResult.ACCEPT || result == PlaceResult.ACCEPT_STOP) {
                afterPlacement(bureau, world, x, y, z);
            }
            return result;
        }

        void afterPlacement(OTEEnvironmentalBureau bureau, World world, int x, int y, int z) {}
    }
}
