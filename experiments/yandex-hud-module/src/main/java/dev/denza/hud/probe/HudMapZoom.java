package dev.denza.hud.probe;

import dev.denza.hudlink.camera.StockCameraOptics;

/** Keep the old map's distance to the row 118 frame pixels ahead of the car, even at a tilt. */
final class HudMapZoom {
    static final double FOV = 29.3;
    static final double REACH = 118;
    private double zoom = Double.NaN;
    private long at;

    static double target(double distance, double latitude, double min, double max, double reach) {
        double ahead = Math.max(130, Math.min(600, Double.isFinite(distance) ? distance * 1.2 : 350));
        return Math.max(min, Math.min(max,
                Math.log(156543.03392 * Math.cos(Math.toRadians(latitude)) * reach / ahead) / Math.log(2)));
    }

    double move(double target, long now, double inPerSecond, double outPerSecond) {
        double seconds = Math.min(250, Math.max(0, now - at)) / 1000.0;
        at = now;
        if (Double.isNaN(zoom)) zoom = target;
        else zoom += Math.max(-outPerSecond * seconds, Math.min(inPerSecond * seconds, target - zoom));
        return zoom;
    }

    void reset() { zoom = Double.NaN; }

    static float perspective(double flatZoom, float tilt) {
        // On the ground plane the scale at the reference row is reduced by the tilt and
        // perspective. The centred 600x540 window is also halved for the 300x180 HUD.
        double angle = Math.toRadians(tilt);
        double focal = StockCameraOptics.WINDOW_HEIGHT * StockCameraOptics.SCALE / (2 * Math.tan(Math.toRadians(FOV / 2)));
        double scale = StockCameraOptics.SCALE * (Math.cos(angle) - REACH / focal * Math.sin(angle));
        return (float) (flatZoom - Math.log(scale) / Math.log(2));
    }
}
