package dev.reze.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;

import dev.reze.client.hud.HudModule;
import dev.reze.client.module.Module;
import dev.reze.client.module.Modules;
import dev.reze.client.ui.HudEditorScreen;
import dev.reze.client.ui.RezeConfigScreen;
import dev.reze.client.util.Stats;

public final class RezeClient implements ClientModInitializer {
	public static final String MOD_ID = "reze-client";
	public static final Logger LOG = LoggerFactory.getLogger("Reze Client");

	private static ModuleManager manager;
	private static KeyMapping menuKey;
	private static KeyMapping zoomKey;

	public static KeyMapping menuKey() {
		return menuKey;
	}

	public static KeyMapping zoomKey() {
		return zoomKey;
	}

	public static ModuleManager modules() {
		return manager;
	}

	@Override
	public void onInitializeClient() {
		manager = new ModuleManager();
		manager.load();

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));
		menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.reze-client.menu", InputConstants.Type.KEYBOARD, InputConstants.KEY_RSHIFT, category));
		zoomKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.reze-client.zoom", InputConstants.Type.KEYBOARD, InputConstants.KEY_C, category));

		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath(MOD_ID, "hud"), RezeClient::renderHud);
		HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> graphics -> {
			Modules.Crosshair crosshair = manager.get(Modules.Crosshair.class);
			if (crosshair.isEnabled()) crosshair.draw(graphics);
			else original.extractRenderState(graphics);
		});

		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (player == Minecraft.getInstance().player) Stats.recordHit(entity);
			return InteractionResult.PASS;
		});

		ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
			for (Module m : manager.modules()) m.applyLoaded();
		});
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> manager.save());

		ClientTickEvents.END_CLIENT_TICK.register(RezeClient::tick);
		LOG.info("Reze Client ready: RezeConfig with {} modules", manager.modules().size());
	}

	private static void tick(Minecraft client) {
		Stats.tick();
		while (menuKey.consumeClick()) {
			RezeConfigScreen.open();
		}
		manager.get(Modules.Zoom.class).update(zoomKey.isDown());
		for (Module m : manager.modules()) {
			if (m.isEnabled()) m.tick();
		}
		manager.tick();
	}

	private static void renderHud(GuiGraphicsExtractor g) {
		Stats.CPS.sample();
		if (HudEditorScreen.isOpen()) return;
		HudModule.renderAll(g, manager.hud(), false);
	}
}
