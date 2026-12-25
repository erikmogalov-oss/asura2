package asura.client.alt;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class AltManagerScreen extends Screen {
	private final Screen parent;
	private EditBox nameBox;

	public AltManagerScreen(Screen parent) {
		super(Component.literal("Alt Manager"));
		this.parent = parent;
		AltManager.load();
	}

	@Override
	protected void init() {
		int center = width / 2;
		nameBox = new EditBox(font, center - 140, 45, 280, 20, Component.literal("Username"));
		nameBox.setMaxLength(16);
		nameBox.setHint(Component.literal("Minecraft username"));
		addRenderableWidget(nameBox);
		addRenderableWidget(Button.builder(Component.literal("Add"), button -> {
			if (AltManager.add(nameBox.getValue())) {
				nameBox.setValue("");
			}
		}).bounds(center + 145, 45, 55, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Done"), button -> onClose())
			.bounds(center - 75, height - 35, 150, 20).build());
		int y = 78;
		for (String alt : AltManager.all()) {
			final String current = alt;
			addRenderableWidget(Button.builder(Component.literal("Select"), button -> {
				AltManager.select(current);
				minecraft.setScreen(new AltManagerScreen(parent));
			}).bounds(center + 15, y, 65, 20).build());
			addRenderableWidget(Button.builder(Component.literal("Delete"), button -> {
				AltManager.remove(current);
				minecraft.setScreen(new AltManagerScreen(parent));
			}).bounds(center + 85, y, 65, 20).build());
			y += 25;
		}
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		renderBackground(graphics, mouseX, mouseY, delta);
		int center = width / 2;
		graphics.drawCenteredString(font, title, center, 20, 0xFFFFFFFF);
		graphics.drawCenteredString(font, Component.literal("Local profiles"), center, 32, 0xFFAAAAAA);

		int y = 78;
		for (String alt : AltManager.all()) {
			boolean active = alt.equals(AltManager.selected());
			int color = active ? 0xFF55FF55 : 0xFFFFFFFF;
			graphics.drawString(font, active ? "● " + alt : "○ " + alt, center - 120, y + 6, color);
			y += 25;
		}
		super.render(graphics, mouseX, mouseY, delta);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
