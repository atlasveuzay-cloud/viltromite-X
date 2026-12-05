package dev.merlia.viltrumitex;

import net.minecraft.resources.Identifier;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public class ViltrumiteX implements ModInitializer {
	public static final String MOD_ID = "viltrumitex";

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModItems.initialize();

		// Client -> server: every key press is sent as a small action id.
		// The server decides everything, so it works the same in singleplayer and on servers.
		PayloadTypeRegistry.serverboundPlay().register(ActionPayload.TYPE, ActionPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ActionPayload.TYPE,
				(payload, context) -> PowerManager.handleAction(context.player(), payload.action()));

		ServerTickEvents.END_SERVER_TICK.register(PowerManager::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> PowerManager.forget(handler.getPlayer()));
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
			PowerManager.forget(oldPlayer);
			PowerManager.hardReset(newPlayer);
		});
	}
}
