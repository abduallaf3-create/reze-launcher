package dev.reze.client.module;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.CloudStatus;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.server.level.ParticleStatus;

/** Non-HUD modules: PvP helpers, camera and performance. */
public final class Modules {
	private Modules() {}

	public static List<Module> all() {
		List<Module> list = new ArrayList<>();
		list.add(new ToggleSprint());
		list.add(new ToggleSneak());
		list.add(new Zoom());
		list.add(new FpsMode());
		list.add(new ParticleLimit());
		list.add(new BackgroundFps());
		list.add(new Refresh());
		return list;
	}

	public static final class ToggleSprint extends Module {
		private final Setting.Bool always = add(new Setting.Bool("always", "Always sprint", false));

		ToggleSprint() {
			super("toggle_sprint", "Toggle Sprint", "Tap sprint once instead of holding it", Category.PVP, ">>", false);
		}

		@Override
		protected void onEnable() {
			mc().options.toggleSprint().set(true);
		}

		@Override
		protected void onDisable() {
			mc().options.toggleSprint().set(false);
		}

		@Override
		public void tick() {
			LocalPlayer p = mc().player;
			if (!always.get() || p == null) return;
			if (mc().options.keyUp.isDown() && !p.isShiftKeyDown() && !p.isUsingItem() && !p.isSprinting()) {
				p.setSprinting(true);
			}
		}
	}

	public static final class ToggleSneak extends Module {
		ToggleSneak() {
			super("toggle_sneak", "Toggle Sneak", "Tap sneak once instead of holding it", Category.PVP, "v", false);
		}

		@Override
		protected void onEnable() {
			mc().options.toggleCrouch().set(true);
		}

		@Override
		protected void onDisable() {
			mc().options.toggleCrouch().set(false);
		}
	}

	public static final class Zoom extends Module {
		public final Setting.Number level = add(new Setting.Number("fov", "Zoomed view", 30, 30, 70, "deg"));
		public final Setting.Bool smooth = add(new Setting.Bool("smooth", "Smooth camera while zoomed", true));
		private Integer savedFov;
		private boolean savedSmooth;

		Zoom() {
			super("zoom", "Zoom", "Hold C to zoom in (change the key in Controls)", Category.CAMERA, "+", true);
		}

		/** Called every tick with whether the zoom key is held. */
		public void update(boolean held) {
			Options o = mc().options;
			if (held && isEnabled() && savedFov == null) {
				savedFov = o.fov().get();
				savedSmooth = o.smoothCamera;
				o.fov().set(level.get());
				if (smooth.get()) o.smoothCamera = true;
			} else if ((!held || !isEnabled()) && savedFov != null) {
				o.fov().set(savedFov);
				o.smoothCamera = savedSmooth;
				savedFov = null;
			}
		}
	}

	public static final class FpsMode extends Module {
		private final Setting.Choice mode = add(new Setting.Choice("mode", "Mode", 1, "Performance", "Balanced", "Quality"));
		private int applied = -1;

		FpsMode() {
			super("fps_mode", "FPS Mode", "Performance, Balanced or Quality in one click", Category.PERFORMANCE, "F", false);
		}

		@Override
		protected void onEnable() {
			applied = -1;
		}

		@Override
		public void tick() {
			if (applied == mode.get()) return;
			applied = mode.get();
			Options o = mc().options;
			switch (applied) {
				case 0 -> {
					o.renderDistance().set(8);
					o.entityShadows().set(false);
					o.cloudStatus().set(CloudStatus.OFF);
					o.particles().set(ParticleStatus.MINIMAL);
					o.biomeBlendRadius().set(0);
					o.ambientOcclusion().set(false);
					o.mipmapLevels().set(0);
					o.entityDistanceScaling().set(0.75);
					o.cutoutLeaves().set(false);
				}
				case 1 -> {
					o.renderDistance().set(12);
					o.entityShadows().set(true);
					o.cloudStatus().set(CloudStatus.FAST);
					o.particles().set(ParticleStatus.DECREASED);
					o.biomeBlendRadius().set(2);
					o.ambientOcclusion().set(true);
					o.mipmapLevels().set(2);
					o.entityDistanceScaling().set(1.0);
					o.cutoutLeaves().set(true);
				}
				default -> {
					o.renderDistance().set(16);
					o.entityShadows().set(true);
					o.cloudStatus().set(CloudStatus.FANCY);
					o.particles().set(ParticleStatus.ALL);
					o.biomeBlendRadius().set(5);
					o.ambientOcclusion().set(true);
					o.mipmapLevels().set(4);
					o.entityDistanceScaling().set(1.0);
					o.cutoutLeaves().set(true);
				}
			}
			o.save();
		}
	}

	public static final class ParticleLimit extends Module {
		private final Setting.Choice amount = add(new Setting.Choice("amount", "Particles", 0, "Fewer", "Minimal"));
		private int applied = -1;

		ParticleLimit() {
			super("particle_limit", "Particle Limit", "Fewer particles in big fights", Category.PERFORMANCE, ".", false);
		}

		@Override
		protected void onEnable() {
			applied = -1;
		}

		@Override
		protected void onDisable() {
			mc().options.particles().set(ParticleStatus.ALL);
			mc().options.save();
		}

		@Override
		public void tick() {
			if (applied == amount.get()) return;
			applied = amount.get();
			mc().options.particles().set(applied == 0 ? ParticleStatus.DECREASED : ParticleStatus.MINIMAL);
			mc().options.save();
		}
	}

	public static final class BackgroundFps extends Module {
		private final Setting.Number limit = add(new Setting.Number("limit", "FPS when tabbed out", 30, 10, 60, "fps"));
		private Integer saved;

		BackgroundFps() {
			super("background_fps", "Background FPS", "Saves power while the game window is not focused", Category.PERFORMANCE, "z", true);
		}

		@Override
		public void tick() {
			boolean active = mc().isWindowActive();
			if (!active && saved == null) {
				saved = mc().options.framerateLimit().get();
				mc().options.framerateLimit().set(limit.get());
			} else if (active && saved != null) {
				mc().options.framerateLimit().set(saved);
				saved = null;
			}
		}

		@Override
		protected void onDisable() {
			if (saved != null) {
				mc().options.framerateLimit().set(saved);
				saved = null;
			}
		}
	}

	public static final class Refresh extends Module {
		Refresh() {
			super("refresh", "Refresh", "Reload resources or free up memory", Category.PERFORMANCE, "~", false);
			add(new Setting.Action("reload", "Reload resource packs", () -> mc().reloadResourcePacks()));
			add(new Setting.Action("gc", "Free memory", System::gc));
		}

		@Override
		public boolean toggleable() {
			return false;
		}
	}
}
