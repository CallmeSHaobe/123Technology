package com.newmaa.othtech.common.render.misc;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

import com.newmaa.othtech.Config;
import com.newmaa.othtech.common.blocks.deepseiko.TEDeepSeikoHolo;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class RenderRiceBowl extends TileEntitySpecialRenderer {

    private static final ResourceLocation RICE_TEX = new ResourceLocation("123technology", "textures/model/rice.png");
    private static final ResourceLocation BOWL_TEX = new ResourceLocation("123technology", "textures/model/bowl.png");

    private static final int BOWL_SEG = 96;
    // 一张小贴图表现整碗熟米；曲面只负责轮廓和大块明暗，不逐粒建模。
    private static final int RICE_SEG = 32;
    private static final int RICE_LAYER = 10;

    private static final float BOWL_FOOT = 0.52F; // 圈足半径
    private static final float BOWL_TOP_R = 1.18F; // 碗口外半径
    private static final float BOWL_RIM_Y = 1.24F; // 碗口高度（宽高比约 1.9:1，像一只饭碗）
    private static final float INNER_RIM = 1.06F; // 碗口内半径
    private static final float BOWL_OUT_Y = 0.10F; // 外壁起点（圈足顶）
    private static final float BOWL_IN_Y = 0.16F; // 内底高度
    private static final float INNER_BOT = 0.46F; // 内底半径（必须比圈足小，否则会从碗底下穿出来）

    private static final float FULL_TOP = 1.62F; // 满的时候米堆最高点（高出碗口 0.38，露一圈碗沿）
    private static final float EMPTY_TOP = 0.28F; // 吃空时剩的一层薄底
    /** 米饭开始鼓出碗口的高度 */
    private static final float RICE_RIM = BOWL_RIM_Y + 0.06F;
    // 模型局部单位，碗口横向约 2.5 张 64×64 的无缝贴图。
    private static final float TEX_BLOCK = 0.84F;
    /** 打包的满亮度 lightmap 坐标（u=240, v=240）：逐顶点写死，防止 Tessellator 复用上一批的亮度 */
    private static final int FULL_BRIGHT = 0xF000F0;

    private static final float LOOP = 14.0F;
    private static final float T_EAT_S = 3.0F; // 开始吃
    private static final float T_EAT_E = 7.6F; // 吃空
    private static final float T_REF_S = 9.0F; // 开始添
    private static final float T_REF_E = 12.4F; // 添满
    // 0–3 满着停留；12.4–14 同样满着停留，然后进入下一轮

    private static final float[] C_BOWL = { 1.00F, 1.00F, 1.00F }; // 白瓷（贴图已去蓝，这里不再压色）
    private static final float[] C_INNER = { 1.00F, 1.00F, 1.00F }; // 碗内壁：纯白瓷（别带蓝灰，用户反馈投影发蓝）
    private static final float[] C_RIM = { 1.00F, 1.00F, 1.00F }; // 碗口内缘一条细亮线（白，不要蓝）
    private static final float[] C_RING = { 0.32F, 0.52F, 1.00F };
    private static final float[] C_WHITE = { 1.00F, 1.00F, 1.00F }; // 贴图原色，不额外染色

    /** 光线方向（与预览一致，归一化后） */
    private static final float LX = -0.4208F, LY = 0.7814F, LZ = 0.4608F;

    // 面的着色方式
    private static final int KIND_PLAIN = 0; // 纯色瓷面（圈足/碗沿/内底以外的实心件）
    private static final int KIND_BOWL_TEX = 1; // 外壁：贴 bowl.png
    private static final int KIND_INNER = 2; // 内壁：上亮下暗

    // 剖面法线朝向
    private static final int MODE_OUT = 0;
    private static final int MODE_IN = 1;
    private static final int MODE_UP = 2;
    private static final int MODE_DOWN = 3;

    // A shared TESR renders many tiles. Keep their clocks separate without retaining unloaded tiles.
    private final Map<TEDeepSeikoHolo, AnimationState> animations = new WeakHashMap<>();

    private static final class AnimationState {

        private float timer;
        private float fade;
        private long lastNanos;
        private boolean started;

        private void advance(boolean visible, long now) {
            float dt = started ? (now - lastNanos) / 1_000_000_000F : 0F;
            lastNanos = now;
            started = true;
            if (dt < 0F || dt > 0.5F) dt = 0F;

            if (visible) {
                timer = (timer + dt) % LOOP;
                fade = Math.min(1F, fade + dt * 2.2F);
            } else {
                // Freeze the animation clock during fade-out so the rice does not jump to another phase.
                fade = Math.max(0F, fade - dt * 2.2F);
            }
        }
    }

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        if (!Config.renderDeepSeikoRiceBowl || !(te instanceof TEDeepSeikoHolo holo)) return;
        AnimationState animation = animations.computeIfAbsent(holo, ignored -> new AnimationState());
        animation.advance(holo.getBlockMetadata() >= 1, System.nanoTime());
        float timer = animation.timer;
        float fade = animation.fade;
        if (fade <= 0.002F) return;

        ORIGIN_Y = (float) y; // 必须在 shade 之前设置
        float fill = fillAt(timer);

        // 相机位置（世界坐标）：背面剔除必须拿"顶点 - 相机"，不能拿瓦片原点
        TileEntityRendererDispatcher d = TileEntityRendererDispatcher.instance;
        float camX = (float) d.staticPlayerX;
        float camY = (float) d.staticPlayerY;
        float camZ = (float) d.staticPlayerZ;

        // 瓦片原点（世界坐标）：x/z 各自 +0.5，模型才在方块正中
        float ox = (float) x + 0.5F;
        float oy = (float) y;
        float oz = (float) z + 0.5F;

        // ---- 2) 全息渲染状态
        GL11.glPushMatrix();
        GL11.glTranslated(ox, oy, oz);
        GL11.glTranslatef(0F, -0.35F, 0F);
        GL11.glScalef(2F, 2F, 2F);

        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        RenderHelper.disableStandardItemLighting();
        GL11.glDisable(GL11.GL_LIGHTING);
        // ★ 全息投影自发光：TESR 默认继承世界 lightmap，夜里会被压成黑色。
        // 强制把 lightmap 纹理坐标设成 240,240（=正午满亮度），白天晚上一个样。
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240F, 240F);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        // 普通 alpha 混合（不是加法）：白瓷碗需要真的"挡住"后面的东西
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthMask(false); // 地面辉光不参与深度

        Tessellator tes = Tessellator.instance;

        // ★ 碗与米饭都接近不透明（α 0.92~0.97），必须写深度，
        // 否则"碗壁先画、米饭后画"时米饭会直接从碗壁上糊出来
        GL11.glDepthMask(true);

        // ---- 4) 碗（贴图外壁 → 其余纯色件）
        // 实体部件不透明：关混合，避免碗壁/米饭与背后内壁半透明混出灰雾
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        // 有些渲染器会把 TEXTURE_ENV 强改后不还原，导致贴图被额外乘暗；这里强制回 MODULATE
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE, GL11.GL_MODULATE);
        GL11.glColor4f(1F, 1F, 1F, 1F);
        GL13.glActiveTexture(OpenGlHelper.lightmapTexUnit);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL13.glActiveTexture(OpenGlHelper.defaultTexUnit);
        bindTexture(BOWL_TEX);
        drawBowlWall(tes, timer, fade, ox, oy, oz, camX, camY, camZ);

        GL11.glDisable(GL11.GL_TEXTURE_2D);
        drawBowlBody(tes, timer, fade, ox, oy, oz, camX, camY, camZ);

        // ---- 5) 米饭（只画上表面）
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        bindTexture(RICE_TEX);
        drawRice(tes, timer, fill, fade, ox, oy, oz);

        // ---- 6) 还原（lightmap 单元必须还原，否则后续别的 TESR 会丢光照变蓝紫）
        GL13.glActiveTexture(OpenGlHelper.lightmapTexUnit);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL13.glActiveTexture(OpenGlHelper.defaultTexUnit);
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1F, 1F, 1F, 1F);
        GL11.glPopMatrix();
    }

    private static float fillAt(float time) {
        float t = time % LOOP;
        if (t < 0F) t += LOOP;
        if (t < T_EAT_S) return 1F;
        if (t < T_EAT_E) return 1F - smooth((t - T_EAT_S) / (T_EAT_E - T_EAT_S));
        if (t < T_REF_S) return 0F;
        if (t < T_REF_E) return easeOutBack((t - T_REF_S) / (T_REF_E - T_REF_S), 1.35F);
        return 1F;
    }

    private void drawBowlWall(Tessellator tes, float time, float fade, float ox, float oy, float oz, float camX,
        float camY, float camZ) {
        int n = 24;
        float[] r = new float[n], yy = new float[n];
        for (int i = 0; i < n; i++) {
            float t = i / (float) (n - 1);
            yy[i] = BOWL_OUT_Y + (BOWL_RIM_Y - BOWL_OUT_Y) * t;
            r[i] = outerR(yy[i]);
        }
        lathe(
            tes,
            r,
            yy,
            BOWL_SEG,
            MODE_OUT,
            KIND_BOWL_TEX,
            C_WHITE,
            0.97F,
            true,
            time,
            fade,
            ox,
            oy,
            oz,
            camX,
            camY,
            camZ);
    }

    /** 底面 / 圈足 / 碗沿 / 内壁 / 内底：全部纯色 */
    private void drawBowlBody(Tessellator tes, float time, float fade, float ox, float oy, float oz, float camX,
        float camY, float camZ) {
        // 底面（法线朝下，从上看不到，但侧视时封住轮廓）
        lathe(
            tes,
            new float[] { 0.02F, BOWL_FOOT },
            new float[] { 0F, 0F },
            BOWL_SEG,
            MODE_DOWN,
            KIND_PLAIN,
            C_BOWL,
            0.96F,
            false,
            time,
            fade,
            ox,
            oy,
            oz,
            camX,
            camY,
            camZ);

        // 圈足
        lathe(
            tes,
            new float[] { BOWL_FOOT, BOWL_FOOT },
            new float[] { 0F, BOWL_OUT_Y },
            BOWL_SEG,
            MODE_OUT,
            KIND_PLAIN,
            C_BOWL,
            0.97F,
            false,
            time,
            fade,
            ox,
            oy,
            oz,
            camX,
            camY,
            camZ);

        // 碗沿：主体跟外壁同色，避免碗口出现一圈"奶白色围脖"
        lathe(
            tes,
            new float[] { BOWL_TOP_R, BOWL_TOP_R + 0.02F, INNER_RIM + 0.015F },
            new float[] { BOWL_RIM_Y, BOWL_RIM_Y + 0.03F, BOWL_RIM_Y + 0.04F },
            BOWL_SEG,
            MODE_UP,
            KIND_PLAIN,
            C_BOWL,
            0.97F,
            false,
            time,
            fade,
            ox,
            oy,
            oz,
            camX,
            camY,
            camZ);

        // 碗沿最内侧的一条细亮线（留一点蓝，白碗才不和米饭糊在一起）
        lathe(
            tes,
            new float[] { INNER_RIM + 0.015F, INNER_RIM },
            new float[] { BOWL_RIM_Y + 0.04F, BOWL_RIM_Y + 0.05F },
            BOWL_SEG,
            MODE_UP,
            KIND_PLAIN,
            C_RIM,
            0.85F,
            false,
            time,
            fade,
            ox,
            oy,
            oz,
            camX,
            camY,
            camZ);

        // 内壁：由底到口，法线朝轴心。接近不透明 —— 否则后面那层亮米饭
        // 会从内壁透上来，碗口下面出现一条说不清是什么的浅色带
        int n = 24;
        float[] ri = new float[n], yi = new float[n];
        for (int i = 0; i < n; i++) {
            float t = i / (float) (n - 1);
            yi[i] = BOWL_IN_Y + (BOWL_RIM_Y + 0.07F - BOWL_IN_Y) * t;
            ri[i] = innerR(yi[i]);
        }
        lathe(
            tes,
            ri,
            yi,
            BOWL_SEG,
            MODE_IN,
            KIND_INNER,
            C_INNER,
            0.92F,
            false,
            time,
            fade,
            ox,
            oy,
            oz,
            camX,
            camY,
            camZ);

        // 内底
        lathe(
            tes,
            new float[] { INNER_BOT, 0.02F },
            new float[] { BOWL_IN_Y, BOWL_IN_Y },
            BOWL_SEG,
            MODE_UP,
            KIND_INNER,
            C_INNER,
            0.92F,
            false,
            time,
            fade,
            ox,
            oy,
            oz,
            camX,
            camY,
            camZ);
    }

    // ===================== 熟米饭 =====================

    /** 预存单位饭堆。起伏固定在碗上，添饭只升降，不让米粒各自蠕动。 */
    private static final RicePoint[] RICE = ricePoints();

    private static final class RicePoint {

        final float x, z, height, light;

        RicePoint(float r, double angle) {
            x = r * (float) Math.cos(angle);
            z = r * (float) Math.sin(angle);
            float r2 = r * r;
            float clump = (float) (Math.sin(11 * x + 4 * z) * Math.sin(10 * z - 3 * x)
                + 0.55 * Math.sin(18 * x - 9 * z));
            // 边缘收回内壁，同一环的共用顶点用同一亮度，避免出现同心条纹。
            height = (1F - r2) * (1F + 0.58F * r2 + 0.055F * clump);
            light = 0.085F * (LX * x + LZ * z) - 0.10F * r2 * r2 + 0.018F * clump;
        }

        void put(Tessellator tes, float radius, float base, float rise, float brightness) {
            float shade = clamp(brightness + light, 0F, 1F);
            tes.setColorOpaque_F(shade, shade, shade);
            float px = x * radius, pz = z * radius;
            tes.addVertexWithUV(px, base + rise * height, pz, px / TEX_BLOCK, pz / TEX_BLOCK);
        }
    }

    private static RicePoint[] ricePoints() {
        RicePoint[] points = new RicePoint[(RICE_LAYER + 1) * RICE_SEG];
        for (int i = 0; i <= RICE_LAYER; i++) {
            for (int j = 0; j < RICE_SEG; j++) {
                points[i * RICE_SEG + j] = new RicePoint(i / (float) RICE_LAYER, 2 * Math.PI * j / RICE_SEG);
            }
        }
        return points;
    }

    private static void drawRice(Tessellator tes, float time, float fill, float fade, float ox, float oy, float oz) {
        float top = EMPTY_TOP + (FULL_TOP - EMPTY_TOP) * Math.min(fill, 1.08F);
        float base = Math.min(RICE_RIM, top - 0.045F);
        float radius = innerR(base) * 0.99F;
        float rise = top - base;
        float brightness = 0.85F + 0.15F * smooth((top - EMPTY_TOP) / (BOWL_RIM_Y - EMPTY_TOP));
        boolean fog = GL11.glIsEnabled(GL11.GL_FOG);
        if (fog) GL11.glDisable(GL11.GL_FOG);
        tes.startDrawingQuads();
        tes.setBrightness(FULL_BRIGHT);
        for (int i = 0; i < RICE_LAYER; i++) {
            for (int j = 0; j < RICE_SEG; j++) {
                int a = i * RICE_SEG + j;
                int b = i * RICE_SEG + (j + 1) % RICE_SEG;
                RICE[a + RICE_SEG].put(tes, radius, base, rise, brightness);
                RICE[b + RICE_SEG].put(tes, radius, base, rise, brightness);
                RICE[b].put(tes, radius, base, rise, brightness);
                RICE[a].put(tes, radius, base, rise, brightness);
            }
        }
        tes.draw();
        if (fog) GL11.glEnable(GL11.GL_FOG);
        drawSteam(tes, time, top, fade, ox, oy + 2F * top - 0.35F, oz);
    }

    // 三缕热气合为一次提交，不创建粒子或额外纹理。远处和低于碗口时省略。
    private static void drawSteam(Tessellator tes, float time, float top, float fade, float ox, float oy, float oz) {
        float horizontalSq = ox * ox + oz * oz;
        float distanceSq = horizontalSq + oy * oy;
        if (top <= BOWL_RIM_Y || horizontalSq < 0.01F || distanceSq >= 24F * 24F) return;
        float distance = (float) Math.sqrt(distanceSq);
        float horizontal = (float) Math.sqrt(horizontalSq);
        float alpha = 0.21F * fade * smooth((top - BOWL_RIM_Y) / 0.34F) * smooth((24F - distance) / 8F);
        float dx = oz / horizontal, dz = -ox / horizontal;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_COLOR_BUFFER_BIT);
        try {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glDepthMask(false);
            tes.startDrawingQuads();
            tes.setBrightness(FULL_BRIGHT);
            for (int strand = -1; strand <= 1; strand++) {
                float phase = time * (float) (Math.PI * 4 / LOOP) + strand * 2F;
                float height = strand == 0 ? 0.39F : 0.30F;
                float x = strand * 0.31F - 0.045F * (float) Math.sin(phase);
                float y = top, opacity = 0F, width = 0.028F;
                for (int i = 1; i <= 6; i++) {
                    float t = i / 6F;
                    float nextX = strand * 0.31F + 0.045F * (float) Math.sin(7F * t - phase);
                    float nextY = top + t * height;
                    float nextOpacity = alpha * 4F * t * (1F - t);
                    float nextWidth = 0.028F + 0.038F * t;
                    for (int side = -1; side <= 1; side += 2) {
                        tes.setColorRGBA_F(1, 1, 1, 0);
                        tes.addVertex(dx * (x + side * width), y, dz * (x + side * width));
                        tes.addVertex(dx * (nextX + side * nextWidth), nextY, dz * (nextX + side * nextWidth));
                        tes.setColorRGBA_F(1, 1, 1, nextOpacity);
                        tes.addVertex(dx * nextX, nextY, dz * nextX);
                        tes.setColorRGBA_F(1, 1, 1, opacity);
                        tes.addVertex(dx * x, y, dz * x);
                    }
                    x = nextX;
                    y = nextY;
                    opacity = nextOpacity;
                    width = nextWidth;
                }
            }
            tes.draw();
        } finally {
            GL11.glPopAttrib();
        }
    }

    // ============================================================
    // 九、圆台面片生成器
    // ============================================================
    /**
     * 把剖面 (rs[], ys[]) 绕 Y 轴旋转成一圈四边形，逐顶点上色（平滑着色）。
     *
     * @param mode   法线朝向：MODE_OUT/IN/UP/DOWN
     * @param kind   着色方式：KIND_PLAIN/BOWL_TEX/INNER
     * @param bowlUV true = 柱面贴图 UV（u 按角度、v=0 在碗口）
     */
    private void lathe(Tessellator tes, float[] rs, float[] ys, int segs, int mode, int kind, float[] col,
        float alphaBase, boolean bowlUV, float time, float fade, float ox, float oy, float oz, float camX, float camY,
        float camZ) {
        int np = rs.length;
        float[] nr = new float[np], ny = new float[np];
        profileNormals(rs, ys, mode, nr, ny);

        tes.startDrawingQuads();
        tes.setBrightness(FULL_BRIGHT);
        for (int i = 0; i < np - 1; i++) {
            float r0 = rs[i], y0 = ys[i];
            float r1 = rs[i + 1], y1 = ys[i + 1];
            if (r0 <= 1e-5F && r1 <= 1e-5F) continue;

            for (int j = 0; j < segs; j++) {
                double a0 = 2 * Math.PI * j / segs;
                double a1 = 2 * Math.PI * (j + 1) / segs;
                double am = (a0 + a1) * 0.5;
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);

                if (bowlUV) {
                    // u = atan2(z,x)/2π；v = (y1 - y)/(y1 - y0) ← 贴图第 0 行在顶部，必须对应碗口
                    float u00 = ang(c0, s0), u01 = ang(c1, s1);
                    boolean seam = Math.abs(u01 - u00) > 0.5F;
                    if (seam) {
                        if (u00 < 0F) u00 += 1F;
                        if (u01 < 0F) u01 += 1F;
                    }
                    float va = (BOWL_RIM_Y - y0) / (BOWL_RIM_Y - BOWL_OUT_Y);
                    float vb = (BOWL_RIM_Y - y1) / (BOWL_RIM_Y - BOWL_OUT_Y);

                    shade(
                        kind,
                        col,
                        alphaBase,
                        fade,
                        nr[i] * c0,
                        ny[i],
                        nr[i] * s0,
                        ox + r0 * c0,
                        oy + y0,
                        oz + r0 * s0,
                        time,
                        camX,
                        camY,
                        camZ);
                    tes.setColorRGBA_F(OUT_R, OUT_G, OUT_B, OUT_A);
                    tes.addVertexWithUV(r0 * c0, y0, r0 * s0, u00, va);

                    shade(
                        kind,
                        col,
                        alphaBase,
                        fade,
                        nr[i] * c1,
                        ny[i],
                        nr[i] * s1,
                        ox + r0 * c1,
                        oy + y0,
                        oz + r0 * s1,
                        time,
                        camX,
                        camY,
                        camZ);
                    tes.setColorRGBA_F(OUT_R, OUT_G, OUT_B, OUT_A);
                    tes.addVertexWithUV(r0 * c1, y0, r0 * s1, u01, va);

                    shade(
                        kind,
                        col,
                        alphaBase,
                        fade,
                        nr[i + 1] * c1,
                        ny[i + 1],
                        nr[i + 1] * s1,
                        ox + r1 * c1,
                        oy + y1,
                        oz + r1 * s1,
                        time,
                        camX,
                        camY,
                        camZ);
                    tes.setColorRGBA_F(OUT_R, OUT_G, OUT_B, OUT_A);
                    tes.addVertexWithUV(r1 * c1, y1, r1 * s1, u01, vb);

                    shade(
                        kind,
                        col,
                        alphaBase,
                        fade,
                        nr[i + 1] * c0,
                        ny[i + 1],
                        nr[i + 1] * s0,
                        ox + r1 * c0,
                        oy + y1,
                        oz + r1 * s0,
                        time,
                        camX,
                        camY,
                        camZ);
                    tes.setColorRGBA_F(OUT_R, OUT_G, OUT_B, OUT_A);
                    tes.addVertexWithUV(r1 * c0, y1, r1 * s0, u00, vb);
                } else {
                    shade(
                        kind,
                        col,
                        alphaBase,
                        fade,
                        nr[i] * c0,
                        ny[i],
                        nr[i] * s0,
                        ox + r0 * c0,
                        oy + y0,
                        oz + r0 * s0,
                        time,
                        camX,
                        camY,
                        camZ);
                    tes.setColorRGBA_F(OUT_R, OUT_G, OUT_B, OUT_A);
                    tes.addVertex(r0 * c0, y0, r0 * s0);

                    shade(
                        kind,
                        col,
                        alphaBase,
                        fade,
                        nr[i] * c1,
                        ny[i],
                        nr[i] * s1,
                        ox + r0 * c1,
                        oy + y0,
                        oz + r0 * s1,
                        time,
                        camX,
                        camY,
                        camZ);
                    tes.setColorRGBA_F(OUT_R, OUT_G, OUT_B, OUT_A);
                    tes.addVertex(r0 * c1, y0, r0 * s1);

                    shade(
                        kind,
                        col,
                        alphaBase,
                        fade,
                        nr[i + 1] * c1,
                        ny[i + 1],
                        nr[i + 1] * s1,
                        ox + r1 * c1,
                        oy + y1,
                        oz + r1 * s1,
                        time,
                        camX,
                        camY,
                        camZ);
                    tes.setColorRGBA_F(OUT_R, OUT_G, OUT_B, OUT_A);
                    tes.addVertex(r1 * c1, y1, r1 * s1);

                    shade(
                        kind,
                        col,
                        alphaBase,
                        fade,
                        nr[i + 1] * c0,
                        ny[i + 1],
                        nr[i + 1] * s0,
                        ox + r1 * c0,
                        oy + y1,
                        oz + r1 * s0,
                        time,
                        camX,
                        camY,
                        camZ);
                    tes.setColorRGBA_F(OUT_R, OUT_G, OUT_B, OUT_A);
                    tes.addVertex(r1 * c0, y1, r1 * s0);
                }
            }
        }
        tes.draw();
    }

    /** 剖面 [(r,y)...] 的逐点 2D 单位法线，按 mode 统一朝向 */
    private static void profileNormals(float[] rs, float[] ys, int mode, float[] nr, float[] ny) {
        int np = rs.length;
        for (int i = 0; i < np; i++) {
            int a = Math.max(0, i - 1), b = Math.min(np - 1, i + 1);
            float dr = rs[b] - rs[a], dy = ys[b] - ys[a];
            float l = (float) Math.sqrt(dr * dr + dy * dy);
            float r_, y_;
            if (l < 1e-6F) {
                r_ = 0F;
                y_ = 1F;
            } else {
                r_ = dy / l;
                y_ = -dr / l;
            }
            if (mode == MODE_OUT && r_ < 0F) {
                r_ = -r_;
                y_ = -y_;
            } else if (mode == MODE_IN && r_ > 0F) {
                r_ = -r_;
                y_ = -y_;
            } else if (mode == MODE_UP && y_ < 0F) {
                r_ = -r_;
                y_ = -y_;
            } else if (mode == MODE_DOWN && y_ > 0F) {
                r_ = -r_;
                y_ = -y_;
            }
            nr[i] = r_;
            ny[i] = y_;
        }
    }

    /** 角度 → 柱面 u（-0.5..0.5） */
    private static float ang(float c, float s) {
        return (float) (Math.atan2(s, c) / (2 * Math.PI));
    }

    private static float OUT_R, OUT_G, OUT_B, OUT_A;
    /** 当前模型原点（renderTileEntityAt 的 oy，相机相对坐标）：用来把 wy 还原成本地高度 */
    private static float ORIGIN_Y = 0F;

    private static void shade(int kind, float[] col, float alphaBase, float fade, float nx, float ny, float nz,
        float wx, float wy, float wz, float time, float camX, float camY, float camZ) {
        float vx = -wx, vy = -wy, vz = -wz;
        float vl = (float) Math.sqrt(vx * vx + vy * vy + vz * vz);
        if (vl < 1e-6F) vl = 1e-6F;
        float ndv = Math.abs(nx * vx + ny * vy + nz * vz) / vl;
        float fres = (float) Math.pow(1F - ndv, 2.4);
        float lam = Math.max(0F, nx * LX + ny * LY + nz * LZ);
        float ly = wy - ORIGIN_Y; // 模型本地高度（0 = 碗底），不能直接用相机相对的 wy
        float scan = 0.5F + 0.5F * (float) Math.sin(ly * 7.0F - time * 2.6F);

        float r, g, b, a;
        switch (kind) {
            case KIND_BOWL_TEX: {
                // 贴图负责底色和鲸鱼，明暗/边缘光/扫描线逐顶点算（只改亮度，不改不透明度）
                float sh = clamp(0.62F + 0.40F * lam + 0.24F * fres, 0F, 1F) * (0.94F + 0.10F * scan);
                r = col[0] * sh;
                g = col[1] * sh;
                b = col[2] * sh;
                a = fade;
                break;
            }
            case KIND_INNER: {
                // 碗内壁：越靠碗口越亮（外面的光打进来），越深越暗
                float t = clamp((ly - BOWL_IN_Y) / (BOWL_RIM_Y + 0.07F - BOWL_IN_Y), 0F, 1F);
                float k = 0.62F + 0.36F * (float) Math.pow(t, 1.2F);
                r = col[0] * (k + 0.20F * fres);
                g = col[1] * (k + 0.20F * fres);
                b = col[2] * (k + 0.20F * fres);
                a = fade;
                break;
            }
            default: {
                float sh = clamp(0.62F + 0.42F * lam + 0.28F * fres, 0F, 1F);
                r = col[0] * sh * (0.86F + 0.20F * scan);
                g = col[1] * sh * (0.86F + 0.20F * scan);
                b = col[2] * sh * (0.86F + 0.20F * scan);
                a = alphaBase + 0.18F * fres;
                break;
            }
        }
        OUT_R = clamp(r, 0F, 1F);
        OUT_G = clamp(g, 0F, 1F);
        OUT_B = clamp(b, 0F, 1F);
        OUT_A = clamp(a, 0F, 1F) * fade;
    }

    private static float outerR(float y) {
        float t = clamp((y - BOWL_OUT_Y) / (BOWL_RIM_Y - BOWL_OUT_Y), 0F, 1F);
        return BOWL_FOOT + (BOWL_TOP_R - BOWL_FOOT) * (float) Math.pow(Math.sin(t * Math.PI * 0.5F), 0.7F);
    }

    private static float innerR(float y) {
        float t = clamp((y - BOWL_IN_Y) / (BOWL_RIM_Y + 0.08F - BOWL_IN_Y), 0F, 1F);
        return INNER_BOT + (INNER_RIM - INNER_BOT) * (float) Math.pow(Math.sin(t * Math.PI * 0.5F), 0.7F);
    }

    private static float clamp(float v, float a, float b) {
        return v < a ? a : (v > b ? b : v);
    }

    private static float smooth(float t) {
        t = clamp(t, 0F, 1F);
        return t * t * (3F - 2F * t);
    }

    /** 添饭时略微冲过头再回落，有点「堆上去」的手感 */
    private static float easeOutBack(float t, float s) {
        t = clamp(t, 0F, 1F) - 1F;
        return 1F + t * t * ((s + 1F) * t + s);
    }
}
