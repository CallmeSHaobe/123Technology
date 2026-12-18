package com.newmaa.othtech.common.dimensions.structure.ross123b;

import static java.lang.Math.*;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.PrintWriter;
import java.util.Arrays;
import javax.imageio.ImageIO;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import com.newmaa.othtech.common.dimensions.geofront.NorthPassage;

/** Probe final chunk slices, including the higher-priority G-01 stamps. */
public final class TokyoCheck {
    static long seed;
    static int cx = Integer.MIN_VALUE, cz;
    static final Block[] lower = new Block[65536];
    static final byte[] data = new byte[65536];
    static final File dir = new File("build/ross-preview");

    static Block at(int x,int y,int z) {
        if (cx != x >> 4 || cz != z >> 4) {
            cx = x >> 4;
            cz = z >> 4;
            GateCheck.chunk(seed,cx,cz);
        }
        return GateCheck.b[((x&15)*16 + (z&15))*256 + y];
    }

    static void check(boolean ok, String what, int x,int y,int z) {
        if (!ok) throw new AssertionError(seed+" "+what+" at "+x+","+y+","+z);
    }

    static void walk(int x,int y,int z) {
        check(at(x,y,z)!=null && at(x,y+1,z)==null && at(x,y+2,z)==null,"clearance",x,y,z);
    }

    static void network() {
        for (int z=-520;z<=-488;z++) walk(8,80,z);
        for (int x=-1000;x<=-975;x++) walk(x,103,1284);
        walk(1288,103,-12);
        walk(1288,80,-64);
        walk(1293,80,19);
        for (boolean ns : new boolean[]{false,true}) {
            for (int p=-2048;p<=2048;p++) {
                int y = max(ns?40:56,80-(2048-abs(p)));
                for (int t : new int[]{-14,-9}) {
                    int x = ns?t:p, z = ns?p:t;
                    check(at(x,y+1,z)==Blocks.rail && at(x,y+2,z)==null && at(x,y+3,z)==null,"metro",x,y,z);
                }
            }
            for (int r : new int[]{512,1280}) for(int sign : new int[]{-1,1}) {
                int axis = 8+sign*r;
                for (int track : new int[]{-3,3}) for (int p=8-r-track;p<=8+r+track;p++) {
                    int x = ns?axis+sign*track:p, z = ns?p:axis+sign*track;
                    boolean gap = z>1200 && x>=-999 && x<=-976 && track==3;
                    check((at(x,104,z)==Blocks.rail)!=gap,"ring",x,104,z);
                }
                boolean gate = !ns && axis==-504;
                int spacing = r==512?272:704;
                for(int centre:new int[]{8-spacing,gate?-116:-12,8+spacing}) {
                    for (int t=-52;t<=0;t++) {
                        int p=centre+t, y=min(103,80+t+52);
                        walk(ns?axis:p,y,ns?p:axis);
                    }
                    if (centre!=-12) continue;
                    for (int h=0;h<=80-(ns?56:40);h++) {
                        int p=-6+h, d=axis+5*sign;
                        walk(ns?d:p,(ns?56:40)+h,ns?p:d);
                    }
                }
            }
        }
    }

    static void shaft(TokyoFort.Site site) {
        if (site.id!=1) {
            int prev=16;
            for(int z=site.z+21;z<=site.z+33;z++) {
                Arrays.fill(data,(byte)0);
                RossGeoFront.stamp(lower,data,site.x>>4,z>>4,seed);
                int base=((site.x&15)*16+(z&15))*256;
                int y=41;
                while (y>0 && lower[base+y]==null) y--;
                check(abs(y-prev)<=1 && lower[base+y+1]==null && lower[base+y+2]==null,"south steps",site.x,y,z);
                prev=y;
            }
            check(prev==RossTerrain.geoFront(seed,site.x,site.z+33).floor,"landing",site.x,prev,site.z+33);
        }
        for(int i=(site.x-20)>>4;i<=(site.x+20)>>4;i++) for(int j=(site.z-20)>>4;j<=(site.z+20)>>4;j++) {
            Arrays.fill(data,(byte)0);
            RossGeoFront.stamp(lower,data,i,j,seed);
            NorthPassage.stamp(lower,data,i,j,true);
            for(int k=0;k<256;k++) {
                int x=i*16+k/16,z=j*16+k%16,r=max(abs(x-site.x),abs(z-site.z));
                if(r>20) continue;
                check(at(x,48,z)==Blocks.stonebrick && at(x,80,z)!=null,"surface seal",x,80,z);
                for(int y=81;y<256;y++) check(at(x,y,z)==null,"blocked lid",x,y,z);
                check(lower[k*256+224]!=null && lower[k*256+255]==Blocks.bedrock,"roof",x,224,z);
                if (r<=12) for(int y=48;y<210;y++) check(lower[k*256+y]==null,"shaft",x,y,z);
                if(r==20 && (x==site.x || z==site.z)) check(lower[k*256+17]==null,"exit",x,17,z);
            }
        }
    }

    static void civic(boolean draw) throws Exception {
        int[] counts = new int[TokyoCivic.Kind.values().length];
        try (var csv = new PrintWriter(new File(dir,"civic-"+seed+".csv"))) {
            csv.println("kind,id,entranceX,feetY,entranceZ,zone");
            for(int i=-2048;i<2048;i+=128) for(int j=-2048;j<2048;j+=128) {
                var s=TokyoCivic.at(seed,i,j);
                if(s==null) continue;
                counts[s.kind.ordinal()]++;
                int x=s.x,z=s.z;
                check(TokyoLift.at(seed,x,z)==null && TokyoFort.at(x,z,null)==null,"civic overlap",x,80,z);
                csv.printf("%s,%d,%d,81,%d,%s%n",s.kind,s.id,x,z+48,TokyoDistrict.Zone.at(x,z));
                int floors=switch(s.kind) {
                    case SCHOOL,MALL,POLICE -> 4;
                    case HOSPITAL -> 7;
                    case FIRE,BROADCAST -> 2;
                    case HALL -> 6;
                    default -> 0;
                };
                int t=switch(s.kind) {
                    case SCHOOL -> -33;
                    case HOSPITAL -> -16;
                    case MALL -> -5;
                    case HALL,FIRE,POLICE -> -18;
                    default -> 0;
                };
                int stairX=s.kind==TokyoCivic.Kind.MALL?x+23:x;
                int end=s.kind==TokyoCivic.Kind.MALL?16:t+5;
                for(int v=50;v>=end;v--) walk(x,80,z+v);
                if(stairX!=x) {
                    for(int u=x;u<=stairX;u++) walk(u,80,z+end);
                    for(int v=end;v>=t+5;v--) walk(stairX,80,z+v);
                }
                for(int n=0;n<floors;n++) {
                    boolean back=(n&1)!=0;
                    int y=80+n*6;
                    for(int step=0;step<=7;step++) {
                        int a=stairX+(back?1:-1), b=z+t+(back?4-step:step-3);
                        int h=y+min(6,step);
                        walk(a,h,b);
                        if(step>=1 && step<=6) check(at(a,h,b)==Blocks.stone_brick_stairs,"flight",a,h,b);
                    }
                    walk(stairX,y+6,z+t+(back?-3:4));
                }
                if(s.kind==TokyoCivic.Kind.SCHOOL) {
                    check(at(x-25,80,z+30)==Blocks.water && at(x-25,78,z+30)!=null,"pool",x,80,z);
                    for(int h=80;h<104;h+=6) {
                        for(int u=0;u<=10;u++) walk(x+u,h,z-25);
                        for(int v=-25;v>=-31;v--) walk(x+8,h,z+v);
                    }
                }
                if(s.kind==TokyoCivic.Kind.HOSPITAL) {
                    for(int u=-27;u<=-9;u++) for(int v=-25;v<=-7;v++) walk(x+u,122,z+v);
                }
                if(s.kind==TokyoCivic.Kind.MALL) {
                    for(int h=84;h<104;h++) check(at(x,h,z-5)==null,"atrium",x,h,z-5);
                }
                if(s.kind==TokyoCivic.Kind.BROADCAST) {
                    for(int h=93;h<=164;h++) check(at(x-6,h,z)==Blocks.ladder && at(x-7,h,z)==Blocks.iron_block,"tower ladder",x-6,h,z);
                    walk(x-5,164,z);
                }
                if (draw && s.id==1) switch(s.kind) {
                    case SCHOOL,HOSPITAL,MALL,MARKET -> view("tt-"+s.kind.name().toLowerCase(java.util.Locale.ROOT),x,z,90,188);
                    default -> {}
                }
            }
        }
        if(!Arrays.equals(counts,new int[]{4,5,6,1,2,1,6,6,14,32})) throw new AssertionError(Arrays.toString(counts));
        System.out.println(seed+" civic="+Arrays.toString(counts)+" entrances, stairs, landings and classrooms passed");
    }

    static void streets() {
        Block[] b = new Block[65536];
        int signals=0, roofs=0, vehicles=0;
        for(int i=32;i<64;i++) for(int j=-64;j< -32;j++) {
            Arrays.fill(b,null);
            TokyoStreet.stamp(new RossCity.Stamper(b,data,i,j,seed));
            for(int k=0;k<256;k++) {
                int x=i*16+k/16,z=j*16+k%16,base=k*256;
                if (min(abs(floorMod(x+56,128)-64),abs(floorMod(z+56,128)-64))<=2) {
                    for(int h=81;h<=93;h++) check(b[base+h]==null,"road centre",x,h,z);
                }
                if(b[base+88]==Blocks.redstone_block) signals++;
                if(b[base+85]==Blocks.quartz_block) roofs++;
                if(b[base+82]==Blocks.glowstone) vehicles++;
            }
        }
        if(min(signals,min(roofs,vehicles))==0) throw new AssertionError("empty streets");
    }

    static void sites(boolean draw) throws Exception {
        int[] counts = new int[TokyoFort.Kind.values().length], zones = new int[9];
        int[] colors = {0x577993,0x75899e,0x649c8c,0x9d8870,0x387b96,0x55668a,0x734b50,0x726e60,0x996541};
        BufferedImage map = new BufferedImage(1536,1536,BufferedImage.TYPE_INT_RGB);
        Graphics2D g = map.createGraphics();
        g.setColor(new Color(0x101d28)); g.fillRect(0,0,1536,1536);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.translate(768,768);
        try(var csv = new PrintWriter(new File(dir,"tokyo-"+seed+".csv"))) {
            csv.println("kind,id,x,z,zone");
            for(int x=-2048;x<2048;x+=128) for(int z=-2048;z<2048;z+=128) {
                if (!RossTerrain.downtown(x,z)) continue;
                var zone = TokyoDistrict.Zone.at(x,z);
                zones[zone.ordinal()]++;
                int i=x*3/8,j=z*3/8;
                g.setColor(new Color(colors[zone.ordinal()]));g.fillRect(i+4,j+4,46,46);
                TokyoLift lift = TokyoLift.at(seed,x,z);
                var site = TokyoFort.at(x,z,lift);
                if(site==null) continue;
                counts[site.kind.ordinal()]++;
                check(lift==null || !site.owns(lift.x,lift.z),"lift overlap",x,80,z);
                csv.printf("%s,%d,%d,%d,%s%n",site.kind,site.id,site.x,site.z,zone);
                int u=site.x*3/8,v=site.z*3/8;
                g.setColor(new Color(0xcedce2)); g.fillRect(u-3,v-3,7,7);
                if(site.kind==TokyoFort.Kind.LAUNCH) {
                    shaft(site);
                    g.setColor(new Color(0xff4931));g.fillOval(u-11,v-11,22,22);
                    g.setColor(Color.WHITE);g.drawString(String.format("%02d",site.id),u-7,v+5);
                } else {
                    check(at(site.x+22,86,site.z+22)==Blocks.glowstone,"perimeter",site.x,86,site.z);
                    if (site.kind==TokyoFort.Kind.SHELTER) for(int t=-10;t<=8;t++) walk(site.x,max(63,min(80,71-t)),site.z+t);
                    if (draw && site.kind==TokyoFort.Kind.RACK && site.id==1) view("tt-rack",site.x,site.z,120,148);
                }
            }
        }
        if(!Arrays.equals(counts,new int[]{12,32,16,8,48,16,12,24,40,2}) || Arrays.stream(zones).sum()!=856)
            throw new AssertionError(Arrays.toString(counts));
        System.out.println(seed+" zones="+Arrays.toString(zones)+" sites="+Arrays.toString(counts)+" rings, 24 stations, 7 transfers, 12 sealed shafts passed");
        if (!draw) return;
        g.setStroke(new BasicStroke(4));
        for(int r:new int[]{192,480}) {
            g.setColor(new Color(r==192?0x52fff5:0xffbf54)); g.drawRect(3-r,3-r,r*2,r*2);
            int spacing=r==192?102:264;
            for(int sign:new int[]{-1,1}) for(int offset:new int[]{3-spacing,-4,3+spacing}) {
                g.fillOval(3+sign*r-6,offset-6,12,12);
                g.fillOval((r==192&&sign<0&&offset==-4?-43:offset)-6,3+sign*r-6,12,12);
            }
        }
        g.setStroke(new BasicStroke(2));g.setColor(Color.WHITE);
        g.drawLine(-768,-4,768,-4);g.drawLine(-4,-768,-4,768);
        g.setFont(new Font("SansSerif",Font.BOLD,20));
        for(var zone:TokyoDistrict.Zone.values()) {
            int x=(zone.ordinal()%3-1)*375,z=(zone.ordinal()/3-1)*391-65;
            int w=g.getFontMetrics().stringWidth(zone.name());
            g.setColor(new Color(0x121b29));g.fillRect(x-w/2-9,z-22,w+18,32);
            g.setColor(Color.WHITE);g.drawString(zone.name(),x-w/2,z);
        }
        g.dispose();ImageIO.write(map,"png",new File(dir,"tt-map.png"));
        view("tt-central",1288,-12,99,292);
        view("tt-industry",1040,1056,110,395);
    }

    static void view(String name,int x,int z,int y,int span) throws Exception {
        Arrays.fill(DistrictPreview.volume,0);
        boolean civic=span==188;
        int size=civic?74:span/2+18;
        for(int i=(x-size)>>4;i<=(x+size)>>4;i++) for(int j=(z-size)>>4;j<=(z+size)>>4;j++) {
            at(i*16,80,j*16);
            for(int k=0;k<256;k++) {
                int u=i*16+k/16-x,v=j*16+k%16-z;
                if(civic && (abs(u)>72 || abs(v)>72)) continue;
                if(name.equals("tt-rack") && (abs(u)>28 || abs(v)>28)) continue;
                if(name.equals("tt-central") && (u>13 || u< -65)) continue;
                int idx=((u+256)*512+v+256)*256;
                int cut=name.equals("tt-mall")?102:256;
                for(int h=80;h<cut;h++) {
                    int q=k*256+h;
                    if (GateCheck.b[q]!=null) DistrictPreview.volume[idx+h]=DistrictPreview.colour(GateCheck.b[q],GateCheck.m[q]);
                }
            }
        }
        DistrictPreview.render(name,1440,960,civic?-.36:name.equals("tt-rack")?-.45:-.96,civic?.74:.52,span,0,y,0,true);
    }

    static void impact(boolean draw) throws Exception {
        for (int x=-748;x>=-1075;x--) for (int z=903;z<=905;z++) {
            int y=80-max(0,-900-x)/12;
            if (x< -900 && (x+900)%12==0) {
                check(at(x,y+1,z)==Blocks.stone_brick_stairs,"return stairs",x,y+1,z);
                walk(x,y+1,z);
            } else walk(x,y,z);
            check(at(x,y,z)!=Blocks.water,"flooded deck",x,y,z);
        }
        check(at(-884,82,908)==Blocks.stained_hardened_clay,"barrier",-884,82,908);
        check(at(-872,84,909)==Blocks.stained_hardened_clay,"ambulance stripe",-872,84,909);
        check(at(-1081,250,890)==Blocks.redstone_block,"cross tip",-1081,250,890);
        check(at(-1092,65,904)==null && at(-1092,63,904)==Blocks.water,"beyond deck",-1092,65,904);
        int prints=0, cuts=0;
        for (int step : new int[]{-5,-4,4,5,6,7}) {
            int offset=(step%2==0?32:-32), t=step*60;
            int x=-1084-t,z=904+t;
            if (at(x+offset,75,z+offset)==Blocks.stained_hardened_clay) prints++;
            if (at(x,78,z)==null) cuts++;
        }
        check(prints>=2 && cuts>=2,"lost footprints or fault: "+prints+"/"+cuts,-1084,80,904);
        int wet=0;
        for(int i=-79;i<=-58;i++) for(int j=46;j<=66;j++) {
            at(i*16,80,j*16);
            for(int k=0;k<256;k++) {
                int b=k*256;
                if(GateCheck.b[b+63]!=Blocks.water) continue;
                wet++;
                check(GateCheck.b[b+64]!=Blocks.water && GateCheck.b[b+40]!=null,"basin",i*16+k/16,63,j*16+k%16);
                for(int h=41;h<63;h++) check(GateCheck.b[b+h]!=null,"void below LCL",i*16+k/16,h,j*16+k%16);
            }
        }
        check(wet>25000,"pool too small: "+wet,-1084,63,904);
        System.out.println(seed+" TT06: "+wet+" wet columns, spire, convoy and 328 x 3 walk passed");
        if(!draw) return;
        impactVolume(-1084,904);
        DistrictPreview.render("tt-impact",1680,1120,-.52,.77,495,0,104,0,true);
        DistrictPreview.render("tt-wreck",1440,900,-.27,.44,233,85,79,1,true);
        impactVolume(-834,904);
        DistrictPreview.render("tt-convoy",1440,900,-1.57,.22,1.72,28,94,0,false);
    }

    static void impactVolume(int x,int z) {
        Arrays.fill(DistrictPreview.volume,0);
        for(int i=(x-256)>>4;i<=(x+255)>>4;i++) for(int j=(z-256)>>4;j<=(z+255)>>4;j++) {
            at(i*16,80,j*16);
            for(int k=0;k<256;k++) {
                int a=i*16+k/16-x+256,b=j*16+k%16-z+256;
                if(a<0 || a>=512 || b<0 || b>=512) continue;
                for(int h=39;h<256;h++) {
                    int q=k*256+h;
                    Block block=GateCheck.b[q];
                    if(block!=null) DistrictPreview.volume[(a*512+b)*256+h]=block==Blocks.water && h<=63
                        ?0xad1824:DistrictPreview.colour(block,GateCheck.m[q]);
                }
            }
        }
    }

    public static void main(String[] args) throws Exception {
        for(long s:new long[]{0,-1683058322091823832L,12322}) {
            seed=s; cx=Integer.MIN_VALUE;
            if(args.length==1 && args[0].equals("--impact")) {
                impact(s==12322);
                continue;
            }
            network();
            streets();
            civic(s==12322);
            sites(s==12322);
        }
    }
}
