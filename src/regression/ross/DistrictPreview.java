package com.newmaa.othtech.common.dimensions.structure.ross123b;

import static java.lang.Math.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

/** Offline voxel views, with illustrative colours. All geometry comes from RossCity.stamp. */
public final class DistrictPreview {
    private static final int WIDTH = Boolean.getBoolean("preview.dogma") ? 592 : 512;
    private static final int BASE = Boolean.getBoolean("preview.dogma") ? 3 : Integer.getInteger("preview.base", 74);
    public static final int DEPTH = Boolean.getBoolean("preview.dogma") ? 816 : 512;
    public static final int[] volume = new int[WIDTH * DEPTH * 256];
    static final RossCity.Terrain terrain = new RossCity.Terrain(Blocks.water, (byte)0, Blocks.stone, (byte)0,
        Blocks.dirt, (byte)0, Blocks.grass, (byte)0, 63);
    static final int LAMP = 0xffca64;

    public static int colour(Block block, int meta) {
        return switch (block.name) {
            case "factoryblock" -> switch (meta) {
                case 6 -> 0xdca529;
                case 13 -> 0x68717a;
                case 14 -> 0x855542;
                case 15 -> 0x444950;
                default -> throw new AssertionError(meta);
            };
            case "factoryblock2" -> 0x282c30;
            case "laboratoryblock" -> switch (meta) {
                case 0 -> 0xe0e5e6;
                case 7 -> 0xbac3ca;
                case 11 -> 0x818993;
                case 15 -> 0x396678;
                default -> throw new AssertionError(meta);
            };
            case "stained_glass" -> new int[]{0x365269,0x456887,0x387780,0x26374a}[meta == 7 ? 0 : meta == 11 ? 1 : meta == 9 ? 2 : 3];
            case "quartz_block", "stone_slab" -> 0xe1ded1;
            case "iron_block" -> 0xb4bec3;
            case "iron_bars" -> 0x515b66;
            case "stonebrick" -> meta == 2 ? 0x554e4e : 0x888990;
            case "stone" -> 0x51535c;
            case "grass" -> 0x767e55;
            case "leaves" -> (meta&3)==1 ? 0x245849 : (meta&3)==2 ? 0x75984a : 0x487343;
            case "sand" -> 0xd4ca9e;
            case "gravel", "cobblestone" -> 0x77777d;
            case "water" -> 0x258795;
            case "LCL" -> 0xfa6f2a;
            case "glowstone" -> LAMP;
            case "chest" -> 0xe79632;
            case "stone_stairs" -> 0x797c83;
            case "planks", "wooden_slab" -> 0x9c7052;
            case "bookshelf" -> 0x714632;
            case "wool" -> meta == 9 ? 0x287578 : 0x545663;
            case "web" -> 0xb4b4b4;
            case "redstone_block" -> 0xd61d17;
            case "stained_hardened_clay" -> meta == 14 ? 0xae392a : meta == 1 ? 0xe59536 : meta == 15 ? 0x1c2227
                : meta == 9 ? 0x157d90 : meta == 4 ? 0xf7b639 : 0x37434c;
            case "iron_door" -> 0xe1e6eb;
            default -> 0x64594f;
        };
    }

    static void check(long seed, boolean draw) {
        Block[] b = new Block[65536];
        byte[] m = new byte[b.length];
        int tall = 0, high = 0, top = 0;
        var solid = new java.util.BitSet(volume.length);
        var stairs = new java.util.BitSet(volume.length);
        var caches = new java.util.ArrayList<Integer>();
        for (int cx = -16; cx < 16; cx++) for (int cz = -16; cz < 16; cz++) {
            Arrays.fill(b, null);
            Arrays.fill(m, (byte)0);
            RossCity.stamp(b, m, cx, cz, seed, terrain);
            for (int i = 0; i < 256; i++) {
                int x = cx * 16 + i / 16, z = cz * 16 + i % 16;
                int base = ((x + 256) * 512 + z + 256) * 256;
                int roof = 0;
                for (int y = 74; y < 256; y++) {
                    int j = i * 256 + y;
                    if (b[j] == null || b[j] == Blocks.air) continue;
                    roof = y;
                    solid.set(base + y);
                    if (b[j] == Blocks.stone_stairs) stairs.set(base + y);
                    if (b[j] == Blocks.chest) {
                        if (b[j - 1] == null || b[j + 1] != null || b[j + 2] != null)
                            throw new AssertionError("blocked chest " + x + "," + y + "," + z);
                        caches.add(base + y);
                    }
                    if (draw) volume[base + y] = colour(b[j], m[j]);
                }
                if (roof < 76 || roof > 250) throw new AssertionError(x + "," + z + " roof=" + roof);
                if (roof >= 92) tall++;
                if (roof >= 120) high++;
                top = max(top, roof);
                if ((x == 8 || z == 8) && b[i * 256 + RossTerrain.sample(seed,63,x,z).surface] == null)
                    throw new AssertionError("missing road");
                if (x >= -65 && x <= -47 && z == -66 && (b[i * 256 + 150] != Blocks.quartz_block || b[i * 256 + 151] != null))
                    throw new AssertionError("skybridge gap at " + x);
            }
        }
        // Conservative walk graph: full voxels, two blocks clear; change levels only on stair runs.
        var seen = new java.util.BitSet(volume.length);
        int[] queue = new int[2_000_000];
        int[] offsets = {512*256, -512*256, 256, -256};
        queue[0] = ((264 * 512 + 264) << 8) + 81;
        seen.set(queue[0]);
        int size = 1;
        for (int head = 0; head < size; head++) {
            int p = queue[head];
            for (int off : offsets) {
                int q = p + off;
                if (q < 0 || q >= volume.length || (abs(off) == 256 && (q >> 17) != (p >> 17))) continue;
                if (solid.get(q)) q++;
                else if (!solid.get(q-1)) q--;
                if (seen.get(q) || !solid.get(q-1) || solid.get(q) || solid.get(q+1)) continue;
                if (q != p + off && !stairs.get(q-1) && !stairs.get(p-1)) continue;
                seen.set(q);
                queue[size++] = q;
            }
        }
        if (!seen.get(((200 * 512 + 190) << 8) + 151)) throw new AssertionError("skybridge unreachable");
        if (!caches.contains(((204 * 512 + 206) << 8) + 81)) throw new AssertionError("lost lobby cache");
        for (int p : caches) {
            boolean access = false;
            for (int off : offsets) {
                access |= seen.get(p + off);
                if (caches.contains(p + off)) throw new AssertionError("double chest");
            }
            if (!access) throw new AssertionError("unreachable cache " + ((p>>17)-256) + "," + (p&255) + "," + (((p>>8)&511)-256));
        }
        System.out.printf("%d: %d reachable chests, %d stairs, >=12 %.2f%% >=40 %.2f%% top Y%d%n",
            seed,caches.size(),stairs.cardinality(),100.*tall/262144,100.*high/262144,top);
    }

    static boolean inside(int x,int y,int z) {
        return x>=0 && x<WIDTH && z>=0 && z<DEPTH && y>=BASE && y<256;
    }

    static int at(int x,int y,int z) {
        return volume[(x*DEPTH+z)*256+y];
    }

    static int mix(int a,int b,double t) {
        int r = (int)(((a>>16)&255)*(1-t)+((b>>16)&255)*t);
        int g = (int)(((a>>8)&255)*(1-t)+((b>>8)&255)*t);
        int bl = (int)((a&255)*(1-t)+(b&255)*t);
        return r<<16 | g<<8 | bl;
    }

    static int light(int rgb,double r,double g,double b) {
        return min(255,(int)((rgb>>16)*r))<<16 | min(255,(int)(((rgb>>8)&255)*g))<<8 | min(255,(int)((rgb&255)*b));
    }

    static int ray(double a,double b,double c,double dx,double dy,double dz,boolean ortho) {
        int sky = ortho ? 0x152332 : mix(0xffcfaa,0x56749a,min(1,max(0,dy*1.6)));
        double t = max(0,max(min(-a/dx,(WIDTH-a)/dx), max(min((256-b)/dy,(BASE-b)/dy),min(-c/dz,(DEPTH-c)/dz))));
        t += 0.00001;
        double px=a+t*dx, py=b+t*dy, pz=c+t*dz;
        int x=(int)floor(px),y=(int)floor(py),z=(int)floor(pz);
        int sx=dx>0?1:-1,sy=dy>0?1:-1,sz=dz>0?1:-1;
        double ix=abs(1/dx),iy=abs(1/dy),iz=abs(1/dz);
        double tx=(x+(sx>0?1:0)-px)/dx+t,ty=(y+(sy>0?1:0)-py)/dy+t,tz=(z+(sz>0?1:0)-pz)/dz+t;
        int side=1;
        while (inside(x,y,z)) {
            int rgb=at(x,y,z);
            if(rgb!=0) {
                double sun=side==1?1:side==0?(sx==1?.88:0):(sz==-1?.52:0);
                if(sun>0) {
                    double u=a+t*dx,v=b+t*dy,w=c+t*dz;
                    for(double l=.6;l<210;l+=1.3) {
                        int xx=(int)floor(u-l*.86), yy=(int)floor(v+l*.89), zz=(int)floor(w+l*.42);
                        if(!inside(xx,yy,zz)) break;
                        if(at(xx,yy,zz)!=0) {sun=0;break;}
                    }
                }
                double k=(side==1?.65:side==0?.49:.55)+((x*73^y*31^z*97)&15)*.004;
                int lit=rgb==LAMP?0xffde8b:light(rgb,k*.86+sun*.73,k*.95+sun*.56,k*1.14+sun*.37);
                double haze=ortho?max(0,(t-650)*.00024):1-exp(-t*.0026);
                return mix(lit,ortho?0x95afbf:0xeac8ae,min(.94,haze));
            }
            if(tx<ty && tx<tz) {x+=sx;t=tx;tx+=ix;side=0;}
            else if(ty<tz) {y+=sy;t=ty;ty+=iy;side=1;}
            else {z+=sz;t=tz;tz+=iz;side=2;}
        }
        return sky;
    }

    public static void render(String name,int width,int height,double yaw,double pitch,double span,double x,double y,double z,boolean ortho) throws Exception {
        BufferedImage img = new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);
        double s=sin(yaw),c=cos(yaw),h=cos(pitch),v=sin(pitch);
        IntStream.range(0,height).parallel().forEach(j->{
            for(int i=0;i<width;i++) {
                int r=0,g=0,b=0;
                for(int n=0;n<4;n++) {
                    double u=(i+.25+(n%2)*.5-width*.5)*span/width;
                    double w=(height*.5-j-.25-n/2*.5)*span/width;
                    double ax=c*u+s*v*w,ay=h*w,az=s*u-c*v*w;
                    double dx=s*h,dy=-v,dz=-c*h;
                    int col=ortho?ray(x+256+ax-dx*900,y+ay-dy*900,z+256+az-dz*900,dx,dy,dz,true)
                        :ray(x+256,y,z+256,dx+ax,dy+ay,dz+az,false);
                    r+=col>>16;g+=col>>8&255;b+=col&255;
                }
                img.setRGB(i,j,(r/4<<16)|(g/4<<8)|b/4);
            }
        });
        ImageIO.write(img,"png",new File("build/ross-preview/"+name+".png"));
    }

    public static void main(String[] args) throws Exception {
        check(-1683058322091823832L,false);
        check(20261215L,false);
        check(12322L,true);
        render("district",2400,1800,-.57,.79,806,0,111,0,true);
        render("skyline",2160,1215,-.59,.105,1.73,72,183,136,false);
        render("avenue",1920,1080,-.23,-.25,1.7,10,87,132,false);
        render("plan",1600,1600,.00001,1.57079,522,0,80,0,true);
        // Remove upper storeys in the preview only, keeping the reception desks and staircase.
        for (int i=0; i<volume.length; i+=256) Arrays.fill(volume,i+84,i+256,0);
        render("lobby",1728,1080,.22,1.12,34,-56,81,-53,true);
    }
}
