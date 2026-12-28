// Geometrické dílky ve stylu Bauhausu: každý hraje jedno pásmo, údery je přetáčejí.
vec3 scene(vec2 p, vec2 uv) {
  p *= 1. - .05 * uBlow.x;
  float s = .25; vec2 q = p / s + vec2(.5, .5), id = floor(q), f = fract(q) - .5;
  float n = hash(id + uSeed), b = hash(id * 1.7 + 3.1), v = band(b * .85), t = (uSpin + n * 6.) / 6., st = floor(t), k = smoothstep(.0, .8, clamp((t - st) * 6., 0., 1.));
  f = rot((st + k + floor(n * 4.)) * PI * .5) * f;
  float kind = floor(hash(id + 7.7 + uSeed) * 6.), z = .1 + .44 * v;
  vec3 bg = pick(n * 40.), fg = pick(n * 40. + 1. + floor(b * 2.99));
  if (n > .62) bg = shade(.0); vec3 c = mix(bg, tint(.0), .0);
  float d = kind < 1. ? length(f) - z : kind < 2. ? length(f + .5) - (.25 + .75 * v) : kind < 3. ? max(length(f - vec2(0, .5 - z)) - z * 1.4, -f.y - .5 + .02) :
    kind < 4. ? abs(fract(f.x * 4.) - .5) * .25 - .115 * v - .01 : kind < 5. ? f.x + f.y + .5 - v * 1.1 : max(abs(f.x), abs(f.y)) - z * .85;
  c = mix(c, fg, edge(d * s));
  if (kind < 1. || kind > 4.5) c = mix(c, pick(n * 40. + 2.), edge((length(f) - z * .45 * (1. - .4 * uBlow.x)) * s));
  if (kind > .5 && kind < 1.5) c = mix(c, bg, edge((length(f + .5) - (.15 + .4 * v)) * s));
  return c;
}
