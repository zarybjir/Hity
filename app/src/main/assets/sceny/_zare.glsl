#version 300 es
precision highp float; precision highp int; precision highp sampler2D;
// Záře: světlé body prosvítají do okolí v šesti velikostech, jako v objektivu.
uniform sampler2D uScene; uniform vec2 uSize; uniform float uWarm; out vec4 outColor;
vec3 cubic(vec2 uv, float lod) { vec2 s = vec2(textureSize(uScene, int(lod))), q = uv * s - .5, f = fract(q), i = q - f; vec2 a = (1. - f) * (1. - f) * (1. - f) / 6., d = f * f * f / 6., b = (4. - 6. * f * f + 3. * f * f * f) / 6., c = 1. - a - b - d; vec2 g0 = a + b, g1 = c + d, h0 = b / g0 - .5, h1 = d / g1 + 1.5;
  return g0.y * (g0.x * textureLod(uScene, (i + vec2(h0.x, h0.y)) / s, lod).rgb + g1.x * textureLod(uScene, (i + vec2(h1.x, h0.y)) / s, lod).rgb) + g1.y * (g0.x * textureLod(uScene, (i + vec2(h0.x, h1.y)) / s, lod).rgb + g1.x * textureLod(uScene, (i + vec2(h1.x, h1.y)) / s, lod).rgb); }
void main() { vec2 uv = gl_FragCoord.xy / uSize; vec3 c = vec3(0); float w[6] = float[](.30, .24, .18, .13, .09, .06); for (int i = 0; i < 6; i++) c += cubic(uv, float(i) + 1.) * w[i]; outColor = vec4(c, 1.); }
