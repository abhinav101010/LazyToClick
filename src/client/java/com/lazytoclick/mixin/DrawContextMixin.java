package com.lazytoclick.mixin;

import com.lazytoclick.detection.GreenHighlightDetector;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Observes rectangle draws only. No rendering is modified and no GL state is read.
 */
@Mixin(DrawContext.class)
public abstract class DrawContextMixin {
    @Inject(method = "fill(IIIIII)V", at = @At("HEAD"), require = 0)
    private void lazytoclick$captureFill(int x1, int y1, int x2, int y2, int z, int color, CallbackInfo ci) {
        GreenHighlightDetector.recordDraw(x1, y1, x2, y2, color);
    }

    @Inject(method = "fill(IIIII)V", at = @At("HEAD"), require = 0)
    private void lazytoclick$captureFillNoZ(int x1, int y1, int x2, int y2, int color, CallbackInfo ci) {
        GreenHighlightDetector.recordDraw(x1, y1, x2, y2, color);
    }

    @Inject(method = "fill(Lnet/minecraft/client/render/RenderLayer;IIIIII)V", at = @At("HEAD"), require = 0)
    private void lazytoclick$captureLayerFill(RenderLayer layer, int x1, int y1, int x2, int y2, int z, int color, CallbackInfo ci) {
        GreenHighlightDetector.recordDraw(x1, y1, x2, y2, color);
    }

    @Inject(method = "fill(Lnet/minecraft/client/render/RenderLayer;IIIII)V", at = @At("HEAD"), require = 0)
    private void lazytoclick$captureLayerFillNoZ(RenderLayer layer, int x1, int y1, int x2, int y2, int color, CallbackInfo ci) {
        GreenHighlightDetector.recordDraw(x1, y1, x2, y2, color);
    }

    @Inject(method = "fillGradient(IIIIIII)V", at = @At("HEAD"), require = 0)
    private void lazytoclick$captureGradient(int x1, int y1, int x2, int y2, int startColor, int endColor, int z, CallbackInfo ci) {
        GreenHighlightDetector.recordDraw(x1, y1, x2, y2, startColor);
        GreenHighlightDetector.recordDraw(x1, y1, x2, y2, endColor);
    }

    @Inject(method = "fillGradient(Lnet/minecraft/client/render/RenderLayer;IIIIIII)V", at = @At("HEAD"), require = 0)
    private void lazytoclick$captureLayerGradient(RenderLayer layer, int x1, int y1, int x2, int y2, int startColor, int endColor, int z, CallbackInfo ci) {
        GreenHighlightDetector.recordDraw(x1, y1, x2, y2, startColor);
        GreenHighlightDetector.recordDraw(x1, y1, x2, y2, endColor);
    }
}
