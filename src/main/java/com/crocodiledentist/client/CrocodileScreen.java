package com.crocodiledentist.client;

import com.crocodiledentist.block.CrocodileToyBlockEntity;
import com.crocodiledentist.game.CrocodileGameState;
import com.crocodiledentist.game.CrocodileToothHitbox;
import com.crocodiledentist.network.CrocodileNetworkHandler;
import com.crocodiledentist.network.PressToothPacket;
import com.crocodiledentist.network.ViewPacket;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Lighting;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix4f;

import java.util.UUID;

/**
 * Toy GUI: a big 3D crocodile with its mouth wide open. Teeth are picked by projecting each tooth's
 * 3D position through the exact matrix used to draw the model. While a bite is happening the model is
 * hidden so players can watch the real crocodile in the world (the screen stays open and the model
 * comes back by itself when the toy is READY again - no need to reopen).
 */
public class CrocodileScreen extends Screen {
    private static final float S = 230F;          // pixels per model unit
    private static final float GUI_MOUTH = 66F;

    private final BlockPos pos;
    private int hover = -1;
    private int ticks = 0;

    public CrocodileScreen(BlockPos pos) {
        super(Component.translatable("gui.crocodiledentist.title"));
        this.pos = pos;
    }

    private CrocodileToyBlockEntity be() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.getBlockEntity(pos) instanceof CrocodileToyBlockEntity b) return b;
        return null;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        super.init();
        CrocodileNetworkHandler.CHANNEL.sendToServer(new ViewPacket(pos, true));
    }

    @Override
    public void tick() {
        super.tick();
        Minecraft mc = Minecraft.getInstance();
        CrocodileToyBlockEntity be = be();
        if (be == null || mc.player == null || mc.player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) > 100) {
            onClose();
            return;
        }
        if (++ticks % 40 == 0) CrocodileNetworkHandler.CHANNEL.sendToServer(new ViewPacket(pos, true)); // heartbeat
    }

    @Override
    public void removed() {
        CrocodileNetworkHandler.CHANNEL.sendToServer(new ViewPacket(pos, false));
        super.removed();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        CrocodileToyBlockEntity be = be();
        if (be == null) return;
        CrocodileGameState st = be.getState();
        boolean spectate = st.isLocked();

        if (!spectate) {
            this.renderBackground(g);
            drawModel(g, be, mx, my, pt, st);
        } else {
            hover = -1;
        }

        g.drawCenteredString(this.font, this.title, this.width / 2, 14, 0xFFFFFF);
        if (spectate) {
            Component banner = st == CrocodileGameState.RESETTING
                    ? Component.translatable("gui.crocodiledentist.resetting")
                    : Component.translatable("gui.crocodiledentist.gameover", victimName(be));
            g.drawCenteredString(this.font, banner, this.width / 2, 34, 0xFF5555);
        } else {
            g.drawCenteredString(this.font, Component.translatable("gui.crocodiledentist.hint"), this.width / 2, 30, 0xFFFF55);
            g.drawCenteredString(this.font, Component.translatable("gui.crocodiledentist.progress",
                    be.getPressedCount(), CrocodileToothHitbox.COUNT), this.width / 2, 44, 0xAAAAAA);
        }
        g.drawCenteredString(this.font, Component.translatable("gui.crocodiledentist.close"), this.width / 2, this.height - 16, 0x777777);
        super.render(g, mx, my, pt);
    }

    private void drawModel(GuiGraphics g, CrocodileToyBlockEntity be, int mx, int my, float pt, CrocodileGameState st) {
        CrocodileAnimation.Pose pose = CrocodileAnimation.compute(be, pt);
        CrocodileModel.State m = pose.model;
        m.mouthDeg = GUI_MOUTH;
        m.eyeScale = 1F; m.pupilScale = 1F;

        g.flush();
        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(this.width / 2F + 6F, this.height * 0.66F, 150F);
        ps.scale(S, -S, S);                       // model is y-up, the GUI is y-down
        ps.mulPose(Axis.XP.rotationDegrees(30F)); // look down into the mouth
        ps.mulPose(Axis.YP.rotationDegrees(-16F));
        ps.translate(0F, -0.05F, -0.12F);
        Matrix4f root = new Matrix4f(ps.last().pose());

        hover = st.acceptsPresses() ? CrocodileToothHitbox.pick(root, mx, my, S) : -1;
        if (hover >= 0 && be.isPressed(hover)) hover = -1;
        m.hover = hover;

        RenderSystem.enableDepthTest();
        Lighting.setupForEntityInInventory();
        MultiBufferSource.BufferSource bs = g.bufferSource();
        VertexConsumer vc = bs.getBuffer(RenderType.entityCutoutNoCull(CrocodileModel.TEXTURE));
        CrocodileModel.render(ps, vc, 0xF000F0, OverlayTexture.NO_OVERLAY, m);
        bs.endBatch();
        ps.popPose();
        Lighting.setupFor3DItems();
        RenderSystem.clear(256, Minecraft.ON_OSX); // clear depth so the text drawn next isn't hidden
    }

    private Component victimName(CrocodileToyBlockEntity be) {
        UUID id = be.getVictim();
        Minecraft mc = Minecraft.getInstance();
        if (id != null && mc.level != null) {
            Player p = mc.level.getPlayerByUUID(id);
            if (p != null) return p.getDisplayName();
        }
        return Component.literal("?");
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        CrocodileToyBlockEntity be = be();
        if (button == 0 && be != null && hover >= 0 && be.getState().acceptsPresses() && !be.isPressed(hover)) {
            CrocodileNetworkHandler.CHANNEL.sendToServer(new PressToothPacket(pos, hover));
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }
}
