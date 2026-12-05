package dev.merlia.viltrumitex;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Costume selection menu (default key: C). */
public class CostumeScreen extends Screen {
	public CostumeScreen() {
		super(Component.translatable("screen.viltrumitex.costume"));
	}

	@Override
	protected void init() {
		int w = 220;
		int x = this.width / 2 - w / 2;
		int y = this.height / 2 - 62;

		Button title = Button.builder(this.title, b -> { }).bounds(x, y, w, 20).build();
		title.active = false;
		this.addRenderableWidget(title);

		this.addRenderableWidget(Button.builder(Component.translatable("costume.viltrumitex.omni"),
				b -> pick(PowerManager.COSTUME_OMNI)).bounds(x, y + 30, w, 20).build());
		this.addRenderableWidget(Button.builder(Component.translatable("costume.viltrumitex.invincible"),
				b -> pick(PowerManager.COSTUME_INVINCIBLE)).bounds(x, y + 56, w, 20).build());
		this.addRenderableWidget(Button.builder(Component.translatable("costume.viltrumitex.none"),
				b -> pick(PowerManager.COSTUME_NONE)).bounds(x, y + 82, w, 20).build());
		this.addRenderableWidget(Button.builder(Component.translatable("gui.done"),
				b -> this.onClose()).bounds(x, y + 112, w, 20).build());
	}

	private void pick(int action) {
		ClientPlayNetworking.send(new ActionPayload(action));
		this.onClose();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
