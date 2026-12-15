package com.newmaa.othtech.common.dimensions.structure.ross123b;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import javax.imageio.ImageIO;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import com.newmaa.othtech.common.dimensions.geofront.NorthPassage;

/** Actual post-stamp columns for G-01, the radial bores, and the winding road. */
public final class GateCheck {
    static final Block[] b = new Block[65536];
    static final byte[] m = new byte[65536];
    static final int[] view = DistrictPreview.volume;
    static final int SHIFT = 720;

    static void chunk(long seed, int cx, int cz) {
        Arrays.fill(b,null);
        Arrays.fill(m,(byte)0);
        RossCity.stamp(b,m,cx,cz,seed,DistrictPreview.terrain);
        NorthPassage.stamp(b,m,cx,cz,false);
        NorthGate.stamp(b,m,cx,cz);
    }

    static void assertAt(boolean condition, String what, int x, int z) {
        if (!condition) throw new AssertionError(what+" at "+x+","+z);
    }

    static void gate(long seed, boolean draw) throws Exception {
        int signs = 0, path = 0;
        Block[] street = new Block[65536];
        byte[] data = new byte[65536];
        for (int cz = -60; cz <= 0; cz++) for (int cx = -12; cx < 12; cx++) {
            if (cz > -30 && (cx < -1 || cx > 1)) continue;
            chunk(seed,cx,cz);
            boolean aboveTunnel = cz >= -40 && cz <= -30 && cx >= -1 && cx <= 1;
            if (aboveTunnel) TokyoDistrict.stamp(street,data,cx,cz,seed);
            for (int i=0; i<256; i++) {
                int x = cx*16+i/16, z = cz*16+i%16, l = i*256;
                // Compare both lanes outside the cyan guide and its eastbound turn.
                if (aboveTunnel && x >= -4 && x <= 20 && Math.abs(x-8)>3 && !(x>=8 && Math.abs(z+632)<=3)) {
                    assertAt(b[l+80]==street[l+80] && m[l+80]==data[l+80],"avenue above tunnel",x,z);
                }
                if (x==8 && z>=-632 && z<=8 || z==-632 && x>=8 && x<=51 || x==51 && z>=-751 && z<=-632
                    || z==-751 && x>=17 && x<=51 || x==17 && z>=-751 && z<=-726) {
                    assertAt(b[l+80]!=null && b[l+81]==null && b[l+82]==null,"blocked path",x,z);
                    path++;
                }
                if (x==8 && z<=-20 && z>=-612 && (z+96)%128==0) {
                    assertAt(b[l+94]!=null,"missing gantry",x,z);
                    signs++;
                }
                if (x==17 && z==-724) assertAt(b[l+81]==Blocks.iron_door && b[l+82]==Blocks.iron_door,"door",x,z);
                if (x==17 && Math.abs(z+724)==1) assertAt(b[l+81]==Blocks.stone_pressure_plate,"plate",x,z);
                if (x==8 && z==-550) assertAt(b[l+31]==Blocks.lapis_block,"return pad",x,z);
                if (Math.abs(x-8)<=10 && z>=-722 && z<=-493) {
                    int y = NorthPassage.road(false,z);
                    assertAt(b[l+y]!=null && b[l+y+2]==null && b[l+y+3]==null,"tunnel",x,z);
                    assertAt(NorthPassage.insideTunnel(false,x+.5,y+1,z+.5),"curtain coverage",x,z);
                    assertAt(!NorthPassage.insideTunnel(false,x+.5,y+13,z+.5),"outside curtain",x,z);
                }
                if (draw && z+SHIFT<256) {
                    int idx = ((x+256)*512+z+SHIFT+256)*256;
                    for(int y=74;y<=250;y++) if (b[l+y]!=null && b[l+y]!=Blocks.stone_pressure_plate)
                        view[idx+y]=DistrictPreview.colour(b[l+y],m[l+y]);
                }
            }
        }
        if(signs!=5 || path!=862) throw new AssertionError("signs="+signs+" path="+path);
        System.out.println(seed+" G-01: "+path+" clear route columns, "+signs+" gantries, door, plates and slope passed");
        if (draw) DistrictPreview.render("gate",2160,1440,Math.PI+.055,-.098,2.30,11,103,-777+SHIFT,false);
    }

    static void rim(long seed) {
        int lanes=0, contour=0, peak=0, min=255;
        for(int cx=-168;cx<168;cx++) for(int cz=-168;cz<168;cz++) {
            int xx=cx*16+8,zz=cz*16+8;
            boolean nearRoad = Math.abs(RossTerrain.ringOffset(xx,zz))<19;
            boolean nearAxis = Math.min(Math.abs(xx),Math.abs(zz))<48 && Math.max(Math.abs(xx),Math.abs(zz))>=2040;
            if(!nearAxis && !nearRoad) continue;
            chunk(seed,cx,cz);
            for(int i=0;i<256;i++) {
                int x=cx*16+i/16,z=cz*16+i%16,l=i*256;
                int d=Math.max(Math.abs(x),Math.abs(z)), t=Math.abs(z)>Math.abs(x)?x:z;
                if(d>=2048 && d<=2680 && (t==8 || t==-14 || t==-9)) {
                    assertAt(b[l+80]!=null && b[l+81]==(t==8?null:Blocks.rail) && b[l+82]==null && b[l+83]==null,"mountain pass",x,z);
                    lanes++;
                }
                if(Math.abs(RossTerrain.ringOffset(x,z))<4) {
                    assertAt(b[l+108]!=null && b[l+109]==null && b[l+110]==null,"contour road",x,z);
                    contour++;
                }
            }
        }
        for(int deg=0;deg<360;deg++) {
            int high=0;
            for(int r=2230;r<2760;r+=3) {
                int x=(int)Math.round(r*Math.cos(Math.toRadians(deg))),z=(int)Math.round(r*Math.sin(Math.toRadians(deg)));
                high=Math.max(high,RossTerrain.terrainHeight(seed,63,x,z));
            }
            min=Math.min(min,high);peak=Math.max(peak,high);
        }
        if(lanes!=633*12 || contour<110000 || min<130) throw new AssertionError("ring incomplete");
        System.out.println(seed+" rim: "+lanes+" radial columns; "+contour+" contour columns; 360 peak samples Y"+min+".."+peak);
    }

    static void map() throws Exception {
        BufferedImage map=new BufferedImage(2048,2144,BufferedImage.TYPE_INT_RGB);
        BufferedImage city=new BufferedImage(2176,2288,BufferedImage.TYPE_INT_RGB);
        LiftAtlas.drawCity(12322,city);
        int[] north=new int[2048];
        for(int j=0;j<2048;j++) {
            int last=80;
            for(int i=0;i<2048;i++) {
                int x=(i-1024)*3,z=(j-1024)*3;
                int y=RossTerrain.terrainHeight(12322,63,x,z);
                double k=Math.max(.45,Math.min(1.55,1+(2*y-last-north[i])*.066));
                int rgb=y<63?0x742c37:DistrictPreview.mix(0x345052,0xf5d3a0,Math.max(0,Math.min(1,(y-78)/142.)));
                rgb=DistrictPreview.light(rgb,k,k,k);
                if(RossTerrain.downtown(x,z)) rgb=city.getRGB(1088+Math.floorDiv(x,2),1144+Math.floorDiv(z,2));
                if(Math.abs(RossTerrain.ringOffset(x,z))<=4) rgb=0xf9cf76;
                if(Math.abs(Math.max(Math.abs(x),Math.abs(z))-2364)<=316 && Math.min(Math.abs(x),Math.abs(z))<=12 && ((x+z)&31)<18) rgb=0xd6eeee;
                if(Math.abs(Math.abs(x)-1712)<19 && Math.abs(Math.abs(z)-1712)<19) rgb=0xff7958;
                last=north[i]=y;
                map.setRGB(i,j,rgb);
            }
        }
        Graphics2D g=map.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0x72fff9));g.setStroke(new BasicStroke(5));
        g.drawPolyline(new int[]{1027,1027,1041,1041,1030,1030},new int[]{1027,813,813,774,774,783},6);
        g.drawOval(1009,765,36,36);
        g.setColor(new Color(0x081622));g.fillRoundRect(1053,762,238,46,8,8);
        g.setFont(new Font("SansSerif",Font.BOLD,24));g.setColor(Color.WHITE);g.drawString("G-01  /  GEOFRONT",1065,794);
        g.setColor(new Color(0x091421));g.fillRect(0,2048,2048,96);
        g.setFont(new Font("Monospaced",Font.BOLD,26));g.setColor(Color.WHITE);g.drawString("ROSS 123b   /   N ↑    SEED 12322",40,2107);
        g.setColor(new Color(0xf9cf76));g.drawString("RIM ROAD",700,2107);
        g.setColor(new Color(0xff7958));g.drawString("STATIONS",965,2107);
        g.setColor(new Color(0x72fff9));g.drawString("G-01 ROUTE",1240,2107);
        g.setColor(Color.WHITE);g.drawString("ROAD + RAIL PASSES",1610,2107);
        g.dispose();ImageIO.write(map,"png",new File("build/ross-preview/rim.png"));
    }

    public static void main(String[] args) throws Exception {
        for (long seed : new long[]{12322L,0L,-1683058322091823832L}) {
            gate(seed,seed==12322);rim(seed);
        }
        map();
    }
}
