package dev.reze.client.util;

import java.util.ArrayDeque;
import java.util.Deque;

import org.lwjgl.glfw.GLFW;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Live numbers the HUD shows: clicks per second, reach and speed. */
public final class Stats {
	private Stats() {}

	public static final Clicks CPS = new Clicks();

	private static double lastReach = -1;
	private static long lastReachAt;
	private static double speed;
	private static double lastX = Double.NaN;
	private static double lastZ;

	/** Counts mouse clicks by sampling the buttons every frame. */
	public static final class Clicks {
		private final Deque<Long> left = new ArrayDeque<>();
		private final Deque<Long> right = new ArrayDeque<>();
		private boolean leftWas;
		private boolean rightWas;

		public void sample() {
			long window = GLFW.glfwGetCurrentContext();
			if (window == 0) return;
			boolean l = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
			boolean r = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
			long now = System.currentTimeMillis();
			if (l && !leftWas) left.addLast(now);
			if (r && !rightWas) right.addLast(now);
			leftWas = l;
			rightWas = r;
			trim(left, now);
			trim(right, now);
		}

		private static void trim(Deque<Long> q, long now) {
			while (!q.isEmpty() && now - q.peekFirst() > 1000) q.removeFirst();
		}

		public int left() {
			trim(left, System.currentTimeMillis());
			return left.size();
		}

		public int right() {
			trim(right, System.currentTimeMillis());
			return right.size();
		}
	}

	/** Records the distance from the player's eyes to the closest point of what they hit. */
	public static void recordHit(Entity target) {
		LocalPlayer p = Minecraft.getInstance().player;
		if (p == null || target == null) return;
		Vec3 eye = p.getEyePosition();
		AABB box = target.getBoundingBox();
		double cx = Math.max(box.minX, Math.min(eye.x, box.maxX));
		double cy = Math.max(box.minY, Math.min(eye.y, box.maxY));
		double cz = Math.max(box.minZ, Math.min(eye.z, box.maxZ));
		double dx = eye.x - cx;
		double dy = eye.y - cy;
		double dz = eye.z - cz;
		lastReach = Math.sqrt(dx * dx + dy * dy + dz * dz);
		lastReachAt = System.currentTimeMillis();
	}

	/** Last hit distance, or -1 once it is more than five seconds old. */
	public static double lastReach() {
		if (lastReach < 0 || System.currentTimeMillis() - lastReachAt > 5000) return -1;
		return lastReach;
	}

	public static void tick() {
		LocalPlayer p = Minecraft.getInstance().player;
		if (p == null) {
			lastX = Double.NaN;
			speed = 0;
			return;
		}
		if (!Double.isNaN(lastX)) {
			double dx = p.getX() - lastX;
			double dz = p.getZ() - lastZ;
			double now = Math.sqrt(dx * dx + dz * dz) * 20.0;
			speed = speed * 0.6 + now * 0.4;
		}
		lastX = p.getX();
		lastZ = p.getZ();
	}

	public static double speed() {
		return speed;
	}
}
