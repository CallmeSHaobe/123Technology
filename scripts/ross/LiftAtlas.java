package com.newmaa.othtech.common.dimensions.structure.ross123b;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.PrintWriter;
import java.util.Arrays;
import javax.imageio.ImageIO;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

/** Check the actual stamped socket and surface chunks, not just the position formula. */
public final class LiftAtlas {
    private static final File DIR = new File("build/ross-preview");
    private static final Block[] surface = new Block[65536], vault = new Block[65536];
    private static final byte[] data = new byte[65536];

    static void verify(long seed, TokyoLift lift) {
        for (int cx = (lift.x - 20) >> 4; cx <= (lift.x + 20) >> 4; cx++) {
            for (int cz = (lift.z - 20) >> 4; cz <= (lift.z + 20) >> 4; cz++) {
                Arrays.fill(surface, null);
                Arrays.fill(data, (byte) 0);
                RossCity.stamp(surface, data, cx, cz, seed, DistrictPreview.terrain);
                Arrays.fill(data, (byte) 0);
                RossGeoFront.stamp(vault, data, cx, cz, seed);
                for (int i = 0; i < 256; i++) {
                    int x = cx * 16 + i / 16, z = cz * 16 + i % 16, base = i * 256;
                    int r = lift.radius(x, z);
                    if (r > 20) continue;
                    int roof = RossTerrain.geoFront(seed, x, z).roof;
                    if (surface[base + 80] == null || roof <= lift.top || lift.bottom < 62)
                        throw new AssertionError("bad lift bounds " + x + "," + z);
                    if (r == 0 && surface[base + 80] != Blocks.stained_hardened_clay)
                        throw new AssertionError("missing centre " + x + "," + z);
                    if (r == 20 && vault[base + roof] != Blocks.iron_block && vault[base + roof] != Blocks.glowstone)
                        throw new AssertionError("missing rim " + x + "," + z);
                    for (int y = lift.bottom; y < roof; y++) if (vault[base + y] != null)
                        throw new AssertionError("occupied " + x + "," + y + "," + z);
                    for (int y = 83; y < 256; y++) if (surface[base + y] != null)
                        throw new AssertionError("surface blocked " + x + "," + y + "," + z);
                }
            }
        }
    }

    static void drawCity(long seed, BufferedImage map) {
        for (int cx = -128; cx < 128; cx++) for (int cz = -128; cz < 128; cz++) {
            if (!RossTerrain.downtown(cx * 16, cz * 16)) continue;
            Arrays.fill(surface, null);
            Arrays.fill(data, (byte) 0);
            RossCity.stamp(surface, data, cx, cz, seed, DistrictPreview.terrain);
            com.newmaa.othtech.common.dimensions.geofront.NorthPassage.stamp(surface, data, cx, cz, false);
            NorthGate.stamp(surface, data, cx, cz);
            for (int i = 0; i < 256; i += 2) {
                if ((i & 16) != 0) continue;
                int y = 255;
                while (y > 80 && surface[i * 256 + y] == null) y--;
                Block b = surface[i * 256 + y];
                int color = y > 175 ? 0xd8e6e1 : y > 130 ? 0x8bb2ba : y > 91 ? 0x537988
                    : b == Blocks.stone ? 0x0d202f : b == Blocks.water ? 0x00c9ed : 0x243e51;
                map.setRGB(1088 + cx * 8 + i / 32, 1144 + cz * 8 + i % 16 / 2, color);
            }
        }
    }

    static void atlas(long seed, boolean draw) throws Exception {
        BufferedImage map = new BufferedImage(2176, 2288, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = map.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0x091420));
        g.fillRect(0, 0, 2176, 2288);
        if (draw) drawCity(seed, map);
        int count = 0, blocks = 0;
        try (PrintWriter out = new PrintWriter(new File(DIR, "lifts-" + seed + ".csv"), "UTF-8")) {
            out.println("seed,block_x,block_z,lot,surface_x,surface_y,surface_z,vault_x,vault_z,top_y,bottom_y,height,half_width,rotated,style");
            for (int bz = -16; bz < 16; bz++) for (int bx = -16; bx < 16; bx++) {
                if (RossTerrain.downtown(bx * 128, bz * 128)) blocks++;
                TokyoLift lift = TokyoLift.at(seed, bx * 128, bz * 128);
                if (lift == null) continue;
                verify(seed, lift);
                count++;
                int x = lift.x, z = lift.z;
                out.printf("%d,%d,%d,%d,%d,80,%d,%d,%d,%d,%d,%d,20,%b,%d%n", seed,bx,bz,lift.lot,x,z,x,z,
                    lift.top,lift.bottom,lift.top-lift.bottom+1,lift.rotated,lift.style);
                g.setColor(new Color(0x07121c));
                g.fillRect(1076+x/2,1132+z/2,25,25);
                g.setColor(new Color(0xff7958));
                g.fillRect(1078+x/2,1134+z/2,21,21);
                g.setColor(new Color(0xffdf9e));
                g.fillRect(1085+x/2,1141+z/2,7,7);
            }
        }
        if (count < 1) throw new AssertionError("no lifts");
        System.out.printf("seed %d: %d city blocks / %d chunks, %d paired sockets checked%n",seed,blocks,blocks*64,count);
        if (draw) {
            g.setStroke(new BasicStroke(3));
            g.setColor(new Color(0x62f4ef));
            g.drawOval(64,120,2048,2048);
            g.setColor(new Color(0xf8ce70));
            g.drawRect(960,1016,256,256);
            g.setFont(new Font("SansSerif",Font.BOLD,40));
            g.setColor(Color.WHITE);
            g.drawString("ROSS 123b     /     TOKYO-3     +     GEOFRONT",64,72);
            g.drawString("NORTH   ↑",1870,72);
            g.setFont(new Font("Monospaced",Font.BOLD,29));
            g.setColor(new Color(0xff7958));
            g.drawString(count+"   LIFT RESERVES",64,2240);
            g.setColor(new Color(0x62f4ef));
            g.drawString("VAULT   R 2048",560,2240);
            g.setColor(new Color(0xf8ce70));
            g.drawString("PILOT   512 x 512",1040,2240);
            g.setColor(Color.WHITE);
            g.drawString("SEED   "+seed,1750,2240);
            ImageIO.write(map,"png",new File(DIR,"lift-atlas.png"));
        }
        g.dispose();
    }

    public static void main(String[] args) throws Exception {
        if (args.length > 0) {
            atlas(Long.parseLong(args[0]), true);
            return;
        }
        atlas(12322L,true);
        atlas(-1683058322091823832L,false);
        atlas(20261215L,false);
    }
}
