#version 300 es
precision highp float; precision highp int; precision highp sampler2D;
in vec4 vLight; in float vSoft; out vec4 outColor;
void main() { vec2 q = gl_PointCoord * 2. - 1.; float r = dot(q, q); if (r > 1.) discard; if (vSoft < 0.) { outColor = vec4(mix(vec3(1), vLight.rgb, smoothstep(1., .6, r)), 1.); return; } float disc = smoothstep(1., .82, r) * (.55 + .45 * smoothstep(.3, .95, r)); outColor = vec4(vLight.rgb * mix(disc, exp(-r * 3.6) * (1. - r), vSoft), 1.); }
