/* The YandexHUD map with the stock HUD camera (hud-link StockCamera with the calibrated MapKit
 * optics, see README «Stock camera»). Opt-in profile. Colours, route, arrows and cursor are our own
 * design: drivers preferred them to the stock fills tried first (2026-10-22). */
(function(root) {
'use strict';
/** An op moved down by dy: its path points, circle centre or text anchor. */
function shift(op, dy) {
    const moved = Object.assign({}, op);
    if (op.d) moved.d = op.d.map(step => step.map((value, i) => i > 0 && i % 2 === 0 ? value + dy : value));
    if (typeof op.y === 'number') moved.y = op.y + dy;
    if (typeof op.cy === 'number') moved.cy = op.cy + dy;
    if (op.ops) moved.ops = op.ops.map(inner => shift(inner, dy));
    return moved;
}
/** A #RRGGBB colour at k of its brightness. */
function dim(colour, k) {
    const n = parseInt(colour.slice(1), 16);
    return '#' + [16, 8, 0].map(s => Math.round(((n >> s) & 255) * k).toString(16).padStart(2, '0')).join('').toUpperCase();
}
function theme(base) {
    const value = JSON.parse(JSON.stringify(base.theme()));
    value.profile = 'stock-prototype';
    // The tilted view shows more blocks than ours did, and their grey grid stood out (owner,
    // 2026-10-22): roads 15 % quieter, about 61 % and 42 % - above the 42 %/22 % that vanished on
    // the glass on 2026-10-14.
    for (const key of ['road', 'minor']) value.palette[key] = dim(value.palette[key], .85);
    for (const rule of value.mapStyle) {
        const colour = rule.stylers && rule.stylers.color;
        if (colour === base.PALETTE.road) rule.stylers.color = value.palette.road;
        else if (colour === base.PALETTE.minor) rule.stylers.color = value.palette.minor;
    }
    // The stock camera keeps the car at (150,135) of the frame, our design at (150,143): the cursor
    // and the box icons keep off move up with it.
    const dy = 135 - value.size.focus[1];
    value.size.focus = [150, 135];
    value.cursor = value.cursor.map(op => shift(op, dy));
    value.events.cursor = [value.events.cursor[0], value.events.cursor[1] + dy, value.events.cursor[2], value.events.cursor[3]];
    // Keep the stock tilt but frame the same stretch as the flat map. Retreat gently after a turn.
    value.camera = {law:'stock', maxFps:5, framing:'manoeuvre', zoomOutPerSecond:.25};
    // Hide the courtyard grid on the HUD only. The route polyline stays visible on every road.
    value.mapStyle.push({
        tags: {any: ['road_minor', 'road_7', 'road_unclassified']},
        elements: ['geometry'], stylers: {visibility: 'off'}
    });
    return value;
}
const api = {theme};
if (typeof module !== 'undefined') module.exports = api;
root.HudStockPrototype = api;
})(typeof globalThis !== 'undefined' ? globalThis : this);
