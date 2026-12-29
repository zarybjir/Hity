// Hudba hýbe celým obrazem: nástup ho přitáhne ke kartičce a pošle od ní vlnu, hlasitost řídí jas a záři.
uniform float uPulse, uSwell; uniform vec2 uMid, uShape; uniform vec3 uWaves[6]; // vlna: stáří, síla, podíl výšek
uniform vec4 uTouch[6], uSlide[6]; // prsty: místo, síla, stáří; rychlost
float tap = 0.; // světlo pod prsty, nastaví ho finger
vec2 finger(vec2 p) { // prst obraz pod sebou vyboulí, táhne za sebou a klepnutí od něj pošle kruh
  vec2 o = vec2(0); for (int i = 0; i < 6; i++) { vec4 t = uTouch[i]; if (t.z < .01 && t.w > 1.2) continue; vec2 q = p - t.xy; float r = length(q) + 1e-4, e = t.z * exp(-r * r * 30.), d = (r - .05 - t.w * .85) / .055, a = exp(-t.w * 2.6) * smoothstep(0., .05, t.w) * exp(-d * d * .22) * cos(d * 1.7);
    o -= q * .75 * e + uSlide[i].xy * .08 * e + q / r * a * .06; tap += e * .75 + a * .75; }
  tap = max(tap, 0.); return o;
}
vec3 stir(vec2 uv, float force) { // posunuté místo a světlo na hřebeni vln
  vec2 p = (uv - uMid) * uShape; float r = length(p) + 1e-4, k = 1. - (.055 * uPulse + .02 * uSwell) * force, l = 0.;
  for (int i = 0; i < 6; i++) { vec3 w = uWaves[i]; if (w.x > 1.4) continue; float d = (r - .12 - w.x * 1.7) / .085, a = w.y * exp(-w.x * 2.) * smoothstep(0., .04, w.x), e = exp(-d * d); k -= a * e * d * .06 * force / max(r, .25); l += a * e; }
  return vec3(uMid + (p * k + finger(p)) / uShape, l);
}
float ink(float ridge) { return .55 + .55 * uSwell + 1.3 * uPulse + .9 * ridge; } // na papíře s hudbou houstne barva, bílá zůstane bílá
vec3 image(sampler2D scene, sampler2D halo, vec2 uv, float dark) {
  bool paper = dark < -1.5 || dark > -.5 && dark < .5; vec3 q = stir(uv, paper ? 2. : 1.); // bílý papír nesmí blikat, hýbe se proto víc
  uv = clamp(q.xy, .002, .998);
  if (dark < -.5) { vec3 c = textureLod(scene, uv, 0.).rgb; if (paper) { float m = max(c.r, max(c.g, c.b)) + 1e-4; return clamp(m * pow(c / m, vec3(ink(q.z))) * mix(.74 + .26 * uSwell + .3 * uPulse + .3 * q.z, 1., smoothstep(.8, .93, m)), 0., 1.); } return clamp(c * (.72 + .28 * uSwell + .3 * uPulse + .35 * q.z), 0., 1.); }
  vec2 d = uv - .5; vec2 k = d * dot(d, d) * .012; vec3 c = vec3(textureLod(scene, uv - k, 0.).r, textureLod(scene, uv, 0.).g, textureLod(scene, uv + k, 0.).b);
  if (dark < .5) { return pow(clamp(c, 0., 1.), vec3(.4545 * ink(q.z))); }
  c = c * .8 * (.38 + .75 * uSwell + 1.1 * uPulse + 1.6 * q.z) + textureLod(halo, uv, 0.).rgb * (.2 + .45 * uSwell + 1.3 * uPulse + .8 * q.z); c *= 1.15 - .9 * dot(d, d);
  float m = max(c.r, max(c.g, c.b)) + 1e-5; vec3 a = c / m * (1. - exp(-m * 1.25)); a = mix(a, vec3(1. - exp(-m * .5)), .8 * smoothstep(1.2, 9., m)); // sytost vydrží, jen jádra jsou bílá
  return pow(clamp(a, 0., 1.), vec3(.4545));
}

vec3 develop(sampler2D scene, sampler2D halo, vec2 uv, float dark) { // pod prstem se obraz rozzáří vlastní barvou, na papíře ji nechá zhoustnout
  vec3 c = image(scene, halo, uv, dark); if (tap < .004) return c; float k = min(tap, 1.3);
  return dark < -1.5 || dark > -.5 && dark < .5 ? c * mix(vec3(1), uA * .8, .75 * min(k, 1.)) : 1. - (1. - min(c * (1. + .7 * k), 1.)) * (1. - uA * .42 * k);
}
