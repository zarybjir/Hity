
// Kapalina: krok proudu, tlaku a barvy. Scéna určí, kudy ji žene (push) a kde přidává barvu (pour).
uniform vec2 uGrid; // rozměr mřížky
uniform float uFade;
vec2 push(vec2 p); vec4 pour(vec2 p);
vec2 cell(vec2 g) { return g / uGrid; }
vec2 place(vec2 uv) { return (uv * uRes - uCenter) / min(uRes.x, uRes.y); }
void main() {
  vec2 uv = gl_FragCoord.xy / uGrid, e = 1. / uGrid; vec2 s = span();
#if STEP == 0
  vec2 v = texture(uFlow, uv).xy; v = texture(uFlow, uv - v * uDt / s).xy;
  float l = texture(uFlow, uv - vec2(e.x, 0)).w, r = texture(uFlow, uv + vec2(e.x, 0)).w, b = texture(uFlow, uv - vec2(0, e.y)).w, t = texture(uFlow, uv + vec2(0, e.y)).w, c = texture(uFlow, uv).w;
  vec2 n = vec2(abs(t) - abs(b), abs(l) - abs(r)); n /= length(n) + 1e-4; v += n * vec2(1, 1) * c * uDt * WHIRL * s.x / uGrid.x; // víry se neztrácejí
  v += push(place(uv)) * uDt; v *= 1. - .25 * uDt; v *= smoothstep(0., .006, min(min(uv.x, 1. - uv.x), min(uv.y, 1. - uv.y))) ;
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
  outColor = max(c * exp(-uFade * uDt) + pour(place(uv)) * uDt, 0.);
#endif
}
