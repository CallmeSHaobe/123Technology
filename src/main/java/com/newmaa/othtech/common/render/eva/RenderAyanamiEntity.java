package com.newmaa.othtech.common.render.eva;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;
import net.minecraftforge.client.MinecraftForgeClient;

import org.lwjgl.opengl.GL11;

import com.newmaa.othtech.client.AyanamiDialogueClient;
import com.newmaa.othtech.common.entity.EntityAyanami;
import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiAction;
import com.newmaa.othtech.common.item.itemWeapons.ItemLonginus;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderAyanamiEntity extends Render {

    // Display scale for a hand prop, without changing the player or projectile model.
    private static final float HELD_LONGINUS_LENGTH = 2.15F * 3F;

    private static final float BODY_SCALE = EntityAyanami.BODY_SCALE;

    public RenderAyanamiEntity() {
        shadowSize = 0.4025F * BODY_SCALE; // World-space radius of the full-size character.
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTick) {
        if (entity.isInvisible()) return;
        EntityAyanami npc = (EntityAyanami) entity;
        boolean talking = npc.isInDialogue();
        float bodyYaw = talking ? interpolateAngle(npc.prevRotationYaw, npc.rotationYaw, partialTick)
            : interpolateAngle(npc.prevRenderYawOffset, npc.renderYawOffset, partialTick);
        float headYaw = interpolateAngle(npc.prevRotationYawHead, npc.rotationYawHead, partialTick);
        float aimYaw = -MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(headYaw - bodyYaw), -45, 45);
        float aimPitch = -MathHelper.clamp_float(lerp(npc.prevRotationPitch, npc.rotationPitch, partialTick), -25, 25);
        float swingAmount = lerp(npc.prevLimbSwingAmount, npc.limbSwingAmount, partialTick);
        ItemStack heldItem = npc.getHeldItem();
        AyanamiAction action = npc.getAction();
        if (heldItem != null && action == AyanamiAction.WAVE) {
            action = AyanamiAction.STANDING;
        }
        long elapsed = npc.worldObj.getTotalWorldTime() - npc.getActionStartTick();
        float modelYaw = 180 - bodyYaw;
        int downedTicks = npc.getDownedTicksElapsed();
        // Do not gate horizontal interpolation on onGround: the tracking client may not have a reliable value.
        float phase = npc.getWalkPhase(partialTick);
        float weight = talking || action.isOneShot() || action.isQuiet() || downedTicks >= 0 || npc.deathTime > 0 ? 0
            : AyanamiWalk.weight(swingAmount);
        if (action.isQuiet()) {
            // Keep the authored head and pupil tracks while the server owns this stationary loop.
            aimYaw = aimPitch = 0;
            elapsed = Math.max(0L, elapsed) % AyanamiAction.QUIET_TICKS;
        }
        // Watcher changes are sent even between movement updates. Interpolate within the reported tick.
        float downTime = downedTicks < 0 ? -1
            : Math.min(EntityAyanami.DOWNED_TICKS, downedTicks + MathHelper.clamp_float(partialTick, 0, 1));
        if (action.isRecovery()) {
            // The synchronized knockdown clock also survives saves and a blocked rise under a low ceiling.
            elapsed = downedTicks - (action == AyanamiAction.RISE ? EntityAyanami.RISE_START_TICK : 0);
        }
        // Lose focus early in the fall, and recover it near the end of getting up.
        float unfocused = downTime < 0 ? 0
            : smooth(downTime / 4F) * (1 - smooth((downTime - (EntityAyanami.DOWNED_TICKS - 6)) / 6F));
        RenderAyanamiRig.Gaze gaze = unfocused == 1 || action.isQuiet() ? null : gazeTarget(npc, modelYaw, partialTick);
        float eyeClosure = unfocused == 1 ? 0 : npc.getEyeClosure(partialTick) * (1 - unfocused);

        AyanamiDialogueClient.Speech line = downedTicks < 0 ? AyanamiDialogueClient.visibleSpeechFor(npc) : null;
        bindEntityTexture(npc);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y, z);
            // The OBJ's face is toward -Z; Minecraft yaw zero faces +Z.
            GL11.glRotatef(modelYaw, 0, 1, 0);
            GL11.glScalef(BODY_SCALE, BODY_SCALE, BODY_SCALE);
            if (downedTicks < 0 && npc.deathTime > 0) {
                float fall = MathHelper.sqrt_float(Math.max(0, (npc.deathTime + partialTick - 1) / 20F * 1.6F));
                GL11.glRotatef(Math.min(1, fall) * 90, 0, 0, 1);
            }
            RenderAyanamiModel.render(
                action,
                elapsed,
                partialTick,
                phase,
                weight,
                aimYaw,
                aimPitch,
                gaze,
                eyeClosure,
                unfocused,
                line == null ? -1 : line.speechTick(partialTick),
                heldItem == null || action.isRecovery() || action.isQuiet() ? null
                    : () -> renderHeldItem(npc, heldItem));
        } finally {
            GL11.glPopMatrix();
        }
        if (line != null) RenderAyanamiSpeechBubble.render(npc, line.text, x, y, z);
    }

    private void renderHeldItem(EntityAyanami npc, ItemStack stack) {
        Item item = stack.getItem();
        if (item == null) return;
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT
                | GL11.GL_TEXTURE_BIT
                | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_TRANSFORM_BIT);
        try {
            // Keep items at their own size after positioning the socket in model space.
            GL11.glScalef(1F / BODY_SCALE, 1F / BODY_SCALE, 1F / BODY_SCALE);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_NORMALIZE);
            if (item instanceof ItemLonginus) {
                GL11.glRotatef(RenderAyanamiRig.LONGINUS_GRIP_PITCH, 1, 0, 0);
                RenderLonginusModel.render(HELD_LONGINUS_LENGTH, RenderLonginusModel.GRIP_Y);
                return;
            }
            // Convert the Y-up OBJ hand into vanilla's held-item basis, then use the usual equip transforms.
            GL11.glRotatef(180, 0, 0, 1);
            GL11.glScalef(0.82F, 0.82F, 0.82F);
            IItemRenderer custom = MinecraftForgeClient.getItemRenderer(stack, IItemRenderer.ItemRenderType.EQUIPPED);
            boolean customBlock = custom != null && custom.shouldUseRenderHelper(
                IItemRenderer.ItemRenderType.EQUIPPED,
                stack,
                IItemRenderer.ItemRendererHelper.BLOCK_3D);
            if (item instanceof ItemBlock && (customBlock || RenderBlocks.renderItemIn3d(
                Block.getBlockFromItem(item)
                    .getRenderType()))) {
                GL11.glTranslatef(0, 0.1875F, -0.3125F);
                GL11.glRotatef(20, 1, 0, 0);
                GL11.glRotatef(45, 0, 1, 0);
                GL11.glScalef(-0.375F, -0.375F, 0.375F);
            } else if (item == Items.bow) {
                GL11.glTranslatef(0, 0.125F, 0.3125F);
                GL11.glRotatef(-20, 0, 1, 0);
                renderToolBasis();
            } else if (item.isFull3D()) {
                if (item.shouldRotateAroundWhenRendering()) {
                    GL11.glRotatef(180, 0, 0, 1);
                    GL11.glTranslatef(0, -0.125F, 0);
                }
                GL11.glTranslatef(0, 0.1875F, 0);
                renderToolBasis();
            } else {
                GL11.glTranslatef(0.25F, 0.1875F, -0.1875F);
                GL11.glScalef(0.375F, 0.375F, 0.375F);
                GL11.glRotatef(60, 0, 1, 0);
                GL11.glRotatef(-90, 1, 0, 0);
                GL11.glRotatef(20, 0, 0, 1);
            }
            int passes = item.requiresMultipleRenderPasses() ? item.getRenderPasses(stack.getItemDamage()) : 1;
            for (int pass = 0; pass < passes; pass++) {
                int rgb = item.getColorFromItemStack(stack, pass);
                GL11.glColor4f((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F, 1);
                renderManager.itemRenderer.renderItem(npc, stack, pass);
            }
        } finally {
            GL11.glPopAttrib();
        }
    }

    private static void renderToolBasis() {
        GL11.glScalef(0.625F, -0.625F, 0.625F);
        GL11.glRotatef(-100, 1, 0, 0);
        GL11.glRotatef(45, 0, 1, 0);
    }

    private static RenderAyanamiRig.Gaze gazeTarget(EntityAyanami npc, float modelYaw, float partialTick) {
        EntityPlayer target = npc.getFocusedPlayer();
        if (target == null || target.isPlayerSleeping() || npc.deathTime > 0) return null;
        double x = lerp(target.lastTickPosX - npc.lastTickPosX, target.posX - npc.posX, partialTick);
        double y = lerp(target.lastTickPosY - npc.lastTickPosY, target.posY - npc.posY, partialTick);
        double z = lerp(target.lastTickPosZ - npc.lastTickPosZ, target.posZ - npc.posZ, partialTick);
        // Local and remote 1.7.10 player entities store different posY and default eye heights.
        y += 1.62F - target.yOffset + (target.getEyeHeight() - target.getDefaultEyeHeight());
        return RenderAyanamiRig.Gaze.fromWorldOffset(x / BODY_SCALE, y / BODY_SCALE, z / BODY_SCALE, modelYaw);
    }

    private static float smooth(float t) {
        t = MathHelper.clamp_float(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static double lerp(double from, double to, float t) {
        return from + (to - from) * t;
    }

    private static float lerp(float from, float to, float t) {
        return from + (to - from) * t;
    }

    private static float interpolateAngle(float from, float to, float t) {
        return from + MathHelper.wrapAngleTo180_float(to - from) * t;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return RenderAyanamiModel.TEXTURE;
    }
}
