package com.godot.game;

import android.content.Context;
import android.util.Log;
import android.view.Display;

/**
 * Reports whether the system display mode can carry the game at an exact 60 fps.
 *
 * The game requests the exact-60 display mode through its own HighRefresh lock, but
 * the system bounds mode selection by its peak refresh rate: at 144 Hz the system
 * keeps the 144 Hz mode and quantizes the 60 fps vote to 144/3 = 48 Hz, which held
 * the game at ~50 fps (measured 2026-12-13). At 120 Hz the vote is 120/2 = 60.
 *
 * The peak refresh rate cannot be corrected from here: on this ROM the setting is a
 * protected key, so Settings.System.putInt is rejected with IllegalArgumentException
 * ("You cannot keep your settings in the secure settings") even when WRITE_SETTINGS
 * is granted, and a game has no business asking for root. The guard therefore only
 * observes the active display mode and reports the risk; fixing it is a system
 * setting (fixed 120 Hz) or a boot-time module.
 *
 * Never throws: a launch must not fail because this optional check could not run.
 */
public final class DisplayRefreshRateGuard {
	private static final String TAG = "STS2RefreshGuard";
	static final int TARGET_PEAK_HZ = 120;

	private DisplayRefreshRateGuard() {
	}

	/** Refresh rate of the display the game will present on, or -1 when unknown. */
	public static float currentRefreshRate(Context context) {
		if (context == null) {
			return -1f;
		}
		try {
			Display display = context.getDisplay();
			if (display == null) {
				return -1f;
			}
			return display.getMode().getRefreshRate();
		} catch (Exception exception) {
			return -1f;
		}
	}

	/**
	 * True when the active display mode cannot divide 60 fps evenly, which makes the
	 * system quantize the vote (144/3 = 48 Hz, 90/2 = 45 Hz).
	 */
	public static boolean isQuantizedForSixty(Context context) {
		float rate = currentRefreshRate(context);
		if (rate <= 0f) {
			return false;
		}
		float steps = rate / 60f;
		return Math.abs(steps - Math.round(steps)) > 0.01f;
	}

	public static void reportAtLaunch(Context context) {
		try {
			float rate = currentRefreshRate(context);
			if (rate <= 0f) {
				return;
			}
			if (isQuantizedForSixty(context)) {
				Log.w(TAG, "display mode is " + rate + " Hz; the 60 fps vote will be quantized. "
						+ "Fix the system peak refresh rate to " + TARGET_PEAK_HZ + " Hz.");
			} else {
				Log.i(TAG, "display mode " + rate + " Hz carries an exact 60 fps vote");
			}
		} catch (Exception exception) {
			Log.w(TAG, "Unable to read the display mode", exception);
		}
	}
}
