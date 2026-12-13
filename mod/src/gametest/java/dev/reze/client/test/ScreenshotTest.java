package dev.reze.client.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import dev.reze.client.RezeClient;
import dev.reze.client.hud.HudModules;
import dev.reze.client.module.Modules;
import dev.reze.client.ui.HudEditorScreen;
import dev.reze.client.ui.RezeConfigScreen;

/** Opens a world and takes screenshots of the HUD, the menu and the HUD editor. */
public class ScreenshotTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		context.waitTicks(40);
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			context.runOnClient(client -> {
				var m = RezeClient.modules();
				m.get(HudModules.Coordinates.class).setEnabled(true);
				m.get(HudModules.Keystrokes.class).setEnabled(true);
				m.get(HudModules.Cps.class).setEnabled(true);
				m.get(HudModules.Clock.class).setEnabled(true);
				m.get(Modules.Crosshair.class).setEnabled(true);
			});
			context.waitTicks(20);
			context.takeScreenshot("1_hud");

			context.setScreen(() -> RezeConfigScreen.ofPage("MODS"));
			context.waitTicks(20);
			context.takeScreenshot("2_menu");

			context.getInput().typeChars("cross");
			context.waitTicks(10);
			context.takeScreenshot("3_menu_search");

			context.setScreen(() -> RezeConfigScreen.ofPage("KEYBINDS"));
			context.waitTicks(10);
			context.takeScreenshot("3b_keybinds");

			context.setScreen(() -> RezeConfigScreen.ofPage("PREFERENCES"));
			context.waitTicks(10);
			context.takeScreenshot("3c_preferences");

			context.runOnClient(client -> RezeClient.modules().prefs().setTheme(1));
			context.setScreen(() -> RezeConfigScreen.ofPage("THEMES"));
			context.waitTicks(10);
			context.takeScreenshot("3d_themes");
			context.runOnClient(client -> RezeClient.modules().prefs().setTheme(0));

			context.setScreen(() -> new HudEditorScreen(false));
			context.waitTicks(10);
			context.takeScreenshot("4_hud_editor");

			context.setScreen(() -> null);
			context.runOnClient(client -> RezeClient.modules().get(Modules.Fullbright.class).setEnabled(true));
			context.waitTicks(10);
			context.takeScreenshot("5_fullbright");
		}
	}
}
