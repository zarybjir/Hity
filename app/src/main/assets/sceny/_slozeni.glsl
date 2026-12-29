#version 300 es
precision highp float; precision highp int; precision highp sampler2D;
// Celý stůl: vizualizace ve své ploše, mimo ni barva podkladu a slabé světlo, které z ní prosvítá.
uniform sampler2D uScene, uGlow;
uniform float uLight;
uniform vec2 uSize;
uniform vec4 uBox;       // plocha vizualizace: levý, dolní, pravý a horní okraj
uniform vec3 uBase, uA, uOld;
uniform float uFade, uDark, uEdge, uOn, uLevel;
out vec4 outColor;
//PREVOD
vec3 blur(vec2 uv, float lod) {
  vec2 e = .7 * exp2(lod) / vec2(textureSize(uScene, 0));
  return (textureLod(uScene, uv + e * vec2(1, .4), lod).rgb + textureLod(uScene, uv + e * vec2(-.4, 1), lod).rgb + textureLod(uScene, uv + e * vec2(-1, -.4), lod).rgb + textureLod(uScene, uv + e * vec2(.4, -1), lod).rgb) * .25;
}
vec3 shown(vec3 c) { return uLight > .5 ? pow(clamp(uDark > .5 ? 1. - exp(-c * 1.2) : c, 0., 1.), vec3(.4545)) : c; }
void main() {
  vec2 g = gl_FragCoord.xy, uv = (g - uBox.xy) / (uBox.zw - uBox.xy);
  float under = uBox.y < 1. ? -1e4 : uBox.y - g.y, over = uBox.w > uSize.y - 1. ? -1e4 : g.y - uBox.w, away = max(under, over);
  vec3 c = mix(uBase, uA, uLevel * .14 * (1. - uv.y * .5)); // vypnutá vizualizace nechá jen barvu stolu
  if (uOn < .5) { finger((uv - uMid) * uShape); c = 1. - (1. - c) * (1. - uA * .4 * min(tap, 1.3)); }
  if (uOn > .5) {
    c = mix(uBase, shown(blur(clamp(uv, .06, .94), 5.5)), .3 * exp(-max(away, 0.) / (.16 * uSize.y)));
    if (away < 0.) {
      vec3 s = develop(uScene, uGlow, uv, uLight > .5 ? uDark : uDark > .5 ? -1. : -2.);
      if (uDark > .5 && uLight < .5) s = 1. - (1. - s) * (1. - .28 * max(blur(uv, 2.) - uBase, 0.)) * (1. - .28 * max(blur(uv, 4.) - uBase, 0.)); // záře na tmavém stole
      c = mix(c, s, smoothstep(0., uEdge, -away));
    }
  }
  float n = fract(sin(dot(g, vec2(12.9898, 78.233))) * 43758.5453) - .5;
  outColor = vec4(mix(uOld, c, uFade) + n / 170., 1.);
}
