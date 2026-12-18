package com.newmaa.othtech.common.dimensions.structure.ross123b;

import java.util.Arrays;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import com.newmaa.othtech.common.dimensions.geofront.NorthPassage;

/** Probe the final slices, including the priority north passage, without a live world. */
public final class VaultCheck {
    private static final Block[] blocks = new Block[65536];
    private static final byte[] data = new byte[65536];
    private static long seed;
    private static int cx, cz;
    private static boolean upper;

    static void load(int x, int z) {
        if (cx == x >> 4 && cz == z >> 4) return;
        cx = x >> 4;
        cz = z >> 4;
        Arrays.fill(data, (byte)0);
        if (upper) {
            Arrays.fill(blocks, null);
            RossCity.stamp(blocks, data, cx, cz, seed, DistrictPreview.terrain);
        } else {
            RossGeoFront.stamp(blocks, data, cx, cz, seed);
            NorthPassage.stamp(blocks, data, cx, cz, true);
        }
    }

    static Block at(int x, int y, int z) {
        load(x,z);
        return blocks[((x&15)*16+(z&15))*256+y];
    }

    static void check(boolean ok, String name, int x, int y, int z) {
        if (!ok) throw new AssertionError(seed+" "+name+" at "+x+","+y+","+z+": "+at(x,y,z));
    }

    static void walk(int x,int y,int z) {
        Block floor=at(x,y,z);
        check(floor!=null && floor!=Blocks.water && at(x,y+1,z)==null && at(x,y+2,z)==null,"walk",x,y,z);
    }

    static void road(int x,int z,int endX,int endZ) {
        int dx=Integer.signum(endX-x), dz=Integer.signum(endZ-z);
        for (;;) {
            walk(x,16,z);
            if (x==endX && z==endZ) return;
            x+=dx;
            z+=dz;
        }
    }

    static void launch() {
        for (boolean surface : new boolean[]{true,false}) {
            upper=surface;
            cx=Integer.MIN_VALUE;
            for (int x=408; x<=448; x++) for (int z=408; z<=448; z++) {
                int a=Math.abs(x-428), b=Math.abs(z-428);
                if (surface) {
                    check(at(x,48,z)==Blocks.stonebrick && at(x,80,z)!=null,"lid",x,80,z);
                    for (int y=81;y<=255;y++) check(at(x,y,z)==null,"blocked shutter",x,y,z);
                    if (a==19 && b==0) for(int y=49;y<80;y++) check(at(x,y,z)==Blocks.ladder,"ladder",x,y,z);
                } else {
                    check(at(x,224,z)!=null && at(x,255,z)==Blocks.bedrock,"lock",x,224,z);
                    if (a<=12 && b<=12) for(int y=48;y<210;y++) check(at(x,y,z)==null,"shaft",x,y,z);
                    if (a==14 && b==0) for(int y=17;y<224;y++) check(at(x,y,z)!=null,"rail",x,y,z);
                    if (a==0 && b==20) check(at(x,190,z)==Blocks.stained_hardened_clay,"number",x,190,z);
                    if (a==16 && b==0) for(int y=48;y<224;y+=24) check(at(x,y,z)==Blocks.stonebrick,"catwalk",x,y,z);
                }
            }
        }
    }

    static void network() {
        road(-220,-220,220,-220);
        road(-220,-220,-220,220);
        road(-220,220,18,220);
        road(18,220,18,365);
        road(18,365,428,365);
        road(365,365,365,18);
        road(365,18,220,18);
        road(220,18,220,-220);
        road(428,365,428,428);
        road(365,365,365,428);
        road(365,428,405,428);
        road(405,428,405,432);
        road(405,432,428,432);
        road(428,428,428,453);
        road(428,453,453,453);
        road(453,453,453,432);
        road(428,428,428,432);
        road(428,432,453,432);
        road(0,137,0,220);
        road(0,-220,0,-193);
        road(-220,0,-244,0);
        for (int x=-245;x>=-430;x--) walk(x,RossTerrain.jettyY(x),0);
        road(-120,220,-120,390);
        road(-64,220,-64,244);
        road(-220,-128,-242,-128);
        road(220,-128,242,-128);
        road(220,-64,396,-64);
        road(396,-64,405,-64);
        road(405,-64,405,-2);
        road(405,-2,400,-2);
        for(int z=-98;z<=1624;z++) {
            int y=VaultWorks.track(z);
            check(at(392,y+1,z)==Blocks.iron_block && Math.abs(y-VaultWorks.track(z-1))<=1,"monorail",392,y+1,z);
        }
        for(int stop : new int[]{-64,1570}) {
            int y=VaultWorks.track(stop);
            for(int z=stop-29;z<=stop+30;z++) walk(400,y,z);
            for(int h=1;h<=y-16;h++) {
                int z=stop+30+h;
                check(at(400,y-h+1,z)==Blocks.stone_brick_stairs && at(400,y-h+3,z)==null,"stairs",400,y-h+1,z);
            }
            walk(400,16,stop+31+y-16);
        }
    }

    static void details() {
        check(at(-244,22,-165)==Blocks.stained_hardened_clay,"turret",-244,22,-165);
        check(at(242,21,-154)==null,"breach",242,21,-154);
        check(at(5,19,211)==Blocks.glass && at(4,23,211)!=null,"checkpoint",5,19,211);
        check(at(-102,28,388)==Blocks.iron_block,"transformer",-102,28,388);
        check(at(-112,39,568)==null && at(-128,39,568)==Blocks.iron_bars,"snapped cable",-112,39,568);
        for(int z=400;z<=688;z++) check(at(-118,13,z)==Blocks.stained_hardened_clay,"duct",-118,13,z);
        int lit=0,dark=0;
        for(int x=-1016;x<=1032;x+=256) for(int z=-1016;z<=1032;z+=256) {
            if(x==8) continue;
            int y=RossTerrain.geoFront(seed,x+6,z+6).roof-2;
            if(at(x+6,y,z+6)==Blocks.glowstone) lit++;
            else if(at(x+6,y,z+6)==Blocks.stonebrick) dark++;
        }
        if(lit==0 || dark==0 || lit+dark!=72) throw new AssertionError("daylight");
        System.out.println(seed+": E-01, walking loop, two stations, power, perimeter and "+lit+" lit / "+dark+" dark lamps passed");
    }

    static void view(String name,int x0,int z0,int low,int high,int span,double pitch) throws Exception {
        Arrays.fill(DistrictPreview.volume,0);
        int offset=74-low;
        for(int x=x0-160;x<x0+160;x++) for(int z=z0-160;z<z0+160;z++) {
            if (name.equals("e01") && (Math.abs(x-x0)>21 || Math.abs(z-z0)>21)) continue;
            if (name.equals("shaft") && (Math.abs(x-x0)>21 || z>z0+3 || z<z0-21)) continue;
            load(x,z);
            int index=((x&15)*16+(z&15))*256;
            int base=((x-x0+256)*512+z-z0+256)*256;
            for(int y=low;y<=high;y++) {
                Block block=blocks[index+y];
                if(block==Blocks.stained_glass && data[index+y]==4 && blocks[index+y+1]==Blocks.glowstone)
                    block=Blocks.glowstone;
                if(block!=null) DistrictPreview.volume[base+y+offset]=DistrictPreview.colour(block,data[index+y]);
            }
        }
        boolean tower=name.equals("e01") || name.equals("shaft");
        DistrictPreview.render(name,tower?640:1120,tower?1400:760,name.equals("shaft")?-.15:-.55,pitch,span,0,offset+(low+high)/2,0,true);
    }

    public static void main(String[] args) throws Exception {
        for(long s:new long[]{12322L,0L,-1683058322091823832L,20261215L}) {
            seed=s;
            launch();
            network();
            details();
        }
        seed=12322L;
        cx=Integer.MIN_VALUE;
        view("east-station",392,-54,8,59,145,.48);
        view("grid-yard",-120,406,8,50,142,.62);
        view("freight",-40,216,12,38,162,.65);
        view("e01",428,428,48,228,98,.18);
        view("shaft",428,428,12,192,98,.26);
        for(int x=-504;x<=520;x+=256) {
            if(x==8 || at(x+6,RossTerrain.geoFront(seed,x+6,14).roof-2,14)!=Blocks.glowstone) continue;
            view("sun",x,8,216,249,77,-1.15);
            break;
        }
        view("battery",-242,-144,10,36,78,.65);
    }
}
