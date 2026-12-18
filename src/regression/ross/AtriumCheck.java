package com.newmaa.othtech.common.dimensions.structure.ross123b;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import com.newmaa.othtech.common.dimensions.geofront.NervMachineSite;
import com.newmaa.othtech.common.dimensions.geofront.NorthPassage;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

/** Inspect generated GeoFront columns, including both ends of the B1 approach. */
public final class AtriumCheck {
    private static final Block[] blocks = new Block[65536];
    private static final byte[] meta = new byte[65536];

    private static void expect(int index, int x, int y, int z, Block block) {
        if (blocks[index+y] != block) throw new AssertionError(x + "," + y + "," + z);
    }

    private static void checkSites() {
        int workshops=0, galleries=0, lab=0, pumps=0, racks=0, buffers=0;
        var kinds=EnumSet.noneOf(NervMachineSite.Kind.class);
        for (int cx=-30;cx<=6;cx++) for (int cz=-26;cz<=24;cz++) {
            if (!NervMachineSite.inChunk(12322,cx,cz).isEmpty()) throw new AssertionError("surface");
            for (int dim:new int[]{12323,12324}) {
                var sites=NervMachineSite.inChunk(dim,cx,cz);
                if (sites.size()>6) throw new AssertionError("crowded chunk "+cx+","+cz);
                for (var site:sites) {
                    if (site.dimension!=dim || site.x>>4!=cx || site.z>>4!=cz
                        || NervMachineSite.at(dim,site.x,site.y,site.z)!=site) throw new AssertionError("duplicate or misplaced site");
                    kinds.add(site.kind);
                    switch (site.kind) {
                        case RACK -> racks++;
                        case BUFFER -> buffers++;
                        default -> {
                            if (dim==12324) workshops++;
                            else if (site.y==6) pumps++;
                            else if (site.z<192) lab++;
                            else galleries++;
                        }
                    }
                }
            }
        }
        if (workshops!=72 || galleries!=252 || lab!=144 || pumps!=180 || racks!=3 || buffers!=3 || kinds.size()!=26)
            throw new AssertionError(workshops+"/"+galleries+"/"+lab+"/"+pumps+"/"+racks+"/"+buffers+" "+kinds);
    }

    private static void checkAtrium(long seed) {
        int path = 0, sockets = 0;
        var open = new HashSet<Integer>();
        for (int cx = -6; cx <= 5; cx++) for (int cz = -4; cz <= 2; cz++) {
            Arrays.fill(blocks, null);
            Arrays.fill(meta, (byte) 0);
            RossGeoFront.stamp(blocks, meta, cx, cz, seed);
            NorthPassage.stamp(blocks, meta, cx, cz, true);
            for (int i = 0; i < 256; i++) {
                int x = cx*16+i/16, z = cz*16+i%16, p = i*256;
                if (x == 0 && z >= -64 && z <= 32 || z == 32 && x < 0 && x >= -76) {
                    int y = x <= -48 ? 11 : x <= -32 ? 16-(-32-x)/3 : 16;
                    if (blocks[p+y] == null) throw new AssertionError("missing floor");
                    if (z >= -40 && x > -48 && meta[p+y] != 10) throw new AssertionError("guide " + x + "," + z);
                    expect(p,x,y+1,z,null);
                    expect(p,x,y+2,z,null);
                    path++;
                }
                if (Math.abs(x) <= 9 && z >= -28 && z <= 29 || Math.abs(x) == 24 && z == -6)
                    for (int y = 17; y <= 24; y++) expect(p,x,y,z,null);
                if (x == 0 && z == -64) expect(p,x,16,z,Blocks.lapis_block);
                if (x == 0 && z == 14) expect(p,x,88,z,Blocks.stone_slab);
                if (x == 10 && z == 0) expect(p,x,39,z,Blocks.stone_slab);
                if (x == 37 && z == 0) expect(p,x,29,z,Blocks.stonebrick);
                if (blocks[p+16]!=null && blocks[p+17]==null && blocks[p+18]==null) open.add(x*256+z);
                if (blocks[p+17]==Blocks.stained_hardened_clay && meta[p+17]==NervMachineSite.PAD_META) {
                    var site=NervMachineSite.at(12324,x,17,z);
                    if (site==null || Math.abs(x)==59 && z==-36
                        && site.kind!=(x<0?NervMachineSite.Kind.BENDER:NervMachineSite.Kind.WIREMILL))
                        throw new AssertionError("workshop socket "+x+","+z);
                    if (Boolean.getBoolean("preview.chisel") && (x%8==0 || z%8==0)) {
                        if (blocks[p+16]==null || !blocks[p+16].name.equals("factoryblock") || meta[p+16]!=6)
                            throw new AssertionError("workshop deck "+x+","+z);
                    } else expect(p,x,16,z,Blocks.stonebrick);
                    sockets++;
                }
                if (Math.abs(x)>=55 && Math.abs(x)<=84 && z>=-59 && z<=-20 && (Math.abs(x)==55 || (z-1)%12==0)) {
                    expect(p,x,16,z,Blocks.stained_hardened_clay);
                    if (meta[p+16]!=4) throw new AssertionError("maintenance line");
                }
            }
        }
        if (path!=173 || sockets!=72) throw new AssertionError(path+"/"+sockets);
        // Flood the level floor from the emergency landing with all machines occupied.
        var queue = new ArrayDeque<Integer>();
        var reached = new HashSet<Integer>();
        queue.add(-64);
        int[] directions={-256,256,-1,1};
        while (!queue.isEmpty()) {
            int p=queue.remove();
            if (!open.remove(p)) continue;
            reached.add(p);
            for (int d:directions) queue.add(p+d);
        }
        for (int centre:new int[]{-83,-71,-59,59,71,83}) for (int z=-60;z<=-24;z+=12)
            for (int x=centre-1;x<=centre+1;x++) {
                if (NervMachineSite.at(12324,x,17,z)==null || !reached.contains(x*256+z+1) || !reached.contains(x*256+z-1))
                    throw new AssertionError(seed+" workshop access "+x+","+z);
            }
    }

    public static void main(String[] args) {
        checkSites();
        for (long seed:new long[]{12322,0,-1683058322091823832L,20261215}) checkAtrium(seed);
        System.out.println("Atrium: 4 seeds, 173 route columns, offices, 72 IV workstations and all 654 GT sites passed");
    }
}
