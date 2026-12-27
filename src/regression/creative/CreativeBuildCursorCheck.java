package com.newmaa.othtech.common.machine.machineclass;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.newmaa.othtech.utils.ShapeLoader;

/** Run with the main compile classpath, compiled classes and resources. No world is needed. */
public final class CreativeBuildCursorCheck {

    private static final class Marker implements IStructureElement<Object> {

        @Override
        public boolean check(Object t, World w, int x, int y, int z) {
            throw new AssertionError("Unexpected structure check");
        }

        @Override
        public boolean spawnHint(Object t, World w, int x, int y, int z, ItemStack trigger) {
            throw new AssertionError("Unexpected hint");
        }

        @Override
        public boolean placeBlock(Object t, World w, int x, int y, int z, ItemStack trigger) {
            throw new AssertionError("Unexpected placement");
        }
    }

    public static void main(String[] args) {
        String[][] shape = ShapeLoader.loadCompressed(
            "/assets/123technology/structures/ote/OTEExtraLargeAntimonyFieldGenerator_shapeMain.shape.gz");
        StructureDefinition.Builder<Object> builder = StructureDefinition.<Object>builder()
            .addShape("main", shape);
        Map<Character, Marker> markers = new HashMap<>();
        for (char key : "0123456789ABCDEFGH".toCharArray()) {
            markers.put(key, new Marker());
            builder.addElement(key, markers.get(key));
        }
        IStructureElement<Object>[] piece = builder.build()
            .getStructureFor("main");
        for (ForgeDirection front : ForgeDirection.VALID_DIRECTIONS) {
            if (front.offsetY != 0) continue;
            ExtendedFacing facing = ExtendedFacing.of(front);
            CreativeBuildCursor<Object> cursor = new CreativeBuildCursor<>(piece, 40, 72, 0);
            int[] xyz = new int[3];
            int[] expected = new int[3];
            int count = 0;
            for (int c = 0; c < shape.length; c++) {
                for (int b = 0; b < shape[c].length; b++) {
                    String row = shape[c][b];
                    for (int a = 0; a < row.length(); a++) {
                        char key = row.charAt(a);
                        if (key == ' ' || key == '~') continue;
                        while (cursor.current(facing, xyz)
                            .isNavigating()) cursor.advance();
                        facing.getWorldOffset(new int[] { a - 40, b - 72, c }, expected);
                        for (int attempt = 0; attempt < 2; attempt++) {
                            if (cursor.current(facing, xyz) != markers.get(key) || !Arrays.equals(xyz, expected)) {
                                throw new AssertionError(
                                    front + " at " + count + " expected " + Arrays.toString(expected));
                            }
                        }
                        cursor.advance();
                        count++;
                    }
                }
            }
            if (count != 65_605 || !cursor.finished()) throw new AssertionError(front + " count " + count);
            System.out.println("PASS: " + front + " " + count + " positions, markers and retries");
        }
    }
}
