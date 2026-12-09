package com.example.nieblafog;

import com.mojang.blaze3d.shaders.FogShape;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = NieblaFog.MODID, value = Dist.CLIENT)
public class FogHandler {

    private static boolean active(Camera camera) {
        FogState s = ClientFogState.get();
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || !s.enabled) return false;
        if (!level.dimensionType().hasSkyLight()) return false; // solo overworld
        if (camera.getFluidInCamera() != FogType.NONE) return false;
        Entity e = camera.getEntity();
        if (e instanceof LivingEntity le
                && (le.hasEffect(MobEffects.BLINDNESS) || le.hasEffect(MobEffects.DARKNESS))) {
            return false;
        }
        return !s.onlyRain || level.isRaining();
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        if (!active(event.getCamera())) return;
        FogState s = ClientFogState.get();
        float start = (float) s.start;
        float end = (float) s.end;
        if (event.getMode() == FogRenderer.FogMode.FOG_SKY) {
            end = Math.min(end, 80.0F);
        }
        event.setNearPlaneDistance(Math.min(start, end - 1.0F));
        event.setFarPlaneDistance(end);
        event.setFogShape(FogShape.SPHERE);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (!active(event.getCamera())) return;
        FogState s = ClientFogState.get();
        ClientLevel level = Minecraft.getInstance().level;
        float f = Math.min(1.0F, level.getSkyDarken((float) event.getPartialTick()) / 0.7F);
        event.setRed(s.red / 255.0F * f);
        event.setGreen(s.green / 255.0F * f);
        event.setBlue(s.blue / 255.0F * f);
    }

    // Al salir de un mundo/servidor no arrastramos la niebla al siguiente
    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientFogState.reset();
    }
}
