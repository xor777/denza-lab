package dev.denza.hud.probe;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Build;
import android.util.Log;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;

/** Private-file acceptance harness, inert on the IVI. No exported receiver, socket, or vehicle command. */
final class HudEmulatorControl {
    private final boolean enabled = Build.HARDWARE.equals("ranchu") || Build.HARDWARE.equals("goldfish");
    private final Context context;
    private final Reflect api;
    private long pollAt, themeAt, themeStamp, sequence, recorded, recordEvery, recordLimit;
    private String lastCommand = "";
    private String recordedRoute;
    private boolean iconSheet;
    private Object simulator;
    HudEmulatorControl(Context context, Reflect api) { this.context = context; this.api = api; }

    void poll(Object guidance, Object navigation, long now) {
        if (!enabled || now < pollAt) return;
        pollAt = now + 500;
        File command = new File(context.getFilesDir(), "denza-hud-command.json");
        if (!command.isFile()) return;
        try {
            byte[] bytes = new byte[(int) Math.min(4096, command.length())];
            try (FileInputStream in = new FileInputStream(command)) {
                if (in.read(bytes) != bytes.length) return;
            }
            String raw = new String(bytes, StandardCharsets.UTF_8);
            if (raw.equals(lastCommand)) return;
            lastCommand = raw;
            JSONObject value = new JSONObject(raw);
            if (!command.delete()) throw new IOException("Cannot consume emulator command");
            String action = value.getString("action");
            Object kit = api.call(api.type("com.yandex.mapkit.MapKitFactory"), "getInstance");
            if (action.equals("simulate")) {
                Object route = NavigatorSource.activeRoute(api, guidance);
                if (route == null) throw new IllegalStateException("Select and start a route");
                if (simulator == null) simulator = api.call(kit, "createLocationSimulator");
                if (Boolean.TRUE.equals(api.call(simulator, "isActive")))
                    throw new IllegalStateException("Simulation must be idle");
                api.call(kit, "setLocationManager", simulator);
                Object settings = api.call(api.type("com.yandex.mapkit.location.LocationSettingsFactory"), "fineSettings");
                api.call(settings, "setSpeed", api.call(simulator, "getSpeed"));
                Object geometry = api.call(route, "getGeometry");
                Object simulation = api.make("com.yandex.mapkit.location.SimulationSettings", geometry, settings);
                api.call(simulator, "startSimulation", java.util.Collections.singletonList(simulation));
            } else if (action.equals("stop")) {
                // stopSimulation() asserts natively when already idle. Cleanup must be idempotent.
                if (simulator != null && Boolean.TRUE.equals(api.call(simulator, "isActive")))
                    api.call(simulator, "stopSimulation");
                api.call(kit, "resetLocationManagerToDefault");
                if (NavigatorSource.activeRoute(api, guidance) != null) api.call(navigation, "stopGuidance");
            } else if (action.equals("speed")) {
                if (simulator == null) throw new IllegalStateException("Start simulation first");
                api.call(simulator, "setSpeed", value.getDouble("metresPerSecond"));
            } else if (action.equals("record")) {
                // Design evidence along a whole simulated route: every Nth published frame, bounded.
                recordEvery = Math.max(1, value.getInt("every"));
                recordLimit = Math.min(600, value.getInt("limit"));
                recorded = 0;
            } else if (action.equals("icons")) {
                iconSheet = true; // written by the next frame that has a painter
            } else if (action.equals("background")) {
                api.call(api.call(guidance, "bgConfigurator"), "setBackgroundOnRouteEnabled", value.getBoolean("enabled"));
            } else throw new IllegalArgumentException("Unknown emulator action");
            Log.i("DenzaYandexHud", "emulator action=" + action);
        } catch (Exception error) { Log.w("DenzaYandexHud", "emulator action failed", error); }
    }

    /** Emulator check of the real Android drawing: every icon and every posted limit, one PNG. */
    void icons(HudPainter painter) {
        if (!enabled || !iconSheet || painter == null) return;
        iconSheet = false;
        try {
            String[] kinds = {"camera-limit", "camera", "closed", "bump", "railway", "accident", "works", "school", "police", "danger",
                    "lane-camera", "crossroad-camera", "no-stopping-camera", "mobile-camera"};
            int[] limits = {5, 10, 20, 30, 40, 50, 60, 70, 80, 90, 100, 110, 120, 130};
            Bitmap sheet = painter.sheet(kinds, limits);
            try (FileOutputStream out = new FileOutputStream(new File(context.getFilesDir(), "denza-hud-icons.png"))) {
                sheet.compress(Bitmap.CompressFormat.PNG, 100, out);
            } finally { sheet.recycle(); }
            Log.i("DenzaYandexHud", "emulator icons written");
        } catch (Exception error) { Log.w("DenzaYandexHud", "emulator icons failed", error); }
    }

    /** Emulator design loop: a pushed theme replaces the APK asset without rebuilding; null when unchanged. */
    JSONObject theme(long now) {
        if (!enabled || now < themeAt) return null;
        themeAt = now + 500;
        File file = new File(context.getFilesDir(), "denza-hud-theme.json");
        if (!file.isFile() || file.lastModified() == themeStamp) return null;
        themeStamp = file.lastModified();
        try {
            byte[] bytes = new byte[(int) Math.min(1 << 20, file.length())];
            try (FileInputStream in = new FileInputStream(file)) {
                if (in.read(bytes) != bytes.length) return null;
            }
            JSONObject theme = new JSONObject(new String(bytes, StandardCharsets.UTF_8));
            Log.i("DenzaYandexHud", "emulator theme loaded");
            return theme;
        } catch (Exception error) { Log.w("DenzaYandexHud", "emulator theme rejected", error); return null; }
    }

    /** Independent native geometry export for checking received AR against the original route. Emulator only. */
    void route(Object route) {
        if (!enabled) return;
        try {
            String id = (String) api.call(route, "getRouteId");
            if (id.equals(recordedRoute)) return;
            org.json.JSONArray points = new org.json.JSONArray();
            for (Object point : (java.util.List<?>) api.call(api.call(route, "getGeometry"), "getPoints"))
                points.put(new org.json.JSONArray().put(api.call(point, "getLongitude")).put(api.call(point, "getLatitude")));
            JSONObject reference = new JSONObject().put("routeId", id).put("points", points);
            try (FileOutputStream out = new FileOutputStream(new File(context.getFilesDir(), "denza-hud-native-route.json"))) {
                out.write(reference.toString().getBytes(StandardCharsets.UTF_8));
            }
            recordedRoute = id;
        } catch (Exception error) { Log.w("DenzaYandexHud", "native route evidence failed", error); }
    }

    void frame(byte[] png, String mode, boolean visible, boolean background, boolean resumed, HudAr.Frame ar, int geometryBuilds) {
        if (!enabled) return;
        try {
            if (recordLimit > 0 && mode.equals("guidance") && sequence % recordEvery == 0 && recorded < recordLimit) {
                File record = new File(context.getFilesDir(), "denza-hud-record");
                if (record.isDirectory() || record.mkdir())
                    try (FileOutputStream out = new FileOutputStream(new File(record, String.format("frame-%04d.png", recorded++)))) { out.write(png); }
            }
            File directory = new File(context.getFilesDir(), "denza-hud-evidence");
            if (!directory.isDirectory() && !directory.mkdir()) return;
            // Bounded 60-frame ring for emulator acceptance; never stores locations or routes in logs.
            long index = sequence++;
            try (FileOutputStream out = new FileOutputStream(new File(directory, String.format("frame-%02d.png", index % 60)))) { out.write(png); }
            JSONObject info = new JSONObject().put("sequence", index).put("mode", mode).put("visible", visible)
                    .put("background", background).put("resumed", resumed).put("uptime", android.os.SystemClock.elapsedRealtime())
                    .put("ar", ar != null).put("arGeometryBuilds", geometryBuilds);
            try (FileOutputStream out = new FileOutputStream(new File(directory, "latest.json"))) { out.write(info.toString().getBytes(StandardCharsets.UTF_8)); }
        } catch (Exception error) { Log.w("DenzaYandexHud", "emulator evidence failed", error); }
    }
}
