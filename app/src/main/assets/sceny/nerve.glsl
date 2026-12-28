// SVETLO
// Nerv: vlákna světla se sbíhají do kartičky a každý tón po nich vyběhne ven jako vzruch.
vec3 scene(vec2 p, vec2 uv) { float r = length(p * vec2(.5, 1.)); vec3 c = uBase * uBase * .4; float n = fbm(p * vec2(1.3, 2.2) + vec2(uMove * .04, uSeed)), f = fbm(p * 5. + n * 4. - uMove * .06); c += mix(glow(.55), glow(.15), smoothstep(-1., 1., p.x)) * n * n * f * .09; c += (glow(.35) + .5) * (.0004 + .0016 * uBlow.x + .0006 * uPart.x) / (r * r + .0012); return c; }
// TELO 110000
float path(float x, float k, float side) { vec3 g = rnd(k + side * 300.); float o = (floor(mod(k, 60.) / 5.) + .5) / 6. - 1.; o += (g.x - .5) * .16; float a = x / 1.9, open = pow(a, 1.35); return open * (1.15 * o + .20 * sin(x * (1.7 + 1.2 * g.y) - uMove * (.22 + .2 * g.x) + o * 3.) + .07 * sin(x * (4.5 + 3. * g.z) - uMove * .6 + g.x * 40.)) + .012 * sin(x * 21. - uMove * 4. + g.y * 9.) * a * band(.05 + .8 * abs(o)); }
void spot(float i) {
  vec3 h = rnd(i); float side = mod(i, 2.) < .5 ? -1. : 1., j = floor(i * .5), S = 60.; bool spark = i > 102000.; float k = mod(j, S), u = (floor(j / S) + h.x) / 850.; if (spark) u = fract(h.x + uMove * (.05 + .12 * h.y)); vec3 g = rnd(k + side * 300.); float x = .02 + 1.95 * u, y = path(x, k, side); if (spark) y += (h.z - .5) * .16 * (.2 + u) + .02 * sin(uMove * 1.5 + h.y * 50.);
  float b = .04 + .84 * abs(floor(k / 5.) / 5.5 - 1.), v = tone(clamp(b, 0., 1.), u * .55).r, z = 1. + .55 * (g.z - .5) * u * 2.; vec3 m = side < 0. ? mix(glow(.42), glow(.62), g.y) : mix(glow(.12), glow(.92), g.y); m = mix(m, vec3(1), .45 * v * v + .5 * exp(-u * 9.)); at = vec2(side * x, y);
  if (spark) lens(z, 1., .05 * u * h.z + .001, .0012 + .002 * h.z * h.z, m, 1.2 * (.15 + 3. * v * v)); else lens(z, 1.0, .010, .0010, m, 1.5 * (.34 + 3.2 * v * v) * mix(.5, 1., g.x)); }
