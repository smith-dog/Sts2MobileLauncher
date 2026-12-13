package com.godot.game;

import android.content.Context;
import android.provider.Settings;
import android.util.Log;

/**
 * Pins the system peak refresh rate to 120 Hz before the engine starts.
 *
 * The game requests the exact-60 display mode through its own HighRefresh lock, but
 * the system bounds mode selection by peak_refresh_rate: at 144 Hz the system keeps
 * the 144 Hz mode and quantizes the 60 fps vote to 144/3 = 48 Hz, which held the
 * game at ~50 fps (measured 2026-12-13). At 120 Hz the vote is 120/2 = 60 exactly
 * and the lock holds.
 *
 * Never throws: a launch must not fail because this optional adjustment could not be
 * applied. Writing the setting needs WRITE_SETTINGS; when it is not granted the
 * current value is left alone and the reason is logged.
 */
public final class DisplayRefreshRateGuard {
	private static final String TAG = "STS2RefreshGuard";
	static final String PEAK_KEY = "peak_refresh_rate";
	static final int TARGET_PEAK_HZ = 120;

	private DisplayRefreshRateGuard() {
	}

	public static void ensureTargetPeak(Context context) {
		if (context == null) {
			return;
		}
		try {
			int current = Settings.System.getInt(context.getContentResolver(), PEAK_KEY, -1);
			if (current == TARGET_PEAK_HZ) {
				return;
			}
			if (!Settings.System.canWrite(context)) {
				Log.w(TAG, "peak_refresh_rate is " + current + " but WRITE_SETTINGS is not granted; the game may present at a quantized rate (144/3 = 48 Hz)");
				return;
			}
			Settings.System.putInt(context.getContentResolver(), PEAK_KEY, TARGET_PEAK_HZ);
			Log.i(TAG, "peak_refresh_rate " + current + " -> " + TARGET_PEAK_HZ + " before launch");
		} catch (Exception exception) {
			Log.w(TAG, "Unable to pin peak_refresh_rate", exception);
		}
	}
}
