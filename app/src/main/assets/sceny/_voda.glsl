#version 300 es
precision highp float; precision highp int; precision highp sampler2D;
// Tenká vrstva kapaliny pod sklem: vlny od prstů a od předání tahu se šíří, odrážejí od okrajů a skládají se.
uniform sampler2D uPond; // R výška, G rychlost, B vypuklost (soustředí světlo)
uniform vec2 uGrid; // rozměr mřížky
uniform vec2 uSpan; // rozměr stolu, kratší strana je 1
uniform float uKeep, uFirst; // kolik vlnění zůstane po kroku, první krok snímku
uniform vec4 uTouch[6], uSlide[6]; // prsty v souřadnicích stolu
uniform vec4 uFront; // čelo světla: střed, poloměr, síla
out vec4 outColor;
void main() {
  ivec2 g = ivec2(gl_FragCoord.xy), top = ivec2(uGrid) - 1;
#define AT(x, y) texelFetch(uPond, clamp(g + ivec2(x, y), ivec2(0), top), 0).r
  vec2 c = texelFetch(uPond, g, 0).rg; float around = AT(1, 0) + AT(-1, 0) + AT(0, 1) + AT(0, -1);
  c.g = (c.g + (around - 4. * c.r) * .40) * uKeep; c.r = mix(c.r, around * .25, .06) * .9995 + c.g; // jemné zuby mřížky se rozplynou
  if (uFirst > .5) {
    vec2 p = gl_FragCoord.xy / uGrid * uSpan;
    for (int i = 0; i < 6; i++) { vec4 t = uTouch[i]; if (t.z < .01) continue; vec2 q = p - t.xy; float s = min(length(uSlide[i].xy), 2.); c.g -= t.z * (exp(-t.w * 24.) * .42 + .075 * s) * exp(-dot(q, q) * 520.); }
    if (uFront.w > .01) { vec2 q = (p - uFront.xy) * vec2(.62, 1.); float d = (length(q) - uFront.z) / .022; c.g -= uFront.w * .020 * exp(-d * d) * (1.3 * sin(atan(q.x, q.y) * 23.) * sin(atan(q.x, q.y) * 9. + 1.)); }
  }
  outColor = vec4(clamp(c, -4., 4.), mix(texelFetch(uPond, g, 0).b, 4. * c.r - around, .35), 1.);
}
