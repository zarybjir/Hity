// Převod světla na obrazovku: ostrý obraz se spojí se září, objektiv na krajích lehce rozloží barvy.
vec3 develop(sampler2D scene, sampler2D halo, vec2 uv, float dark) {
  if (dark < -.5) return textureLod(scene, uv, 0.).rgb;
  vec2 d = uv - .5; vec2 k = d * dot(d, d) * .012; vec3 c = vec3(textureLod(scene, uv - k, 0.).r, textureLod(scene, uv, 0.).g, textureLod(scene, uv + k, 0.).b);
  if (dark < .5) return pow(clamp(c, 0., 1.), vec3(.4545)); // papír
  c = c * .8 + textureLod(halo, uv, 0.).rgb * .55; c *= 1.15 - .9 * dot(d, d);
  float m = max(c.r, max(c.g, c.b)) + 1e-5; vec3 a = c / m * (1. - exp(-m * 1.25)); a = mix(a, vec3(1. - exp(-m * .5)), .8 * smoothstep(1.2, 9., m)); // sytost vydrží, jen jádra jsou bílá
  return pow(clamp(a, 0., 1.), vec3(.4545));
}
