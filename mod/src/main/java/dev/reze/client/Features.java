package dev.reze.client;

/** Live switches read by the game patches (mixins); set by the modules. */
public final class Features {
	private Features() {}

	public static volatile boolean fullbright;
	/** How far to lower the on-fire overlay, 0 (normal) to 1 (mostly hidden). */
	public static volatile float lowFire;
	/** Totem pop animation size, 1 is normal, 0 hides it. */
	public static volatile float totemScale = 1f;
	public static volatile boolean noHurtShake;
}
