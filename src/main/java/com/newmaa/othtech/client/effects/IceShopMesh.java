package com.newmaa.othtech.client.effects;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.machine.icecream.IceShopFront.Snapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Both finishes share baked geometry, including the six optional single-port inspection views. */
@SideOnly(Side.CLIENT)
final class IceShopMesh {

    private static final ResourceLocation COCOA = texture("cocoa");
    private static final ResourceLocation STRAWBERRY = texture("strawberry");
    private static final Face[][] FACES = bake();

    private IceShopMesh() {}

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(OTHTechnology.MODID, "textures/models/icecream/" + name + ".png");
    }

    private static Face[][] bake() {
        // All views share the same roof, side walls, back and signage. Only the front bus row changes.
        List<Face> shell = new ArrayList<>();
        IceShopModel.Sink fixed = tessellate(shell);
        List<List<Face>> views = new ArrayList<>();
        IceShopModel.Sink[] windows = new IceShopModel.Sink[7];
        for (int i = 0; i < windows.length; i++) {
            List<Face> trim = new ArrayList<>();
            views.add(trim);
            windows[i] = IceShopModel.inspect(i - 3, tessellate(trim));
        }
        IceShopModel.build((group, x1, y1, z1, x2, y2, z2, tile) -> {
            if (z2 > 8 && y1 < 16 && y2 > 0) {
                for (IceShopModel.Sink view : windows) view.box(group, x1, y1, z1, x2, y2, z2, tile);
            } else fixed.box(group, x1, y1, z1, x2, y2, z2, tile);
        });
        Face[][] baked = new Face[windows.length][];
        for (int i = 0; i < windows.length; i++) {
            List<Face> view = views.get(i);
            view.addAll(shell);
            baked[i] = view.toArray(new Face[0]);
        }
        return baked;
    }

    private static IceShopModel.Sink tessellate(List<Face> mesh) {
        return (group, x1, y1, z1, x2, y2, z2, tile) -> {
            double w = x2 - x1, h = y2 - y1, d = z2 - z1;
            // Lower left, then the right and up vectors as seen from outside. Local +Z faces the customer.
            mesh.add(new Face(tile, 235, x1, y1, z2, w, 0, 0, 0, h, 0));
            mesh.add(new Face(tile, 225, x2, y1, z1, -w, 0, 0, 0, h, 0));
            mesh.add(new Face(tile, 210, x2, y1, z2, 0, 0, -d, 0, h, 0));
            mesh.add(new Face(tile, 202, x1, y1, z1, 0, 0, d, 0, h, 0));
            mesh.add(new Face(tile, 255, x1, y2, z2, w, 0, 0, 0, 0, -d));
            mesh.add(new Face(tile, 158, x1, y1, z1, w, 0, 0, 0, 0, d));
        };
    }

    static void draw(Minecraft mc, Snapshot shop, ForgeDirection front, int port) {
        // Sample beyond the canopy and above the roof, not in the opaque controller. Keep the trim visible at night.
        World world = mc.theWorld;
        int x = shop.x + 2 * front.offsetX;
        int z = shop.z + 2 * front.offsetZ;
        float light = world.getLightBrightness(shop.x, shop.y + 4, shop.z);
        if (world.blockExists(x, shop.y + 1, z)) light = Math.max(light, world.getLightBrightness(x, shop.y + 1, z));
        light = .4F + .6F * light;

        // The texture manager owns the GL handle across reloads. No world or GPU reference is cached here.
        mc.getTextureManager()
            .bindTexture(shop.decorTier == 2 ? STRAWBERRY : COCOA);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        for (Face face : FACES[port + 3]) {
            int shade = Math.round(face.shade * light);
            t.setColorOpaque(shade, shade, shade);
            double[] v = face.vertices;
            for (int i = 0; i < v.length; i += 5) t.addVertexWithUV(v[i], v[i + 1], v[i + 2], v[i + 3], v[i + 4]);
        }
        t.draw();
    }

    private static final class Face {

        final int shade;
        final double[] vertices = new double[20];

        Face(int tile, int shade, double x, double y, double z, double rx, double ry, double rz, double ux, double uy,
            double uz) {
            this.shade = shade;
            // 32 px tiles in a 256 px atlas. One Blockbench unit spans two pixels, capped at a full tile.
            double u = (tile % 8) * 32, v = (tile / 8) * 32;
            double u0 = (u + .03) / 256, v0 = (v + .03) / 256;
            double u1 = (u + Math.min(32, 2 * Math.abs(rx + ry + rz)) - .03) / 256;
            double v1 = (v + Math.min(32, 2 * Math.abs(ux + uy + uz)) - .03) / 256;
            vertex(0, x, y, z, u0, v1);
            vertex(5, x + rx, y + ry, z + rz, u1, v1);
            vertex(10, x + rx + ux, y + ry + uy, z + rz + uz, u1, v0);
            vertex(15, x + ux, y + uy, z + uz, u0, v0);
        }

        private void vertex(int i, double x, double y, double z, double u, double v) {
            vertices[i] = x / 16;
            vertices[i + 1] = y / 16;
            vertices[i + 2] = z / 16;
            vertices[i + 3] = u;
            vertices[i + 4] = v;
        }
    }
}
