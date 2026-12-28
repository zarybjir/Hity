// Zatmění: kartička zakrývá slunce, po stranách šlehají vlákna koróny. Délku paprsků kreslí spektrum.
float fil(vec2 d, float r, float k, float t) { return noise(d * k + vec2(r * 1.3 - t, t * .3)); }
vec3 scene(vec2 p, vec2 uv) {
  float r = length(p), R = uCard * 1.28; vec2 d = p / max(r, 1e-3); float t = uMove * .35, x = max(r - R, 0.), a = atan(p.y, p.x); d *= rot(.35 * sin(x * 2.2 - t * .4) * x + .1 * t);
  float w = abs(fract(a / PI + .5) * 2. - 1.); w = w * .82 + .06; float v = trail(w, clamp(x * .28, 0., 1.)); float n = .5 * fil(d, r, 5., t) + .3 * fil(d, r * 1.7, 13., t * 1.4) + .2 * fil(d, r * 2.3, 37., t * 1.9), f = pow(1. - abs(2. * n - 1.), 5.), g = pow(1. - abs(2. * (.6 * fil(d, r * .8, 21., t) + .4 * fil(d, r, 63., t * 1.3)) - 1.), 7.);
  float len = .16 + .85 * v * v; vec3 c = mix(uD * uD + .3, uA * uA, smoothstep(0., .35, x)) * exp(-x / (len * .42)) * (.1 + 2.2 * f); c += mix(uA * uA, uB * uB, smoothstep(.1, .9, x)) * exp(-x / (len * 1.3)) * (.05 + 1.5 * g + .7 * f * f); c += lamp(.5 + x * .3 + n * .3) * exp(-x * 1.1) * (.05 + .55 * pow(n, 3.) * (1. + 2. * v));
  c += (uD * uD + .5) * .02 / (abs(r - R) + .012) * (.5 + uBlow.x); c += mix(uC * uC, vec3(1), .2) * shock(x, .9) * (.2 + 2. * f + g) * .9;
  vec2 q = p * 23.; float st = hash(floor(q)); c += (uD * uD) * step(.975, st) * smoothstep(.2, 0., length(fract(q) - .5)) * (.15 + .9 * cap(fract(st * 77.))) * smoothstep(.2, .9, x); c *= smoothstep(R - .012, R + .01, r); return film(c * 1.15);
}
