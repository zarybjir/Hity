
// Kapalina: krok proudu, tlaku a barvy. Scéna určí, kudy ji žene (push) a kde přidává barvu (pour).
uniform vec2 uGrid; // rozměr mřížky
uniform float uFade;
vec2 push(vec2 p); vec4 pour(vec2 p);
vec2 cell(vec2 g) { return g / uGrid; }
vec2 place(vec2 uv) { return (uv * uRes - uCenter) / min(uRes.x, uRes.y); }
// Prst kapalinu táhne za sebou a pouští do ní barvu, klepnutí ji rozežene do stran.
vec2 poke(vec2 p) { vec2 f = vec2(0); for (int i = 0; i < 6; i++) { vec4 t = uTouch[i]; if (t.z < .01) continue; vec2 q = p - t.xy; f += (uSlide[i].xy * 16. + q * 300. * exp(-t.w * 9.)) * t.z * exp(-dot(q, q) * 110.); } return f; }
vec4 drip(vec2 p) { vec3 c = vec3(0); for (int i = 0; i < 6; i++) { vec4 t = uTouch[i]; if (t.z < .01) continue; vec2 q = p - t.xy; c += PAINT(floor(uSlide[i].z * 40.)) * exp(-dot(q, q) * 420.) * t.z * (4. + 14. * exp(-t.w * 7.)); } return vec4(c, 0); }
void main() {
  vec2 uv = gl_FragCoord.xy / uGrid, e = 1. / uGrid; vec2 s = span();
#if STEP == 0
  vec2 v = texture(uFlow, uv).xy; v = texture(uFlow, uv - v * uDt / s).xy;
  float l = texture(uFlow, uv - vec2(e.x, 0)).w, r = texture(uFlow, uv + vec2(e.x, 0)).w, b = texture(uFlow, uv - vec2(0, e.y)).w, t = texture(uFlow, uv + vec2(0, e.y)).w, c = texture(uFlow, uv).w;
  vec2 n = vec2(abs(t) - abs(b), abs(l) - abs(r)); n /= length(n) + 1e-4; v += n * vec2(1, 1) * c * uDt * WHIRL * s.x / uGrid.x; // víry se neztrácejí
  v += (push(place(uv)) + poke(place(uv))) * uDt; v *= 1. - .25 * uDt; v *= smoothstep(0., .006, min(min(uv.x, 1. - uv.x), min(uv.y, 1. - uv.y))) ;
  outColor = vec4(clamp(v, -3., 3.), 0, c);
#elif STEP == 1
  vec2 h = s * e * 2.; float dv = (texture(uFlow, uv + vec2(e.x, 0)).x - texture(uFlow, uv - vec2(e.x, 0)).x) / h.x + (texture(uFlow, uv + vec2(0, e.y)).y - texture(uFlow, uv - vec2(0, e.y)).y) / h.y;
  outColor = vec4(texture(uDye, uv).x * .8, dv, 0, 1); // tlak z minula, rozbíhavost
#elif STEP == 2
  vec4 c = texture(uFlow, uv); float h = s.x * e.x; outColor = vec4((texture(uFlow, uv + vec2(e.x, 0)).x + texture(uFlow, uv - vec2(e.x, 0)).x + texture(uFlow, uv + vec2(0, e.y)).x + texture(uFlow, uv - vec2(0, e.y)).x - c.y * h * h) * .25, c.y, 0, 1);
#elif STEP == 3
  vec2 h = s * e * 2.; vec2 v = texture(uFlow, uv).xy - vec2(texture(uDye, uv + vec2(e.x, 0)).x - texture(uDye, uv - vec2(e.x, 0)).x, texture(uDye, uv + vec2(0, e.y)).x - texture(uDye, uv - vec2(0, e.y)).x) / h;
  float w = (texture(uFlow, uv + vec2(e.x, 0)).y - texture(uFlow, uv - vec2(e.x, 0)).y) / h.x - (texture(uFlow, uv + vec2(0, e.y)).x - texture(uFlow, uv - vec2(0, e.y)).x) / h.y; outColor = vec4(v, 0, w);
#else
  vec2 v = texture(uFlow, uv).xy, a = uv - v * uDt / s; vec4 c = texture(uDye, a), k = texture(uDye, uv - v * uDt / s * 1.); // barva se nese proudem
  outColor = max(c * exp(-uFade * uDt) + (pour(place(uv)) + drip(place(uv))) * uDt, 0.);
#endif
}
