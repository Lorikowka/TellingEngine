package com.storyengine.interaction.client.hint.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.storyengine.StoryEngineMod;
import com.storyengine.client.MenuCustomizationConfig;
import com.storyengine.interaction.client.hint.InteractionHintState;
import com.storyengine.interaction.client.hint.TriggerHintClientState;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = StoryEngineMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class InteractionCrosshairMarker {

    /** Диаметр маркера почти с ширину блока, как у полноценной world-подсказки. */
    private static final float OUTER = 0.50f;
    private static final float CORE = 0.12f;

    private InteractionCrosshairMarker() {
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null) {
            return;
        }
        if (!MenuCustomizationConfig.interactionHintEnabled()) {
            return;
        }

        Vec3 aimedStatePos = InteractionHintState.getAimedPos();
        Vec3 aimedHudPos = InteractionHintHud.getDisplayedTargetPos();
        String aimedAction = InteractionHintState.getAimedAction();
        // HUD хранит последнюю позицию ещё на время fade-out. Она не должна
        // превращать уже сломанный блок в бессрочный world-маркер.
        boolean hasLiveAimedTarget = TriggerHintClientState.hasActive()
                || aimedStatePos != null
                || (aimedAction != null && !aimedAction.isEmpty());
        Vec3 aimedTarget = hasLiveAimedTarget
                ? (aimedHudPos != null ? aimedHudPos : aimedStatePos)
                : null;

        List<Vec3> nearbyTargets = InteractionHintState.getNearbyTargets();
        ArrayList<Vec3> toRender = new ArrayList<Vec3>();
        if (nearbyTargets != null) {
            for (Vec3 v : nearbyTargets) {
                if (v != null) {
                    toRender.add(v);
                }
            }
        }
        if (aimedTarget != null) {
            boolean has = false;
            for (Vec3 v : toRender) {
                if (v.distanceToSqr(aimedTarget) < 1.0E-4) {
                    has = true;
                    break;
                }
            }
            if (!has) {
                toRender.add(aimedTarget);
            }
        }

        if (toRender.isEmpty()) {
            return;
        }

        Camera camera = event.getCamera();
        Vec3 camPos = camera.getPosition();
        float anim = InteractionHintHud.getAnim();

        int idleArgb = MenuCustomizationConfig.hintMarker();
        int aimedArgb = MenuCustomizationConfig.hintMarkerAimed();
        // Idle-кольцо всегда должно читаться в радиусе, даже если старый
        // конфиг содержит слишком прозрачное значение альфа-канала.
        float idleA = Math.max(0.55f, ((idleArgb >>> 24) & 0xFF) / 255.0f);
        float aimA0 = ((aimedArgb >>> 24) & 0xFF) / 255.0f;

        PoseStack poseStack = event.getPoseStack();

        // Центр цели находится внутри блока. Обычный depth-test в таком случае
        // прячет billboard за его гранью, из-за чего кольцо выглядело так,
        // будто вообще не рисуется.
        RenderSystem.disableDepthTest();

        for (Vec3 target : toRender) {
            if (target == null) {
                continue;
            }
            boolean isAimed = aimedTarget != null && target.distanceToSqr(aimedTarget) < 1.0E-4;

            poseStack.pushPose();
            poseStack.translate(target.x - camPos.x, target.y - camPos.y, target.z - camPos.z);
            poseStack.mulPose(camera.rotation());

            if (isAimed) {
                float rA = Mth.clamp(0.5f + anim * 0.5f, 0f, 1f) * aimA0;
                float dA = anim * aimA0;
                FocusRingDrawer.draw(poseStack, OUTER, CORE * (0.4f + anim * 0.6f), rA, dA,
                        true, aimedArgb, aimedArgb);
            } else {
                FocusRingDrawer.draw(poseStack, OUTER, CORE, idleA, idleA * 0.4f,
                        false, idleArgb, idleArgb);
            }

            poseStack.popPose();
        }

        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
