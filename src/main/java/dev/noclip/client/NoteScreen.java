package dev.noclip.client;

import dev.noclip.Noclip;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** A piece of paper. */
class NoteScreen extends Screen {
    private static final ResourceLocation PAPER = Noclip.id("textures/gui/paper.png"); private final int n; NoteScreen(int n) { super(Component.translatable("item.noclip.torn_note")); this.n = n; }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void render(GuiGraphics g, int mx, int my, float pt) { super.render(g, mx, my, pt); int w = 190, h = 230, x = (width - w) / 2, y = (height - h) / 2; g.blit(PAPER, x, y, w, h, 0, 0, 512, 620, 512, 620); int ty = y + 26; for (String par : (n >= 100 ? Component.translatable("noclip.number", Component.translatable("noclip.nth." + (n / 10 - 10)), n % 10) : Component.translatable("noclip.note." + n)).getString().split("\n")) { for (var l : font.split(Component.literal(par), w - 44)) { g.drawString(font, l, x + 22, ty, 0xFF2B2622, false); ty += 10; } ty += 4; } }
}
