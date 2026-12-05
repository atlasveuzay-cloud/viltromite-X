package dev.merlia.viltrumitex;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class ViltrumiteXClient implements ClientModInitializer {
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(ViltrumiteX.id("main"));

	private static KeyMapping key(String name, int keyCode) {
		return KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.viltrumitex." + name, InputConstants.Type.KEYBOARD, keyCode, CATEGORY));
	}

	private final KeyMapping toggleKey = key("toggle", InputConstants.KEY_G);
	private final KeyMapping flightKey = key("flight", InputConstants.KEY_R);
	private final KeyMapping punchKey = key("punch", InputConstants.KEY_F);
	private final KeyMapping slamKey = key("slam", InputConstants.KEY_V);
	private final KeyMapping speedKey = key("speed", InputConstants.KEY_Z);
	private final KeyMapping costumeKey = key("costume", InputConstants.KEY_C);

	@Override
	public void onInitializeClient() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.player == null) {
				return;
			}
			send(toggleKey, PowerManager.TOGGLE);
			send(flightKey, PowerManager.FLIGHT);
			send(punchKey, PowerManager.PUNCH);
			send(slamKey, PowerManager.SLAM);
			send(speedKey, PowerManager.SPEED);

			while (costumeKey.consumeClick()) {
				client.gui.setScreen(new CostumeScreen());
			}
		});
	}

	private static void send(KeyMapping key, int action) {
		while (key.consumeClick()) {
			ClientPlayNetworking.send(new ActionPayload(action));
		}
	}
}
