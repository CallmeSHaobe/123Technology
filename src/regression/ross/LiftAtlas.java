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
        boolean protectedArea = false;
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
                    if (RossTerrain.cisternRadius(x,z) <= RossTerrain.RING_EDGE) protectedArea = true;
                    int roof = RossTerrain.geoFront(seed, x, z).roof;
                    if (surface[base + 80] == null || roof <= lift.top || lift.bottom < 62)
                        throw new AssertionError("bad lift bounds " + x + "," + z);
                    if (r == 0 && surface[base + 80] != Blocks.stained_hardened_clay)
                        throw new AssertionError("missing centre " + x + "," + z);
                    if (r == 20 && vault[base + roof] != Blocks.iron_block && vault[base + roof] != Blocks.glowstone)
                        throw new AssertionError("missing rim " + x + "," + z);
                    if (lift.state != TokyoLift.State.RESERVED) verifyTower(lift, x, z, base, roof);
                    else for (int y = lift.bottom; y < roof; y++) if (vault[base + y] != null)
                        throw new AssertionError("occupied " + x + "," + y + "," + z);
                    int a = Math.abs(lift.rotated ? z-lift.z : x-lift.x);
                    int b = Math.abs(lift.rotated ? x-lift.x : z-lift.z);
                    int exposed = a<=13 && b<=16 && a+b<=25 ? lift.exposed : 0;
                    if (exposed>0 && surface[base+80+exposed]!=Blocks.stonebrick)
                        throw new AssertionError("missing surface roof " + x + "," + z);
                    for (int y = Math.max(83,81+exposed); y < 256; y++) if (surface[base + y] != null)
                        throw new AssertionError("surface blocked " + x + "," + y + "," + z);
                }
            }
        }
        if (protectedArea != (lift.state == TokyoLift.State.RESERVED)) throw new AssertionError("wrong installation at " + lift.x + "," + lift.z);
        if (lift.state == TokyoLift.State.FALLEN) {
            int floor=RossTerrain.geoFront(seed,lift.x,lift.z).floor;
            Arrays.fill(data,(byte)0);
            RossGeoFront.stamp(vault,data,lift.x>>4,lift.z>>4,seed);
            int base=((lift.x&15)*16+(lift.z&15))*256;
            if (vault[base+floor]!=Blocks.cobblestone)
                throw new AssertionError("missing wreck");
        }
    }

    // Probe former 48-grid centres outside paired shutters, including negative chunks.
    static void verifyUnpaired(long seed) {
        for (int x=-1512; x<=1512; x+=48) for (int z=-1512; z<=1512; z+=48) {
            if (Math.hypot(x,z)>1540 || Math.max(Math.abs(x),Math.abs(z))<264 || (z<0 && Math.abs(x)<48)) continue;
            TokyoLift lift=TokyoLift.at(seed,x,z);
            if (lift!=null && lift.radius(x,z)<=TokyoLift.HALF) continue;
            var shaft = EvaLaunch.site(seed, x, z);
            if (shaft != null && shaft.owns(x,z)) continue;
            RossGeoFront.stamp(vault,data,x>>4,z>>4,seed);
            int base=((x&15)*16+(z&15))*256;
            int roof=RossTerrain.geoFront(seed,x,z).roof;
            int dx=Math.floorMod(x+120,256)-128, dz=Math.floorMod(z+120,256)-128;
            boolean fixture=x-dx!=8 && dx*dx+dz*dz<=441;
            for (int y=62; y<roof; y++) if (vault[base+y]!=null && !(fixture && y>=roof-3))
                throw new AssertionError("unpaired tower " + x + "," + y + "," + z);
        }
    }

    static void verifyTower(TokyoLift lift, int x, int z, int base, int roof) {
        int a = Math.abs(lift.rotated ? z-lift.z : x-lift.x);
        int b = Math.abs(lift.rotated ? x-lift.x : z-lift.z);
        boolean body = a<=13 && b<=16 && a+b<=25;
        boolean post = a>=13 && a<=16 && b>=8 && b<=11 || a<=1 && b<=1;
        int across=lift.rotated ? x-lift.x : lift.z-z;
        boolean sign=lift.hasSign() && (lift.rotated ? z-lift.z : x-lift.x)==16 && across>=-16 && across<16;
        boolean fallen=lift.state==TokyoLift.State.FALLEN, broken=lift.state==TokyoLift.State.BROKEN;
        for (int y=lift.bottom-1; y<roof; y++) {
            Block actual = vault[base+y];
            int d = lift.top-y;
            if (fallen && d>=0) {
                if (d>14 && actual!=null || d==0 && post && actual==null) throw new AssertionError("bad empty cradle");
                continue;
            }
            if (broken && y<lift.bottom+32 && d>1) {
                if (y<lift.bottom && actual!=null || a==0 && b==0 && y<lift.bottom+14 && actual!=null)
                    throw new AssertionError("broken floor not cut");
                continue;
            }
            if (sign && d>=6 && d<35) {
                boolean red=NervHeadquarters.emblemAt(across+16,d-6);
                if (actual!=(red?Blocks.stained_hardened_clay:Blocks.quartz_block) || data[base+y]!=(red?14:0))
                    throw new AssertionError("bad sign pixel");
                continue;
            }
            boolean clear = y<lift.bottom || (d<0 ? !post : a>16 || b>18 || a+b>27);
            boolean solid = d<0 ? post : body && y>=lift.bottom && (d==0 || d%5==4 || y==lift.bottom
                || a==13 || b==16 || a+b==25);
            if (clear && actual!=null || solid && actual==null)
                throw new AssertionError("tower section " + x + "," + y + "," + z);
        }
        if (fallen) return;
        if (!broken && a==0 && b==0 && vault[base+lift.bottom]!=Blocks.glowstone)
            throw new AssertionError("missing belly lights");
        if (a==13 && b==2 && vault[base+lift.top-2]!=Blocks.stained_glass)
            throw new AssertionError("wrong facade orientation");
    }

    static void pilot() throws Exception {
        long seed = 12322L;
        TokyoLift lift = TokyoLift.at(seed,-284,-212);
        if (lift==null || lift.state!=TokyoLift.State.STORED || lift.x!=-284 || lift.z!=-212 || lift.bottom!=105 || lift.top!=234)
            throw new AssertionError("pilot anchor");
        verify(seed,lift);
        TokyoLift other=TokyoLift.at(0L,-284,-212);
        if (other==null || other.rotated || other.state!=TokyoLift.State.STORED) throw new AssertionError("unrotated pilot");
        verify(0L,other);
        BufferedImage section = new BufferedImage(640,1280,BufferedImage.TYPE_INT_RGB);
        Graphics2D g = section.createGraphics();
        g.setColor(new Color(0x152332)); g.fillRect(0,0,640,1280);
        for (boolean above : new boolean[]{true,false}) {
            Arrays.fill(DistrictPreview.volume,0);
            for (int cx=-23;cx<=-13;cx++) for (int cz=-19;cz<=-9;cz++) {
                Arrays.fill(data,(byte)0);
                if (above) {
                    Arrays.fill(surface,null);
                    RossCity.stamp(surface,data,cx,cz,seed,DistrictPreview.terrain);
                } else RossGeoFront.stamp(vault,data,cx,cz,seed);
                for (int i=0;i<256;i++) {
                    int x=cx*16+i/16-lift.x, z=cz*16+i%16-lift.z;
                    for (int y=74;y<256;y++) {
                        int p=i*256+y;
                        Block block=(above?surface:vault)[p];
                        if (block==null) continue;
                        int rgb=DistrictPreview.colour(block,data[p]);
                        DistrictPreview.volume[((x+256)*512+z+256)*256+y]=rgb;
                        if (!above && x==0 && y>=96) {
                            g.setColor(new Color(rgb)); g.fillRect((z+40)*8,(255-y)*8,8,8);
                        }
                    }
                }
            }
            if (above) DistrictPreview.render("lift-surface",900,900,.00001,1.57079,64,0,80,0,true);
            else DistrictPreview.render("lift-vault",900,1280,-.57,-.48,110,0,170,0,true);
        }
        g.dispose();
        ImageIO.write(section,"png",new File(DIR,"lift-section.png"));
        System.out.println("Pilot 12322: paired surface, vault and section passed");
    }

    static void reservoir() throws Exception {
        int wet=0, dry=0, pixels=0;
        BufferedImage view=new BufferedImage(1920,1440,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=view.createGraphics();
        g.setColor(new Color(0x142733));
        g.fillRect(0,0,1920,1440);
        for (int cx=-15;cx<25;cx++) for (int cz=-15;cz<25;cz++) {
            Arrays.fill(data,(byte)0);
            RossGeoFront.stamp(vault,data,cx,cz,12322L);
            for (int i=0;i<256;i++) {
                int x=cx*16+i/16, z=cz*16+i%16, p=i*256;
                boolean inside=x>=40 && x<344 && z>=40 && z<344;
                boolean hq=x>=-192 && x<192 && z>=-192 && z<192;
                int top=hq ? 207-Math.max(RossTerrain.cornerDistance(x),RossTerrain.cornerDistance(z)) : 32;
                if (hq && vault[p+top]==Blocks.redstone_block) {
                    if (x<0 || x<RossTerrain.cornerDistance(z)) throw new AssertionError("emblem outside east face");
                    pixels++;
                }
                if (inside) {
                    if (vault[p+1]!=Blocks.bedrock || vault[p+2]==null) throw new AssertionError("sump");
                    if (hq) {
                        dry++;
                        if (vault[p+15]==Blocks.water || vault[p+16]==null) throw new AssertionError("flooded HQ");
                    } else {
                        wet++;
                        int bed=4+RossTerrain.cisternRadius(x,z)/14;
                        if (vault[p+bed]!=Blocks.quartz_block && vault[p+bed]!=Blocks.glowstone)
                            throw new AssertionError("floor");
                        for (int y=bed+1;y<=15;y++) if (vault[p+y]!=Blocks.water) throw new AssertionError("dry step");
                        if (vault[p+16]!=null) throw new AssertionError("obstructed pool");
                    }
                }
                // Orthographic east elevation looking west: south is left. Exclude hanging towers.
                for (int y=top;y>=4;y--) {
                    Block b=vault[p+y];
                    if (b==null || b==Blocks.water) continue;
                    int rgb=DistrictPreview.colour(b,data[p+y]);
                    if (inside && !hq) rgb=b==Blocks.glowstone ? 0x64fffe : DistrictPreview.mix(rgb,0x006080,(16-y)*.072);
                    else if (hq && x<0 && -x-1>=RossTerrain.cornerDistance(z)) rgb=0x8395a3;
                    else if (hq && x<RossTerrain.cornerDistance(z)) rgb=z>0?0xadbcc6:0xc8d3d6;
                    else if (b==Blocks.glowstone || b==Blocks.stained_glass) rgb=0x58d4dc;
                    g.setColor(new Color(rgb));
                    int screenY=85+(x+240)*2-(int)(y*2.236);
                    if (hq && x==191 && inside) {
                        g.setColor(new Color(0x547982));
                        g.fillRect((399-z)*3,screenY,3,32);
                        g.setColor(new Color(rgb));
                    }
                    g.fillRect((399-z)*3,screenY,3,5);
                    break;
                }
            }
        }
        if (wet!=69312 || dry!=23104 || pixels==0) throw new AssertionError("east emblem or quadrant split");
        System.out.println("Reservoir: "+wet+" water columns, "+dry+" HQ columns");
        g.dispose();
        ImageIO.write(view,"png",new File(DIR,"reservoir.png"));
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
        verifyUnpaired(seed);
        BufferedImage map = new BufferedImage(2176, 2288, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = map.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0x091420));
        g.fillRect(0, 0, 2176, 2288);
        if (draw) drawCity(seed, map);
        int count = 0, blocks = 0, signs = 0;
        var states = new java.util.EnumMap<TokyoLift.State,Integer>(TokyoLift.State.class);
        try (PrintWriter out = new PrintWriter(new File(DIR, "lifts-" + seed + ".csv"), "UTF-8")) {
            out.println("seed,block_x,block_z,lot,surface_x,surface_y,surface_z,vault_x,vault_z,top_y,nominal_bottom_y,nominal_height,half_width,rotated,style,state,exposed,sign");
            for (int bz = -16; bz < 16; bz++) for (int bx = -16; bx < 16; bx++) {
                if (RossTerrain.downtown(bx * 128, bz * 128)) blocks++;
                TokyoLift lift = TokyoLift.at(seed, bx * 128, bz * 128);
                if (lift == null) continue;
                verify(seed, lift);
                states.merge(lift.state,1,Integer::sum);
                if (lift.hasSign()) signs++;
                count++;
                int x = lift.x, z = lift.z;
                out.printf("%d,%d,%d,%d,%d,80,%d,%d,%d,%d,%d,%d,20,%b,%d,%s,%d,%b%n", seed,bx,bz,lift.lot,x,z,x,z,
                    lift.top,lift.bottom,lift.top-lift.bottom+1,lift.rotated,lift.style,lift.state,lift.exposed,lift.hasSign());
                g.setColor(new Color(0x07121c));
                g.fillRect(1076+x/2,1132+z/2,25,25);
                g.setColor(new Color(0xff7958));
                g.fillRect(1078+x/2,1134+z/2,21,21);
                g.setColor(new Color(0xffdf9e));
                g.fillRect(1085+x/2,1141+z/2,7,7);
            }
        }
        int hanging = count - states.getOrDefault(TokyoLift.State.FALLEN,0) - states.getOrDefault(TokyoLift.State.RESERVED,0);
        System.out.printf("seed %d: %d sockets, %d hanging, %s, %d signs%n",seed,count,hanging,states,signs);
        int expected = seed==12322L ? 307 : seed==-1683058322091823832L ? 304 : seed==20261215L ? 310 : count;
        if (count < 1 || count != expected) throw new AssertionError("unexpected lift count " + count);
        int baseline = seed==12322L ? 227 : seed==-1683058322091823832L ? 222 : seed==20261215L ? 234 : 0;
        if (baseline>0 && (hanging<baseline*1.25 || hanging>baseline*1.35))
            throw new AssertionError("unexpected hanging density " + hanging);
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

    // Shift only the display volume; the city renderer clips below Y74.
    static void landscape(String name, int x0, int z0, int span) throws Exception {
        Arrays.fill(DistrictPreview.volume,0);
        int trees=0, water=0;
        for (int cx=(x0-192)>>4; cx<=(x0+192)>>4; cx++) for (int cz=(z0-192)>>4; cz<=(z0+192)>>4; cz++) {
            Arrays.fill(data,(byte)0);
            RossGeoFront.stamp(vault,data,cx,cz,12322L);
            for (int i=0;i<256;i++) {
                int x=cx*16+i/16-x0, z=cz*16+i%16-z0;
                for (int y=2;y<55;y++) {
                    int p=i*256+y;
                    Block block=vault[p];
                    if (block==null) continue;
                    if (block==Blocks.leaves) trees++;
                    if (block==Blocks.water) water++;
                    int rgb=DistrictPreview.colour(block,data[p]);
                    DistrictPreview.volume[((x+256)*512+z+256)*256+y+80]=rgb;
                }
            }
        }
        if (trees==0 || name.equals("west-lake") && water==0) throw new AssertionError("empty landscape");
        DistrictPreview.render(name,1200,720,-.65,.55,span,0,98,0,true);
    }

    public static void main(String[] args) throws Exception {
        if (args.length==1 && args[0].equals("--landscape")) {
            landscape("west-lake",-404,0,246);
            landscape("fallen",-412,-468,92);
            return;
        }
        if (args.length==1 && args[0].equals("--lifts")) {
            atlas(12322L,false);
            atlas(-1683058322091823832L,false);
            atlas(20261215L,false);
            return;
        }
        if (args.length==1 && args[0].equals("--reservoir")) {
            reservoir();
            return;
        }
        if (args.length==1 && args[0].equals("--pilot")) {
            pilot();
            return;
        }
        if (args.length > 0) {
            atlas(Long.parseLong(args[0]), true);
            return;
        }
        pilot();
        reservoir();
        atlas(12322L,true);
        atlas(-1683058322091823832L,false);
        atlas(20261215L,false);
    }
}
