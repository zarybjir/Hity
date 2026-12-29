#version 300 es
precision highp float; precision highp int; precision highp sampler2D;
// Společný základ scén. Scéna vrací barvu pro bod p: střed je skrytá kartička, jednotka kratší strana plochy, y nahoru.
uniform sampler2D uAudio; // řádek je okamžik v čase: R pásma, G vlna, B špičky, A pomalá pásma
uniform sampler2D uPrev;  // předchozí snímek
uniform vec2 uRes, uCenter; // rozměr plochy a střed v pixelech
uniform float uCard;      // poloviční strana skryté kartičky
uniform float uTime, uMove, uDt, uRow, uNow, uSeed, uEnergy, uSpin, uDark, uDrive; // uDrive: 0 klidná skladba, 1 bicí
uniform vec3 uPart;       // basy, středy, výšky
uniform vec3 uBlow;       // údery kopáku, virblu a činelu
uniform vec4 uHits[8];    // poslední údery: stáří, síla, náhodné číslo, pořadí
uniform vec4 uTouch[6];   // prsty na stole: místo, síla stisku, stáří
uniform vec4 uSlide[6];   // rychlost prstu a náhodné číslo dotyku
uniform vec4 uFrom[6];    // kde dotyk začal
uniform vec3 uBase, uA, uB, uC, uD;
uniform sampler2D uDye, uFlow; // barva a proud kapaliny
#ifndef BODY
out vec4 outColor;
#endif
const float PI = 3.14159265;

float hash(float n) { return fract(sin(n * 12.9898 + 4.1) * 43758.5453); }
float hash(vec2 v) { v = fract(v * vec2(123.34, 456.21)); v += dot(v, v + 45.32); return fract(v.x * v.y); }
float noise(vec2 v) { vec2 i = floor(v), f = fract(v); f = f * f * (3. - 2. * f);
  return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y); }
float fbm(vec2 v) { float s = 0., a = .5; for (int i = 0; i < 4; i++) { s += a * noise(v); v = v * 2.03 + 17.1; a *= .5; } return s; }
mat2 rot(float a) { float c = cos(a), s = sin(a); return mat2(c, -s, s, c); }
vec4 tone(float x, float age) { return texture(uAudio, vec2(clamp(x, .004, .996), uRow - clamp(age, 0., 1.) * .95)); }
vec4 now(float x) { return texture(uAudio, vec2(clamp(x, .004, .996), uNow)); }
float band(float x) { return now(x).r; }
float soft(float x) { return now(x).a; }
float cap(float x) { return now(x).b; }
float wav(float x) { return now(x).g * 2. - 1.; }
float wave(float x) { float w = 0.; for (int i = -3; i <= 3; i++) w += wav(clamp(x + float(i) * .012, 0., 1.)); return w / 7.; } // vlna bez drobných zubů
float hist(float x, float age) { return tone(x, age).r; }   // jak znělo pásmo před chvílí, 1 jsou asi 3 s
float trail(float x, float age) { return (hist(x, age) + hist(x, age + .02) + hist(x, age + .04) + hist(x, age + .06)) * .25; }
vec3 pick(float i) { i = mod(floor(i + .5), 4.); return i < .5 ? uA : i < 1.5 ? uB : i < 2.5 ? uC : uD; }
vec3 ramp(float x) { x = clamp(x, 0., 1.) * 4.; return x < 1. ? mix(uBase, uB, x) : x < 2. ? mix(uB, uA, x - 1.) : x < 3. ? mix(uA, uC, x - 2.) : mix(uC, uD, x - 3.); }
vec3 shade(float k) { return mix(uBase, uDark > .5 ? vec3(0) : vec3(1), k); }  // podklad dál od barev
vec3 tint(float k) { return mix(uBase, uDark > .5 ? vec3(1) : vec3(0), k); }   // podklad blíž k obrysům
float px() { return 1.5 / min(uRes.x, uRes.y); }
float edge(float d) { float w = px(); return smoothstep(w, -w, d); }           // vyplněný tvar podle vzdálenosti
vec3 prev(vec2 p) { return textureLod(uPrev, (p * min(uRes.x, uRes.y) + uCenter) / uRes, 0.).rgb; }
float wide() { return uRes.x / min(uRes.x, uRes.y) * .5; }                     // poloviční šířka plochy
vec3 hi() { return uDark > .5 ? mix(uD, vec3(1), .25) : vec3(1, .97, .9); }     // nejsvětlejší barva: slunce, dým, odlesky
vec2 uv0(vec2 p) { return (p * min(uRes.x, uRes.y) + uCenter) / uRes; }          // z místa scény do obrázku
vec2 span() { return uRes / min(uRes.x, uRes.y); }                             // rozměr plochy
float tall() { return uRes.y / min(uRes.x, uRes.y) * .5; }                     // poloviční výška plochy
float seg(vec2 p, vec2 a, vec2 b) { vec2 q = p - a, d = b - a; return length(q - d * clamp(dot(q, d) / dot(d, d), 0., 1.)); } // vzdálenost od úsečky
float smin(float a, float b, float k) { float h = max(k - abs(a - b), 0.) / k; return min(a, b) - h * h * k * .25; }           // slití tvarů
float voice(float age) { return (hist(.45, age) + hist(.53, age) + hist(.61, age) + hist(.69, age)) * .25; }                  // zpěv a melodie
float pitch(float age) { float s = .02, m = 0.; for (int i = 0; i < 9; i++) { float x = .36 + .05 * float(i), v = hist(x, age); v *= v * v; s += v; m += v * float(i) / 8.; } return m / s; } // výška melodie 0 až 1
// Svícení: barvy se sčítají jako světlo a nakonec se převedou jako na filmu, přepaly přejdou do bílé.
vec3 lamp(float t) { t = fract(t) * 4.; float i = floor(t); vec3 c = mix(pick(i), pick(i + 1.), smoothstep(0., 1., t - i)); return c * c; } // plynulý kruh barev stolu
vec3 film(vec3 c) { c = max(c + uBase * uBase, 0.); c = c * (2.51 * c + .03) / (c * (2.43 * c + .59) + .14); return pow(clamp(c, 0., 1.), vec3(.4545)); }
vec3 spec(float t) { vec3 c = .5 + .5 * cos(2. * PI * (t + vec3(0, .33, .67))); return c * c; } // celá duha
vec3 vivid(float t) { vec3 c = mix(spec(t + uSeed * .137), lamp(t) * 1.2, .3); return max(mix(vec3(dot(c, vec3(.33))), c, 1.4), 0.); } // duha přibarvená stolem
vec3 neon(float t) { vec3 c = lamp(t + uSeed * .11); return max(mix(vec3(dot(c, vec3(.33))), c, 1.45), 0.) * 1.15; }                // sytější barvy stolu, když by duha neladila
vec3 rich(vec3 c) { c = max(c, 0.); float m = max(c.r, max(c.g, c.b)) + 1e-4; return pow(clamp(mix(c / m, vec3(1), .85 * smoothstep(1.4, 7., m)) * (1. - exp(-1.35 * m)), 0., 1.), vec3(.56)); } // jako film, ale barvy zůstanou syté i v přepalu
vec3 deep(vec3 c) { return pow(max(c, 0.), vec3(1.5)) * .85; } // světlo s hlubokými stíny
vec3 dye(float t) { return pow(clamp(vivid(t), 0., 1.), vec3(.55)); }          // tatáž jako barva na papíře
uint pcg(uint v) { v = v * 747796405u + 2891336453u; v = ((v >> ((v >> 28u) + 4u)) ^ v) * 277803737u; return (v >> 22u) ^ v; }
vec3 rnd(float i) { uint a = pcg(uint(int(i))), b = pcg(a), c = pcg(b); return vec3(uvec3(a, b, c) >> 8u) / 16777216.; } // náhoda pro částici
vec2 hash2(vec2 v) { return vec2(hash(v), hash(v + 17.3)); }
float beatAt(vec2 p, float size) { float s = 0.; for (int i = 0; i < 8; i++) { vec4 h = uHits[i]; vec2 at = vec2((hash(h.z) * 2. - 1.) * wide(), (hash(h.z + 3.) * 2. - 1.) * tall()); s += h.y * exp(-h.x * 3.5) * smoothstep(0., .05, h.x) * exp(-dot(p - at, p - at) / (size * size)); } return s; } // záblesky úderů
float shock(float r, float speed) { float s = 0.; for (int i = 0; i < 8; i++) { vec4 h = uHits[i]; float d = r - h.x * speed; s += h.y * exp(-d * d * 90.) * exp(-h.x * 1.6); } return s; } // kruhové vlny od kartičky
vec3 glow(float t) { vec3 c = neon(t); return c * c * 1.6 + c * .25; }         // barva světla: hluboká a sytá
#ifndef BODY
vec3 scene(vec2 p, vec2 uv);
void main() {
  vec2 p = (gl_FragCoord.xy - uCenter) / min(uRes.x, uRes.y);
#ifdef LIGHT
  outColor = vec4(min(max(scene(p, gl_FragCoord.xy / uRes), 0.), 60.), 1.); // světlo bez horní meze, na obrazovku ho převede _zare
#else
  vec3 c = clamp(scene(p, gl_FragCoord.xy / uRes), 0., 1.);
  outColor = vec4(c + (hash(gl_FragCoord.xy) - .5) / 255., 1.); // zrno proti pruhům v přechodech
#endif
}
#endif
