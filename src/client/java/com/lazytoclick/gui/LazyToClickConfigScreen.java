package com.lazytoclick.gui;

import com.lazytoclick.config.ConfigManager;
import com.lazytoclick.config.DelayUnit;
import com.lazytoclick.config.LazyToClickConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

public class LazyToClickConfigScreen extends Screen {
    private final Screen parent;

    public LazyToClickConfigScreen(Screen parent) {
        super(Text.translatable("screen.lazytoclick.config.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        LazyToClickConfig config = ConfigManager.get();
        int centerX = this.width / 2;
        int y = 60;

        addDrawableChild(CyclingButtonWidget.onOffBuilder(config.isEnabled())
                .build(centerX - 150, y, 300, 20, Text.literal("Automation"), (btn, value) -> {
                    config.setEnabled(value);
                    ConfigManager.save();
                }));

        y += 32;
        addDrawableChild(new DelaySlider(centerX - 150, y, 300, 20, config.getDelay()));

        y += 32;
        addDrawableChild(CyclingButtonWidget.<DelayUnit>builder(value -> Text.literal(value.getDisplayName()))
                .values(DelayUnit.values())
                .initially(config.getDelayUnit())
                .build(centerX - 150, y, 300, 20, Text.literal("Delay Unit"), (btn, value) -> {
                    config.setDelayUnit(value);
                    ConfigManager.save();
                }));

        y += 40;
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), btn -> close())
                .dimensions(centerX - 150, y, 300, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 20, 0xFFFFFF);
    }

    @Override
    public void close() {
        ConfigManager.save();
        MinecraftClient.getInstance().setScreen(parent);
    }

    private static class DelaySlider extends SliderWidget {
        DelaySlider(int x, int y, int width, int height, int value) {
            super(x, y, width, height, Text.literal("Click Delay: " + value + " ticks"), (value - 1) / 99.0);
        }

        @Override
        protected void updateMessage() {
            setMessage(Text.literal("Click Delay: " + getDelay()));
        }

        @Override
        protected void applyValue() {
            ConfigManager.get().setDelay(getDelay());
            ConfigManager.save();
        }

        private int getDelay() {
            return 1 + (int) Math.round(this.value * 99.0);
        }
    }
}
