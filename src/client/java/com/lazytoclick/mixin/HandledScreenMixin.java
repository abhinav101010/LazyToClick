package com.lazytoclick.mixin;

import com.lazytoclick.gui.HandledScreenAccessor;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Exposes the screen origin so detector coordinates can be mapped to exact slots. */
@Mixin(HandledScreen.class)
public abstract class HandledScreenMixin implements HandledScreenAccessor {
    @Shadow protected int x;
    @Shadow protected int y;

    @Override
    public int lazytoclick$getX() {
        return this.x;
    }

    @Override
    public int lazytoclick$getY() {
        return this.y;
    }
}
