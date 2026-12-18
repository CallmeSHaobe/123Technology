package com.newmaa.othtech.common.dimensions.dogma;

import java.util.Arrays;
import java.util.BitSet;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import com.newmaa.othtech.common.blocks.fluids.RossFluids;
import com.newmaa.othtech.common.dimensions.geofront.NervMachineSite;
import com.newmaa.othtech.common.dimensions.structure.ross123b.DistrictPreview;

public class DogmaCheck {
    static final Block[] blocks = new Block[65536];
    static final byte[] meta = new byte[65536];
    static final int[] view = DistrictPreview.volume;
    static final BitSet stairs = new BitSet(), bars = new BitSet(), reached = new BitSet();
    static final BitSet glass = new BitSet(), lcl = new BitSet();
    static final int DEPTH=DistrictPreview.DEPTH, STRIDE=DEPTH*256, CHUNKS=37*51, HEIGHT=248;
    static final int[] AXIS={-416,-256,-96};
    static final Block[] original = new Block[CHUNKS*256*HEIGHT];
    static final byte[] damage = new byte[original.length];
    static int pos(int x, int y, int z) { return ((x+480)*DEPTH+z+416)*256+y; }

    static void generate(boolean reverse) {
        int racks = 0, sockets = 0, processors = 0, lab = 0, pumps=0, doors = 0, chairs = 0, pixels=0;
        for (int n=0; n<CHUNKS; n++) {
            int slot = reverse ? CHUNKS-1-n : n;
            int cx=slot/51-30, cz=slot%51-26;
            Arrays.fill(blocks, Blocks.stone);
            Arrays.fill(meta, (byte)0);
            CommandFloor.stamp(blocks,meta,cx,cz);
            CentralDogmaPassage.hub(blocks,cx,cz);
            CentralDogmaPassage.stamp(blocks,meta,cx,cz,true);
            for(int i=0;i<256;i++) {
                int x=cx*16+i/16,z=cz*16+i%16;
                int dx=(x+480)%160-64;
                boolean bay=x<=-33 && dx<64 && z>=208 && z<=399;
                boolean shaft=x>=-141 && x<=-51 && z>=120 && z<=184;
                boolean riser=(x+32)*(x+32)+(z-104)*(z-104)<=36;
                boolean institute=x>=-256 && x<=63 && z>=16 && z<=191;
                boolean tank=x>=-186 && x<=15 && z>=18 && z<=119;
                boolean approach=x>=-171 && x<=-88 && z>=20 && z<=119;
                boolean dome=x>=-256 && x<=63 && z<=-33;
                boolean gate=x>=-155 && x<=-37 && z>=-32 && z<20;
                boolean plant=x>=-192 && x<=-1 && z>=-160 && z<=-65;
                boolean tunnel=(Math.abs(x+152)<=3 || Math.abs(x+40)<=3) && z>=-64 && z<=-33;
                if(blocks[i*256+2]!=Blocks.stone) throw new AssertionError("base");
                for(int y=3;y<=250;y++) {
                    int k=i*256+y,p=pos(x,y,z);
                    Block b=blocks[k];
                    boolean research=institute && y>=80 && y<=123 || tank && y>=52 && y<=79 || approach && y>=36 && y<=51;
                    boolean terminal=dome && y>=12 && y<=131 || gate && y<=92 || (plant || tunnel) && y<12;
                    if(!terminal && !research && (y<34 || !shaft && !riser && y<(bay?64:128)) && b!=Blocks.stone)
                        throw new AssertionError("deep rock "+x+","+y+","+z);
                    if(plant && y==12 && b!=Blocks.stonebrick) throw new AssertionError("pump roof");
                    if(b==RossFluids.BlockLCL) {
                        if(!dome || y<23 || y>24 || meta[k]!=0) throw new AssertionError("LCL outside basin");
                        lcl.set(p);
                    }
                    if(!bay && z>=208 && y<192 && b!=Blocks.stone) throw new AssertionError("bay separation");
                    if(!research && x<=-169 && y<=187 && z>=72 && z<=157 && b!=Blocks.stone) throw new AssertionError("old wing");
                    if(bay && y>=64) {
                        boolean water=dx>=-48 && dx<=47 && z>=232 && z<=375 && y>=68 && y<=127;
                        if((b==Blocks.water)!=water || y<=67 && b!=Blocks.stonebrick)
                            throw new AssertionError("basin "+x+","+y+","+z);
                        if(dx>=-32 && dx<=31 && z>=288 && z<=335 && y>=128 && y<=163 && b!=null)
                            throw new AssertionError("clearance "+x+","+y+","+z);
                    }
                    if ((z==15 || z==192) && Math.abs(x+224)<=22 && y>=222 && y<=244) {
                        if(Boolean.getBoolean("preview.chisel") ? b==null || !b.name.equals("antiBlock") : b!=Blocks.wool)
                            throw new AssertionError("screen "+x+","+y+","+z);
                        pixels++;
                    }
                    if(Math.abs(x+224)<=3 && (x+224)%3==0 && (z==146 && y==232 || z==155 && y==229 || z==164 && y==226)) {
                        if(b!=Blocks.stone_brick_stairs || meta[k]!=3) throw new AssertionError("chair");
                        chairs++;
                    }
                    if((research || terminal) && !shaft && b==Blocks.stone_brick_stairs && meta[k]!=2)
                        throw new AssertionError("research stair facing "+x+","+y+","+z);
                    if (b==Blocks.iron_block) {
                        var site=NervMachineSite.at(12323,x,y,z);
                        if (y!=221 || z!=(x==-224?116:100) || (x!=-240 && x!=-224 && x!=-208) || meta[k]!=0
                            || site==null || site.kind!=NervMachineSite.Kind.RACK)
                            throw new AssertionError("rack");
                        racks++;
                    }
                    if (b==Blocks.stained_hardened_clay && meta[k]==NervMachineSite.PAD_META) {
                        var site=NervMachineSite.at(12323,x,y,z);
                        if (site==null || site.kind==NervMachineSite.Kind.RACK || blocks[k-1]==null)
                            throw new AssertionError("missing site "+x+","+y+","+z);
                        if (plant && y==6) {
                            if(site.kind==NervMachineSite.Kind.BUFFER) throw new AssertionError("pump socket");
                            pumps++;
                        } else if (!bay) {
                            if (x<7 || x>89 || z<56 || z>104 || y!=132 && y!=180 || site.kind==NervMachineSite.Kind.BUFFER)
                                throw new AssertionError("lab socket "+x+","+y+","+z);
                            lab++;
                        } else if (site.kind!=NervMachineSite.Kind.BUFFER) {
                            if (dx < -61 || dx > 60 || dx >= -58 && dx <= 57 || y<132 || y>180 || (y-132)%8!=0)
                                throw new AssertionError("gallery socket "+x+","+y+","+z);
                            processors++;
                        } else {
                            if (dx!=10 || y!=180 || z!=266) throw new AssertionError("battery socket "+x+","+y+","+z);
                            for (int j:new int[]{k-4096,k,k+4096}) {
                                if (blocks[j+1]!=Blocks.stained_glass || meta[j+1]!=9) throw new AssertionError("readout");
                                if (j==k) continue;
                                if (Boolean.getBoolean("preview.chisel") ? blocks[j]==null || !blocks[j].name.equals("laboratoryblock") || meta[j]!=15
                                    : blocks[j]!=Blocks.stained_hardened_clay || meta[j]!=7) throw new AssertionError("console flank");
                            }
                            sockets++;
                        }
                    }
                    if (b==Blocks.wooden_door) {
                        if(y==220 && meta[k]==1 && blocks[k+1]==b && meta[k+1]==8 && blocks[k-1]!=null) doors++;
                        b=null; // Walk graph assumes players open manual doors.
                    }
                    if (x==-120 && z==18 && y==239 && b!=Blocks.lapis_block) throw new AssertionError("pad");
                    int rgb=b==null?0:b==Blocks.wool || b.name.equals("antiBlock")?switch(b==Blocks.wool?meta[k]:15-meta[k]) {
                        case 14 -> 0xe22a23; case 10 -> 0x7737b4; case 5 -> 0x70f784;
                        case 15 -> 0x010101; case 7 -> 0x565656; case 12 -> 0x774011;
                        case 9 -> 0x00aacc; case 4 -> 0xffff00;
                        case 3 -> 0x55eeee; case 2 -> 0xf477df; default -> throw new AssertionError();
                    }:b==Blocks.stained_hardened_clay && meta[k]==5?0x72e275:
                        b==Blocks.stone_brick_stairs?0x8596a3:DistrictPreview.colour(b,meta[k]);
                    int addr=(slot*256+i)*HEIGHT+y-3;
                    if(reverse && (original[addr]!=blocks[k] || damage[addr]!=meta[k])) throw new AssertionError("order");
                    original[addr]=blocks[k];
                    damage[addr]=meta[k];
                    view[p]=rgb;
                    if(b==Blocks.glass) glass.set(p);
                    stairs.set(p,b==Blocks.stone_brick_stairs);
                    bars.set(p,b==Blocks.iron_bars || b==Blocks.water || b==RossFluids.BlockLCL);
                }
            }
        }
        if(racks!=3 || doors!=3 || sockets!=3 || processors!=252 || lab!=144 || pumps!=180)
            throw new AssertionError("racks="+racks+" doors="+doors+" sockets="+sockets+" processors="+processors+" lab="+lab+" pumps="+pumps);
        if(chairs!=9 || pixels!=2070) throw new AssertionError("command hall");
    }

    static void check(int x,int y,int z) {
        if(!reached.get(pos(x,y,z))) throw new AssertionError("unreachable: "+x+","+y+","+z);
    }

    static void sight(int axis, double eye, double start, int offset, double target, double end) {
        int samples=(int)Math.ceil(Math.abs(end-start)*20);
        for(int step=0;step<samples;step++) {
            double t=(double)step/samples, z=start+(end-start)*t;
            int y=(int)(eye+(target-eye)*t);
            int p=pos(axis+(int)Math.floor(.5+offset*t),y,(int)Math.floor(z));
            if(view[p]!=0 && !glass.get(p)) throw new AssertionError("blocked sight: "+y+","+z);
        }
    }

    static void signage(int bay) {
        int axis=AXIS[bay], low=bay==0?221:249;
        var emblem=new java.util.zip.CRC32();
        for(int y=169;y>=136;y--) for(int dx=29;dx>=-30;dx--) {
            int rgb=view[pos(axis+dx,y,389)];
            if(rgb!=0xe22a23 && rgb!=0xe0e5e6 && rgb!=0xe1ded1) throw new AssertionError("gate backing");
            emblem.update(rgb==0xe22a23?1:0);
            sight(axis,133.62,low+.5,dx,y+.5,389);
            sight(axis,181.62,277.5,dx,y+.5,389);
        }
        if(emblem.getValue()!=0x666e8c01L) throw new AssertionError("emblem orientation");
        int colour=new int[]{0xffff00,0xf477df,0xe22a23}[bay];
        String digit=new String[]{"75557","26227","71747"}[bay];
        for(int[] panel:new int[][]{{-44,388,139,2},{41,388,139,2},{-8,205,133,1},{8,205,133,1},
                {-8,205,181,1},{8,205,181,1}}) {
            int s=panel[3];
            for(int y=0;y<5*s;y++) for(int x=0;x<7*s;x++) {
                int bits=(("75557".charAt(y/s)-'0')<<4) | (digit.charAt(y/s)-'0');
                int expected=(bits & (64 >> (x/s)))==0?0x010101:colour;
                if(view[pos(axis+panel[0]+4*s-1-x,panel[2]+5*s-1-y,panel[1])]!=expected)
                    throw new AssertionError("panel "+bay);
                if(s==2) sight(axis,133.62,low+.5,panel[0]+4*s-1-x,panel[2]+5*s-.5-y,panel[1]);
            }
        }
        for(int x:new int[]{-43,42}) if((view[pos(axis+x,135,389)]==0xe22a23)!=(bay==2))
            throw new AssertionError("transport arrow");
        if(glass.get(pos(axis,133,223))!=(bay==0)) throw new AssertionError("seal");
        sight(axis,181.62,265.5,0,132.01,249.5);
        sight(axis,181.62,277.5,0,128.01,312.5);
        sight(axis,181.62,277.5,0,153.5,312.5);
        sight(axis,133.62,low+.5,0,128.01,312.5);
        sight(axis,133.62,low+.5,0,153.5,312.5);
    }

    static int walk(int startPos) {
        return walk(startPos,0);
    }

    static int walk(int startPos,int blockedSide) {
        return walk(startPos,blockedSide,false);
    }

    static int walk(int startPos,int blockedSide,boolean isolateResearch) {
        reached.clear();
        int[] q=new int[300000], offsets={256,-256,STRIDE,-STRIDE};
        q[0]=startPos;
        int size=1;
        reached.set(q[0]);
        for(int i=0;i<size;i++) for(int d:offsets) {
            int p=q[i],r=p+d;
            if(isolateResearch && (r>>8)%DEPTH>=120+416) continue;
            // Isolate one stair tower at its landing entrances on every floor.
            if(blockedSide!=0 && (r>>8)%DEPTH==146+416 && Math.abs(r/STRIDE-480+96-38*blockedSide)<=4) continue;
            if(blockedSide!=0 && (r>>8)%DEPTH==416-48 && Math.abs(r/STRIDE-480+96-56*blockedSide)<=3 && (r&255)<12) continue;
            if(view[r]!=0) r++;
            else if(view[r-1]==0) r--;
            if(reached.get(r) || view[r]!=0 || view[r+1]!=0 || view[r-1]==0 || bars.get(r-1)) continue;
            if(r!=p+d && !stairs.get(p-1) && !stairs.get(r-1)) continue;
            if(r>p+d && view[p+2]!=0 || r<p+d && view[r+2]!=0) continue;
            reached.set(r);
            q[size++]=r;
        }
        return size;
    }

    static void laboratory() {
        for(int y:new int[]{132,180}) {
            for(int x=-66;x<=13;x++) check(x,y,152);
            check(-14,y,104);
            for(int z=100;z<=108;z++) for(int h=y;h<=y+8;h++)
                if(!glass.get(pos(-15,h,z))) throw new AssertionError("open riser");
            for(int z=56;z<=104;z+=16) for(int axis=8;axis<=88;axis+=16) for(int x=axis-1;x<=axis+1;x++) {
                if(NervMachineSite.at(12323,x,y,z)==null) throw new AssertionError("missing bench");
                check(x,y,z-1);
                check(x,y,z+1);
            }
            for(int x:new int[]{9,101}) for(int z:new int[]{119,152,185}) check(x,y,z);
            // From the low airlock see the headrest; from the gallery see into the bucket.
            int start=y==132?3:13, end=y==132?62:60, target=y==132?173:160;
            for(int x=start;x<end;x++) {
                int h=(int)(y+1.62+(target-y-1.62)*(x-start)/(end-start));
                int p=pos(x,h,152);
                if(view[p]!=0 && !glass.get(p)) throw new AssertionError("test seat sight "+x+","+h);
            }
        }
        for(int z:new int[]{132,172}) check(55,132,z);
        check(55,129,152);
        if(!glass.get(pos(14,181,152)) || view[pos(60,160,152)]==0 || view[pos(62,173,152)]!=0xae392a)
            throw new AssertionError("lab window or seat");
    }

    static void flight(int x,int z,int high,int low) {
        for(int i=0;i<high-low;i++) for(int dx=-2;dx<=2;dx++) {
            check(x+dx,high-i,z-i);
            if(!stairs.get(pos(x+dx,high-1-i,z-i))) throw new AssertionError("missing tread");
        }
    }

    static void research() {
        for(int x:new int[]{-234,-196,-158}) check(x,96,76);
        for(int x:new int[]{-160,-16}) for(int z=89;z<=187;z++) check(x,96,z);
        for(int x=-160;x<=-16;x++) {
            check(x,96,187);
            check(x,96,89);
        }
        for(int x=-160;x<=-123;x++) check(x,96,152);
        for(int x=-69;x<=55;x++) check(x,96,152);
        check(-96,96,64);
        if(!glass.get(pos(-96,95,64)) || view[pos(-96,75,64)]!=0xae392a) throw new AssertionError("tank lid");
        for(int y=76;y<=94;y++) if(view[pos(-96,y,64)]!=0) throw new AssertionError("light well");
        for(int z=93;z<=123;z++) check(-96,72,z);
        sight(-96,73.62,94.5,0,71.5,69.5);
        sight(-234,97.62,84.5,0,107,57.5);
        for(int y:new int[]{72,56}) {
            check(-96,y,95);
            check(-96,y,33);
            if(!glass.get(pos(-96,y+1,92))) throw new AssertionError("tank window");
            if(reached.get(pos(-96,y,64))) throw new AssertionError("tank breach");
        }
        check(-99,40,81);
        check(-93,40,53);
        check(-96,40,21);
        check(-96,40,20);
        // Disable all main shaft connections. Neither branch may borrow a shaft flight.
        for(int start:new int[]{pos(-96,96,64),pos(-96,40,21)}) {
            walk(start,0,true);
            check(-96,96,64);
            flight(-8,96,96,72);
            check(8,72,64);
            for(int x:new int[]{-142,-50}) flight(x,72,72,56);
            check(-96,56,95);
            flight(-168,56,56,40);
            check(-96,40,21);
            check(-96,40,119);
        }
        for(int start:new int[]{pos(-234,96,76),pos(55,96,152),pos(8,72,64),pos(-96,56,95),pos(-96,40,21)}) {
            walk(start);
            check(-120,240,18);
            check(-60,240,32);
        }
    }

    static void terminal() {
        int[] neighbours={-1,-256,256,-STRIDE,STRIDE};
        if(lcl.cardinality()<110000) throw new AssertionError("missing sea");
        for(int p=lcl.nextSetBit(0);p>=0;p=lcl.nextSetBit(p+1)) {
            for(int d:neighbours) if(view[p+d]==0 || bars.get(p+d) && !lcl.get(p+d)) throw new AssertionError("sea leak "+p);
        }
        for(int z=-255;z<=21;z++) check(-96,40,z);
        for(int z=-32;z<=-21;z++) for(int x=-99;x<=-93;x++) for(int y=40;y<46;y++)
            if(view[pos(x,y,z)]!=0) throw new AssertionError("gate clearance");
        for(int side:new int[]{-1,1}) {
            for(int d=5;d<=9;d++) if(!bars.get(pos(-96+side*d,40,-32))) throw new AssertionError("unprotected gate");
            for(int z=-255;z<=-33;z++) {
                if(z>=-163 && z<=-157) continue;
                int rail=-96+(z<=-236?15:5)*side;
                for(int y=40;y<=41;y++) if(view[pos(rail,y,z)]==0) throw new AssertionError("bridge edge "+z);
            }
            for(int d=0;d<=116;d++) check(-96+side*d,40,-160);
            for(int z=-300;z<=-145;z++) check(-96+116*side,40,z);
            flight(-96+side*56,4,40,6);
            sight(-96,41.62,-207.5,side*42,94,-267);
        }
        for(int y=25;y<=120;y++) if(view[pos(-96,y,-276)]!=0xae392a) throw new AssertionError("cross spine "+y);
        for(int x=-139;x<=-53;x++) if(view[pos(x,94,-276)]!=0xae392a) throw new AssertionError("crossbar");
        sight(-96,41.62,-207.5,0,120,-270);
        sight(-96,41.62,-207.5,0,28,-266);
        for(int x=-168;x<=-24;x+=16) for(int z=-152;z<=-72;z+=16) for(int dx=-1;dx<=1;dx++) {
            if(NervMachineSite.at(12323,x+dx,6,z)==null) throw new AssertionError("missing pump");
            check(x+dx,6,z-1);
            check(x+dx,6,z+1);
        }
        for(int side:new int[]{-1,1}) {
            walk(pos(-96,6,-157),side);
            check(-96-side*56,6,-48);
            check(-120,240,18);
            check(-60,240,32);
        }
        for(int start:new int[]{pos(-96,40,-255),pos(-212,40,-300),pos(20,40,-300)}) {
            walk(start);
            check(-120,240,18);
            check(-60,240,32);
        }
    }

    public static void main(String[] args) throws Exception {
        generate(false);
        generate(true);
        int size=walk(pos(-76,240,32));
        check(-120,240,18);
        check(-60,240,32);
        check(-176,240,32);
        for(int x:new int[]{-199,-249}) check(x,232,104);
        for(int x:new int[]{-254,-194}) check(x,220,98);
        for(int x:new int[]{-240,-224,-208}) {
            int z=x==-224?112:96;
            for(int dz=-8;dz<=3;dz++) check(x,220,z+dz);
            int colour=x==-240?0x70f784:x==-224?0x55eeee:0xf477df;
            if(view[pos(x,219,z-9)]!=colour || view[pos(-224+(x+224)/8,231,143)]!=colour)
                throw new AssertionError("MAGI identity band "+x);
        }
        for(int d:new int[]{-1,1}) {
            int start=d<0?65:143;
            check(-217,232,start+d*5);
            check(-217,229,start+d*14);
            check(-217,226,start+d*23);
        }
        check(-165,232,152);
        check(-224,220,82);
        check(-224,220,126);
        for(int side:new int[]{-1,1}) {
            for(int y:new int[]{232,196,180,132,96,72,40}) {
                check(-96+side*27,y,152);
                if(!bars.get(pos(-96+side*23,y,152))) throw new AssertionError("shaft rail");
            }
            for(int[] mid:new int[][]{{214,126},{188,136},{156,120},{114,126},{84,132},{56,128}}) check(-96+side*38,mid[0],mid[1]);
        }
        for(int y:new int[]{132,180}) {
            for(int x=-416;x<=-96;x++) check(x,y,200);
            for(int z=181;z<=200;z++) check(-96,y,z);
        }
        for(int bay=0;bay<3;bay++) {
            int axis=AXIS[bay];
            signage(bay);
            check(axis+10,180,267);
            for(int side:new int[]{-1,1}) {
                int edge=side<0?axis-1:axis;
                if ((view[pos(edge+side*6,134,225)]!=0)!=(bay==0)
                    || (view[pos(edge+side*41,150,284)]!=0)!=(bay==1)
                    || (view[pos(edge+side*39,158,339)]!=0)!=(bay==2)) throw new AssertionError("bay equipment "+bay);
            }
            for(int dx=-48;dx<48;dx++) for(int z=232;z<=375;z++) for(int y=68;y<=127;y++) {
                int p=pos(axis+dx,y,z);
                if(view[p-1]==0 || view[p-256]==0 || view[p+256]==0 || view[p-STRIDE]==0 || view[p+STRIDE]==0)
                    throw new AssertionError("pool leak");
            }
            if(reached.get(pos(axis,132,249))!=(bay!=0)) throw new AssertionError("bridge access");
            for(int z=200;z<=(bay==0?222:250);z++) check(axis,132,z);
            for(int z=200;z<=221;z++) check(axis,180,z);
            for(int z=265;z<=277;z++) check(axis,180,z);
            for(int dx=-58;dx<=57;dx++) {
                check(axis+dx,180,218);
                for(int z=269;z<=273;z++) {
                    check(axis+dx,180,z);
                    for(int y=182;y<=184;y++) if(view[pos(axis+dx,y,z)]!=0)
                        throw new AssertionError("overhead obstruction");
                }
            }
            for(int z:new int[]{264,278}) if(!glass.get(pos(axis,181,z))) throw new AssertionError("observation window");
            if(view[pos(axis,180,223)]!=0 || view[pos(axis,180,222)]==0) throw new AssertionError("north landing");
            for(int x:new int[]{axis-58,axis+57}) for(int y=132;y<=180;y+=8) {
                for(int z=218;z<=391;z++) check(x,y,z);
                int count=0;
                for(int d=1;d<=3;d++) for(int z=218;z<=391;z++) {
                    int machine=x+(x<axis?-d:d);
                    if(NervMachineSite.at(12323,machine,y,z)==null) continue;
                    check(machine,y,z-1);
                    check(machine,y,z+1);
                    count++;
                }
                if(count!=6) throw new AssertionError("gallery count "+x+","+y+": "+count);
            }
        }
        laboratory();
        terminal();
        research();
        for(int side:new int[]{-1,1}) {
            walk(pos(-96,40,121),side);
            check(-120,240,18);
            check(-60,240,32);
        }
        for(int start:new int[]{pos(55,129,152),pos(101,180,185),pos(89,132,55),pos(89,180,55)}) {
            walk(start);
            check(-120,240,18);
            check(-60,240,32);
        }
        for(int x:new int[]{-240,-224,-208}) {
            walk(pos(x,220,x==-224?115:99));
            check(-120,240,18);
            check(-60,240,32);
        }
        for(int axis:AXIS) {
            for(int x:new int[]{axis-58,axis+57}) for(int y=132;y<=180;y+=8) {
                walk(pos(x,y,391));
                check(-120,240,18);
                check(-60,240,32);
            }
            for(int start:new int[]{pos(axis,132,axis==-416?221:249),pos(axis,180,265),pos(axis,180,277),pos(axis+10,180,267)}) {
                walk(start);
                check(-120,240,18);
                check(-60,240,32);
            }
        }
        System.out.println("CD-01 through TD-03: "+CHUNKS+" chunks, "+size+" walkable; "+lcl.cardinality()+" LCL sources, 3 MAGI, 3 IV buffers, 576 IV machines, gate, dome, sea, cross, plant and return routes passed");
        // Look through the observation glazing only after collision checks.
        for(int p=glass.nextSetBit(0);p>=0;p=glass.nextSetBit(p+1)) view[p]=0;
        render("td-sea",.001,-.16,1.88,-95.5,41.62,-138.5);
        render("td-cross",.001,-.31,2.55,-95.5,41.62,-207.5);
        render("td-gate",.001,-.57,2.55,-95.5,41.62,-2.5);
        render("td-pumps",.001,.025,2.2,-95.5,7.62,-68.5);
        render("td-dome",.59,.10,2.05,-197.5,63.5,-149.5);
        render("td-gehirn",.001,-.14,1.86,-212.5,97.62,152.5);
        render("td-culture",.001,-.32,2.02,-233.5,97.62,84.5);
        render("td-lid",.001,1.56,2.7,-95.5,118,64.5);
        render("td-window",.001,.23,2.2,-95.5,73.62,93.5);
        render("td-tank",.001,-.12,2.18,-95.5,57.62,95.5);
        render("cd-lab",Math.PI/2-.001,.35,2.25,13.5,181.62,152.5);
        render("cd-seat",Math.PI/2-.001,-.44,2.32,3.5,133.62,152.5);
        render("cd-workshop",Math.PI/2+.25,-.13,2.1,49.5,133.62,60.5);
        render("cd-bay",Math.PI-.001,-.24,2.05,-255.5,133.62,249.5);
        render("cd-00",Math.PI-.001,-.18,1.55,-415.5,133.62,221.5);
        render("cd-02",Math.PI-.001,-.18,1.55,-95.5,133.62,249.5);
        render("cd-emblem",Math.PI-.001,-.025,1.48,-256,151,312);
        render("cd-gallery",Math.PI-.001,.56,2.05,-255.5,181.62,277.5);
        render("cd-bridge",.001,1.14,1.88,-255.5,181.62,265.5);
        render("cd-crossing",Math.PI-.001,.10,2.35,-255.5,181.62,221.5);
        render("cd-suspended",Math.PI-.001,-.195,2.15,-255.5,164,214);
        render("cd-tube",Math.PI/2-.001,.015,1.75,-308.5,181.62,271.5);
        render("cd-shaft",Math.PI/2-.01,.58,1.7,-120,204,152);
        render("cd-south",Math.PI-.001,.23,1.42,-224,239,132);
        render("cd-north",-.65,.39,1.65,-202,243,69);
        render("cd-magi",.001,.50,1.94,-223.5,244,136);
        render("cd-door",Math.PI-.001,.01,1.8,-239.5,221.62,83);
    }

    static void render(String name,double yaw,double pitch,double span,double x,double y,double z) throws Exception {
        DistrictPreview.render(name,1440,810,yaw,pitch,span,x+224,y,z+160,false);
    }
}
