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
uniform sampler2D uPond; uniform float uWet;
uniform vec4 uSeat[2], uNow[2], uWas[2]; // palety hráčů: obdélník, barva a síla světla po přechodu vlny a před ním
uniform vec4 uWave; // čelo světla: střed a poloměr, poloměr je v násobcích kratší strany, síla
uniform float uCorner, uClock;
float unit() { return min(uSize.x, uSize.y); }
// Sklon hladiny a místa, kam vlny soustředí světlo.
float deepness = 0.; // jak moc je hladina nakloněná
vec3 pond(vec2 g) {
  if (uWet < .5) return vec3(0); vec2 s = vec2(textureSize(uPond, 0)), e = 1.5 / s, u = g / uSize * s + .5, i = floor(u), f = u - i; u = (i + f * f * f * (f * (f * 6. - 15.) + 10.) - .5) / s; // hladké čtení, jinak by byla vidět mřížka
  vec4 c = texture(uPond, u); float l = texture(uPond, u - vec2(e.x, 0)).r, r = texture(uPond, u + vec2(e.x, 0)).r, b = texture(uPond, u - vec2(0, e.y)).r, t = texture(uPond, u + vec2(0, e.y)).r;
  deepness = 2.2 * length(vec2(r - l, t - b)); return vec3(r - l, t - b, clamp(c.b * 9., -.7, 1.8));
}
//PREVOD
// Světelná síť jako na dně bazénu.
float net(vec2 p, float t) {
  p = mod(p * 6.2832, 6.2832) - 250.; vec2 i = p; float c = 1.;
  for (int n = 0; n < 3; n++) { float s = t * (1. - .28 / float(n + 1)); i = p + vec2(cos(s - i.x) + sin(s + i.y), sin(s - i.y) + cos(s + i.x)); c += 1. / length(vec2(p.x / (sin(i.x + s) / .005), p.y / (cos(i.y + s) / .005))); }
  return min(pow(abs(1.17 - pow(c / 3., 1.4)), 8.), 1.5);
}
float grain(float x) { float i = floor(x), f = x - i; f = f * f * (3. - 2. * f); return mix(fract(sin(i * 12.9898) * 43758.5453), fract(sin((i + 1.) * 12.9898) * 43758.5453), f); }
// Paleta je deska skla, do které svítí hrany. Světlo do ní přinese vlna, která přejde stolem od předchozího hráče.
vec3 lamps(vec3 c, vec2 g) {
  float un = unit(); vec2 q = (g - uWave.xy) / un * vec2(.62, 1.); float r = length(q), gone = uWave.z - r; vec3 water = pond(g);
  float passed = smoothstep(-.03, .05, gone), wake = uWave.w * step(0., gone) * exp(-max(gone, 0.) / .20);
  vec3 all = vec3(0), tint = vec3(0); float in_ = 0.;
  for (int i = 0; i < 2; i++) {
    vec4 s = uSeat[i]; if (s.z <= s.x) continue;
    vec2 m = (s.xy + s.zw) * .5, b = (s.zw - s.xy) * .5 - uCorner, d = abs(g - m) - b; float sd = (length(max(d, 0.)) + min(max(d.x, d.y), 0.) - uCorner) / un;
    float body = smoothstep(.0015, -.0015, sd); in_ = max(in_, body);
    vec4 w = uWas[i], n = uNow[i]; float force = mix(w.a, n.a, passed); vec3 col = mix(w.rgb * w.a, n.rgb * n.a, passed) / max(force, 1e-3); if (force < .004 && wake * n.a < .004) continue; if (force < .01) col = n.rgb;
    float up = clamp((g.y - s.y) / (s.w - s.y), 0., 1.), k = max(-sd, 0.), run = uClock * .22;
    vec2 at = (g - m) / un; at += water.xy * .22; float light = net(at * vec2(1.5, 1.9) + vec2(run * .12, 0.), run * 2.2 + 3.);
    float edge = exp(-k / .0045), near = exp(-k / .030), haze = exp(-k / .11);
    float inner = (.30 + .55 * haze + 1.0 * near + light * (1.1 + 1.0 * uLevel) + max(water.z, 0.) * 1.6 + min(deepness, 1.) * 1.1) * (.8 + .35 * uLevel) + edge * 1.6;
    inner *= 1. + 1.1 * wake; float out_ = 1.1 * exp(-max(sd, 0.) / .012) + .55 * exp(-max(sd, 0.) / .075); out_ *= .75 + .35 * uLevel + .9 * wake;
    vec3 deep = pow(col, vec3(2.4)); // sytější v hloubce skla, světlejší na hraně
    vec3 l = mix(deep, col, .35 * clamp(inner - .6, 0., 1.)) * inner * 1.25 + vec3(1) * (edge * .9 + light * light * light * .5 + .12 * wake * near + .25 * max(water.z, 0.) * max(water.z, 0.));
    all += force * mix(mix(deep, col, .4) * out_, l, body); tint = max(tint, col * force);
  }
  if (in_ > 0.) c = mix(c, uDark > .5 ? vec3(.020, .030, .062) : vec3(.045, .085, .125), in_ * (uDark > .5 ? .66 : .84));
  if (uWave.w > .01 && gone > -.04 && gone < .75) { // samo světlo: jasný okraj a za ním závoj vláken, která dohasínají různě rychle
    vec3 to = uNow[0].a > uNow[1].a ? uNow[0].rgb : uNow[1].rgb, was = max(uWas[0].rgb * uWas[0].a, uWas[1].rgb * uWas[1].a); if (dot(was, was) < .01) was = to;
    float a = atan(q.x, q.y) + water.x * .03, n = grain(a * 34. + uClock * .7), m = grain(a * 90. - uClock * 1.3 + 40.), len = .03 + .34 * n * n, k = max(gone, 0.), up = smoothstep(-.010, .004, gone - .012 * (n - .5));
    float hair = up * smoothstep(.75, .45, k) * exp(-k / len) * (.25 + 1.1 * n * m + .8 * m * m * m), tip = up * exp(-k / .012) * (.5 + .8 * n); vec3 c1 = mix(to, was, clamp(k / .30, 0., 1.));
    all += uWave.w * (pow(c1, vec3(1.8)) * hair * 2.6 + c1 * tip * 1.4 + vec3(tip * .5 + hair * hair * .10)) * mix(1., .75, in_);
  }
  float m = max(all.r, max(all.g, all.b)) + 1e-4; vec3 lit = all / m * (1. - exp(-1.25 * m)); lit = mix(lit, vec3(1. - exp(-.25 * m)), .35 * smoothstep(1.2, 5., m)); // barva hráče vydrží i v silném světle
  if (uDark < .5 && in_ < 1.) { float a = clamp(dot(all, vec3(.4)), 0., 1.); vec3 ink = all / (max(all.r, max(all.g, all.b)) + 1e-3); return mix(c * mix(vec3(1), ink, a * .8), 1. - (1. - c) * (1. - lit), in_); } // na bílém stole světlo barví
  return 1. - (1. - c) * (1. - lit);
}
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
  float seen = uWave.w > .01 ? smoothstep(-.02, .06, uWave.z - length((g - uWave.xy) / unit() * vec2(.62, 1.))) : 0.; // nový obraz odhalí až vlna světla
  c = lamps(mix(uOld, c, max(seen, uFade * uFade * uFade)), g); // palety svítí dál i při změně skladby
  float n = fract(sin(dot(g, vec2(12.9898, 78.233))) * 43758.5453) - .5;
  outColor = vec4(c + n / 170., 1.);
}
