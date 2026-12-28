package dev.noclip.client;

import dev.noclip.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;

/** The keys of a payphone. */
class DialScreen extends Screen {
    private final String known; private String typed = ""; private int tone; DialScreen(String known) { super(Component.translatable("noclip.dial")); this.known = known; }
    @Override public boolean isPauseScreen() { return false; }
    @Override protected void init() { String k = "123456789*0#"; for (int i = 0; i < 12; i++) { char c = k.charAt(i); addRenderableWidget(Button.builder(Component.literal(String.valueOf(c)), b -> press(c)).bounds(width / 2 - 47 + i % 3 * 32, height / 2 - 34 + i / 3 * 24, 30, 22).build()); } }
    private void press(char c) { if (typed.length() >= 5) return; minecraft.getSoundManager().play(SimpleSoundInstance.forUI(Noclip.SOUND.get("click").get(), 1.1F + (c & 7) * .05F, .7F)); typed += c; if (typed.length() == 5) { net.neoforged.neoforge.network.PacketDistributor.sendToServer(new Net.Number(typed)); onClose(); } }
    @Override public boolean charTyped(char c, int m) { if (c >= '0' && c <= '9') { press(c); return true; } return super.charTyped(c, m); }
    @Override public boolean keyPressed(int k, int s, int m) { if (k == 259 && !typed.isEmpty()) { typed = typed.substring(0, typed.length() - 1); return true; } return super.keyPressed(k, s, m); }
    @Override public void tick() { if (tone-- <= 0 && typed.isEmpty()) { tone = 72; minecraft.getSoundManager().play(SimpleSoundInstance.forUI(Noclip.SOUND.get("dial_tone").get(), 1, .35F)); } }
    @Override public void removed() { minecraft.getSoundManager().stop(Noclip.id("dial_tone"), null); }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { g.fill(0, 0, width, height, 0x90000000); int x = width / 2 - 62, y = height / 2 - 78; g.fill(x, y, x + 124, y + 150, 0xF0191A1C); g.fill(x + 1, y + 1, x + 123, y + 149, 0xF02A2C2F); g.fill(x + 14, y + 12, x + 110, y + 34, 0xFF0C120D); }
    @Override public void render(GuiGraphics g, int mx, int my, float pt) { super.render(g, mx, my, pt); StringBuilder b = new StringBuilder(typed); while (b.length() < 5) b.append('_'); String s = b.toString().replace("", " ").trim(); g.drawString(font, s, (width - font.width(s)) / 2, height / 2 - 59, 0xFF7CE08A, false); g.drawCenteredString(font, Component.translatable("noclip.dial.known", known), width / 2, height / 2 + 78, 0xFFB8B2A0); }
}
