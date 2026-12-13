package dev.reze.client.hud;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import dev.reze.client.module.Setting;
import dev.reze.client.util.Draw;
import dev.reze.client.util.Stats;

/** Every HUD element Reze ships. */
public final class HudModules {
	private HudModules() {}

	public static List<HudModule> all() {
		List<HudModule> list = new ArrayList<>();
		list.add(new Fps());
		list.add(new Cps());
		list.add(new Ping());
		list.add(new Coordinates());
		list.add(new Armor());
		list.add(new Potions());
		list.add(new Keystrokes());
		list.add(new Totems());
		list.add(new Reach());
		list.add(new Speed());
		list.add(new Clock());
		list.add(new SprintDisplay());
		list.add(new Saturation());
		list.add(new Memory());
		return list;
	}

	static LocalPlayer player() {
		return net.minecraft.client.Minecraft.getInstance().player;
	}

	public static final class Fps extends TextHud {
		Fps() {
			super("fps", "FPS", "Frames per second", "F", true, 0.01f, 0.01f);
		}

		@Override
		protected String label() {
			return "FPS";
		}

		@Override
		protected String value() {
			return String.valueOf(mc().getFps());
		}
	}

	public static final class Cps extends TextHud {
		private final Setting.Bool both = add(new Setting.Bool("both", "Show right clicks", true));

		Cps() {
			super("cps", "CPS", "Clicks per second", "C", false, 0.01f, 0.05f);
		}

		@Override
		protected String label() {
			return "CPS";
		}

		@Override
		protected String value() {
			int left = Stats.CPS.left();
			return both.get() ? left + " | " + Stats.CPS.right() : String.valueOf(left);
		}
	}

	public static final class Ping extends TextHud {
		Ping() {
			super("ping", "Ping", "Your connection to the server", "P", true, 0.01f, 0.09f);
		}

		@Override
		protected String label() {
			return "Ping";
		}

		@Override
		protected String value() {
			LocalPlayer p = player();
			ClientPacketListener net = mc().getConnection();
			if (p == null || net == null) return null;
			PlayerInfo info = net.getPlayerInfo(p.getUUID());
			return info == null ? null : info.getLatency() + " ms";
		}

		@Override
		protected String preview() {
			return "42 ms";
		}
	}

	public static final class Coordinates extends HudModule {
		private final Setting.Bool facing = add(new Setting.Bool("facing", "Show facing", true));

		Coordinates() {
			super("coords", "Coordinates", "Position and facing", "XY", false, 0.01f, 0.13f);
		}

		private List<String> lines() {
			LocalPlayer p = player();
			List<String> out = new ArrayList<>();
			if (p == null) {
				out.add("X  128");
				out.add("Y  64");
				out.add("Z  -256");
				if (facing.get()) out.add("Facing  north");
				return out;
			}
			out.add("X  " + (int) Math.floor(p.getX()));
			out.add("Y  " + (int) Math.floor(p.getY()));
			out.add("Z  " + (int) Math.floor(p.getZ()));
			if (facing.get()) out.add("Facing  " + p.getDirection().getSerializedName());
			return out;
		}

		@Override
		protected int contentWidth() {
			int w = 0;
			for (String l : lines()) w = Math.max(w, Draw.font().width(l));
			return w;
		}

		@Override
		protected int contentHeight() {
			return lines().size() * 10 - 1;
		}

		@Override
		protected void drawContent(GuiGraphicsExtractor g) {
			int y = 0;
			for (String l : lines()) {
				text(g, l, 0, y);
				y += 10;
			}
		}
	}

	public static final class Armor extends HudModule {
		private static final EquipmentSlot[] SLOTS = {
			EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND,
		};
		private final Setting.Choice mode = add(new Setting.Choice("mode", "Durability as", 0, "Percent", "Points"));

		Armor() {
			super("armor", "Armor", "Durability of your armor and held item", "A", false, 0.88f, 0.70f);
		}

		private List<ItemStack> stacks() {
			List<ItemStack> out = new ArrayList<>();
			LocalPlayer p = player();
			if (p == null) return out;
			for (EquipmentSlot slot : SLOTS) {
				ItemStack s = p.getItemBySlot(slot);
				if (!s.isEmpty()) out.add(s);
			}
			return out;
		}

		private String label(ItemStack s) {
			if (!s.isDamageableItem()) return s.getCount() > 1 ? "x" + s.getCount() : "";
			int left = s.getMaxDamage() - s.getDamageValue();
			return mode.get() == 0 ? (left * 100 / Math.max(1, s.getMaxDamage())) + "%" : String.valueOf(left);
		}

		@Override
		protected boolean visible() {
			return !stacks().isEmpty();
		}

		@Override
		protected int contentWidth() {
			int w = 40;
			for (ItemStack s : stacks()) w = Math.max(w, 20 + Draw.font().width(label(s)));
			return w;
		}

		@Override
		protected int contentHeight() {
			return Math.max(1, stacks().size()) * 17 - 1;
		}

		@Override
		protected void drawContent(GuiGraphicsExtractor g) {
			List<ItemStack> list = stacks();
			if (list.isEmpty()) {
				text(g, "Armor", 0, 4);
				return;
			}
			int y = 0;
			for (ItemStack s : list) {
				g.item(s, 0, y);
				int color = textColor.get();
				if (s.isDamageableItem()) {
					float frac = 1f - (float) s.getDamageValue() / Math.max(1, s.getMaxDamage());
					if (frac < 0.15f) color = 0xFFEF4444;
					else if (frac < 0.4f) color = 0xFFF59E0B;
				}
				text(g, label(s), 20, y + 4, color);
				y += 17;
			}
		}
	}

	public static final class Potions extends HudModule {
		Potions() {
			super("potions", "Potions", "Active effects and time left", "Po", true, 0.01f, 0.40f);
		}

		private List<String> lines() {
			List<String> out = new ArrayList<>();
			LocalPlayer p = player();
			if (p == null) return out;
			Collection<MobEffectInstance> effects = p.getActiveEffects();
			for (MobEffectInstance e : effects) {
				String name = Component.translatable(e.getDescriptionId()).getString();
				if (e.getAmplifier() > 0) name += " " + roman(e.getAmplifier() + 1);
				String time = e.isInfiniteDuration() ? "**:**" : formatTicks(e.getDuration());
				out.add(name + "  " + time);
			}
			return out;
		}

		@Override
		protected boolean visible() {
			return !lines().isEmpty();
		}

		@Override
		protected int contentWidth() {
			int w = Draw.font().width("Speed II  1:30");
			for (String l : lines()) w = Math.max(w, Draw.font().width(l));
			return w;
		}

		@Override
		protected int contentHeight() {
			return Math.max(1, lines().size()) * 10 - 1;
		}

		@Override
		protected void drawContent(GuiGraphicsExtractor g) {
			List<String> list = lines();
			if (list.isEmpty()) list = List.of("Speed II  1:30");
			int y = 0;
			for (String l : list) {
				text(g, l, 0, y);
				y += 10;
			}
		}
	}

	public static final class Keystrokes extends HudModule {
		private final Setting.Bool mouse = add(new Setting.Bool("mouse", "Mouse buttons", true));
		private final Setting.Bool space = add(new Setting.Bool("space", "Space bar", true));

		Keystrokes() {
			super("keystrokes", "Keystrokes", "Keys and clicks on screen", "K", false, 0.01f, 0.60f);
		}

		@Override
		protected int contentWidth() {
			return 62;
		}

		@Override
		protected int contentHeight() {
			int h = 40;
			if (mouse.get()) h += 22;
			if (space.get()) h += 12;
			return h;
		}

		private void key(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, boolean down) {
			Draw.rounded(g, x, y, x + w, y + h, 3, down ? Draw.withAlpha(textColor.get(), 0xD0) : 0x66000000);
			int color = down ? 0xFF111111 : textColor.get();
			int tx = x + (w - Draw.font().width(label)) / 2;
			g.text(Draw.font(), label, tx, y + (h - 8) / 2, color, false);
		}

		@Override
		protected void drawContent(GuiGraphicsExtractor g) {
			var o = mc().options;
			key(g, 21, 0, 20, 19, "W", o.keyUp.isDown());
			key(g, 0, 21, 20, 19, "A", o.keyLeft.isDown());
			key(g, 21, 21, 20, 19, "S", o.keyDown.isDown());
			key(g, 42, 21, 20, 19, "D", o.keyRight.isDown());
			int y = 42;
			if (mouse.get()) {
				key(g, 0, y, 30, 20, Stats.CPS.left() + " CPS", o.keyAttack.isDown());
				key(g, 32, y, 30, 20, Stats.CPS.right() + " CPS", o.keyUse.isDown());
				y += 22;
			}
			if (space.get()) key(g, 0, y, 62, 10, "", o.keyJump.isDown());
		}
	}

	public static final class Totems extends HudModule {
		Totems() {
			super("totems", "Totem Counter", "How many totems you have left", "T", false, 0.47f, 0.80f);
		}

		private int count() {
			LocalPlayer p = player();
			if (p == null) return 0;
			int n = 0;
			var inv = p.getInventory();
			for (int i = 0; i < inv.getContainerSize(); i++) {
				ItemStack s = inv.getItem(i);
				if (s.getItem() == Items.TOTEM_OF_UNDYING) n += s.getCount();
			}
			return n;
		}

		@Override
		protected boolean visible() {
			return count() > 0;
		}

		@Override
		protected int contentWidth() {
			return 20 + Draw.font().width("x" + Math.max(count(), 2));
		}

		@Override
		protected int contentHeight() {
			return 16;
		}

		@Override
		protected void drawContent(GuiGraphicsExtractor g) {
			g.item(new ItemStack(Items.TOTEM_OF_UNDYING), 0, 0);
			int n = count();
			text(g, "x" + (n == 0 ? 2 : n), 20, 4, n == 1 ? 0xFFF59E0B : textColor.get());
		}
	}

	public static final class Reach extends TextHud {
		Reach() {
			super("reach", "Reach Display", "How far away your last hit was", "R", false, 0.01f, 0.17f);
		}

		@Override
		protected String label() {
			return "Reach";
		}

		@Override
		protected String value() {
			double r = Stats.lastReach();
			return r < 0 ? null : String.format("%.2f", r);
		}

		@Override
		protected String preview() {
			return "2.94";
		}
	}

	public static final class Speed extends TextHud {
		Speed() {
			super("speed", "Speed", "How fast you are moving", "S", false, 0.01f, 0.21f);
		}

		@Override
		protected String label() {
			return "Speed";
		}

		@Override
		protected String value() {
			return player() == null ? null : String.format("%.1f m/s", Stats.speed());
		}
	}

	public static final class Clock extends TextHud {
		private final Setting.Choice format = add(new Setting.Choice("format", "Format", 0, "24 hour", "12 hour"));

		Clock() {
			super("clock", "Clock", "The time on your computer", "Cl", false, 0.90f, 0.01f);
		}

		@Override
		protected String label() {
			return "Time";
		}

		@Override
		protected String value() {
			String pattern = format.get() == 0 ? "HH:mm" : "h:mm a";
			return LocalTime.now().format(DateTimeFormatter.ofPattern(pattern));
		}
	}

	public static final class SprintDisplay extends TextHud {
		SprintDisplay() {
			super("sprint_display", "Sprint Display", "Sprinting or sneaking, as text", "Sp", false, 0.01f, 0.95f);
		}

		@Override
		protected String label() {
			return "";
		}

		@Override
		protected String value() {
			LocalPlayer p = player();
			if (p == null) return null;
			if (p.isShiftKeyDown()) return "Sneaking";
			if (p.isSprinting()) return "Sprinting";
			return null;
		}

		@Override
		protected String preview() {
			return "Sprinting";
		}
	}

	public static final class Saturation extends TextHud {
		Saturation() {
			super("saturation", "Saturation", "Hidden food saturation", "Sa", false, 0.80f, 0.86f);
		}

		@Override
		protected String label() {
			return "Saturation";
		}

		@Override
		protected String value() {
			LocalPlayer p = player();
			return p == null ? null : String.format("%.1f", p.getFoodData().getSaturationLevel());
		}
	}

	public static final class Memory extends TextHud {
		Memory() {
			super("memory", "Memory", "How much RAM the game uses", "M", false, 0.90f, 0.05f);
		}

		@Override
		protected String label() {
			return "RAM";
		}

		@Override
		protected String value() {
			Runtime rt = Runtime.getRuntime();
			long used = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
			long max = rt.maxMemory() / (1024 * 1024);
			return used * 100 / Math.max(1, max) + "%";
		}
	}

	static String formatTicks(int ticks) {
		int seconds = ticks / 20;
		return seconds / 60 + ":" + String.format("%02d", seconds % 60);
	}

	static String roman(int n) {
		String[] r = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
		return n >= 0 && n < r.length ? r[n] : String.valueOf(n);
	}
}
