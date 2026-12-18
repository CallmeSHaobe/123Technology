package com.newmaa.othtech.common.dimensions.structure.ross123b;

import java.util.Arrays;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

/** Actual surface block slices, with the pale planet soil and raw LCL coloured for comparison. */
public final class OutskirtsCheck {
    static final long SEED = 12322;

    static void view(String name, int x, int z, int y, int span) throws Exception {
        Arrays.fill(DistrictPreview.volume,0);
        int size = Math.min(254,span*2/3+10);
        for (int i=(x-size)>>4; i<=(x+size)>>4; i++) for (int j=(z-size)>>4; j<=(z+size)>>4; j++) {
            GateCheck.chunk(SEED,i,j);
            for (int k=0;k<256;k++) {
                int a=i*16+k/16-x+256,b=j*16+k%16-z+256;
                if(a<0 || a>=512 || b<0 || b>=512) continue;
                for(int h=25;h<256;h++) {
                    int q=k*256+h;
                    Block block=GateCheck.b[q];
                    if(block==null) continue;
                    int color=switch(block.name) {
                        case "water" -> 0x961b23;
                        case "grass" -> 0xd4d0c9;
                        case "log" -> 0x4c3932;
                        case "planks" -> 0x785244;
                        case "stained_glass" -> GateCheck.m[q]==0?0xffce78:DistrictPreview.colour(block,GateCheck.m[q]);
                        case "stained_hardened_clay" -> GateCheck.m[q]==0?0xdcd9cc:DistrictPreview.colour(block,GateCheck.m[q]);
                        default -> DistrictPreview.colour(block,GateCheck.m[q]);
                    };
                    DistrictPreview.volume[(a*512+b)*256+h]=color;
                }
            }
        }
        DistrictPreview.render(name,1440,960,-.56,.56,span,0,y,0,true);
    }

    private static void town(int cx, int cz, boolean flooded) {
        int loot = 0, stairs = 0, checks = 0;
        for (int i=(cx-80)>>4; i<=(cx+80)>>4; i++) for (int j=(cz-80)>>4; j<=(cz+80)>>4; j++) {
            GateCheck.chunk(SEED,i,j);
            for (int k=0;k<256;k++) {
                int x=i*16+k/16, z=j*16+k%16, offset=k*256;
                int u=flooded?x-cx:z-cz, v=flooded?z-cz:x-cx;
                if (flooded && Math.abs(u)<=1 && v>=-18 && v<=47) {
                    GateCheck.assertAt(GateCheck.b[offset+64]==Blocks.planks && GateCheck.b[offset+65]==null
                        && GateCheck.b[offset+66]==null,"blocked pier",x,z);
                    checks++;
                }
                if (!flooded && Math.abs(u)<=72 && v==0) {
                    int y=63;
                    while(y<80 && GateCheck.b[offset+y+1]!=null) y++;
                    Block surface=GateCheck.b[offset+y];
                    GateCheck.assertAt(surface==Blocks.stone || surface==Blocks.quartz_block,"market street",x,z);
                    checks++;
                }
                for(int h=2;h<=255;h++) {
                    Block block=GateCheck.b[offset+h];
                    if (block==null) continue;
                    GateCheck.assertAt(block!=Blocks.redstone_block && block!=Blocks.log || flooded && block==Blocks.log
                        && Math.abs(u)==2 && v%7==0,"overlapping decoration",x,z);
                    if(block==Blocks.stone_brick_stairs) stairs++;
                    if(block==Blocks.chest) {
                        GateCheck.assertAt(h>63 && GateCheck.b[offset+h-1]==Blocks.stonebrick
                            && GateCheck.b[offset+h+1]==null,"loot placement",x,z);
                        loot++;
                    }
                }
            }
        }
        if (checks!=(flooded?198:145) || loot==0 || stairs==0) throw new AssertionError("incomplete town");
        System.out.println(cx+","+cz+": "+checks+" route columns, "+loot+" dry chests, "+stairs+" stair blocks");
    }

    public static void main(String[] args) throws Exception {
        if (args.length==5) {
            view(args[0],Integer.parseInt(args[1]),Integer.parseInt(args[2]),Integer.parseInt(args[3]),Integer.parseInt(args[4]));
            return;
        }
        if (args.length!=0) throw new IllegalArgumentException("name centerX centerZ centerY span");
        town(4808,-1880,false);
        town(5288,-1816,true);
        GateCheck.chunk(SEED,4785>>4,-1617>>4);
        Block[] bones=GateCheck.b.clone();
        byte[] meta=GateCheck.m.clone();
        if (Arrays.stream(bones).noneMatch(block->block==Blocks.quartz_block)) throw new AssertionError("missing ribs");
        GateCheck.chunk(0,4785>>4,-1617>>4);
        GateCheck.chunk(SEED,4785>>4,-1617>>4);
        if(!Arrays.equals(bones,GateCheck.b) || !Arrays.equals(meta,GateCheck.m)) throw new AssertionError("seed leak");
        view("outside-after",4864,-1792,86,356);
        view("flooded",5288,-1816,80,235);
        view("bones",4785,-1617,66,118);
        view("hills-after",3380,-572,102,308);
    }
}
