// Magnetická kapalina: kovové hroty vyrážejí z hladiny a každý úder běží od kartičky jako vlna.
float metal(vec2 p) {
  float r = length(p), age = clamp((r - uCard) * .32, 0., 1.), lo = trail(.07, age), mi = trail(.42, age); float s = 4.6; vec2 q = p * s + .25 * vec2(sin(p.y * 3. + uMove * .4), cos(p.x * 2. - uMove * .3)); vec2 k = vec2(1., 1.732), a = mod(q, k) - k * .5, b = mod(q - k * .5, k) - k * .5; bool first = dot(a, a) < dot(b, b); vec2 g = first ? a : b, id = q - g;
  float hs = hash(floor(id * 2. + .5)), am = .1 + .95 * lo * lo + .5 * mi * mi * hs; float d = length(g); return am * exp(-sqrt(d * d + .012) * (3. + 2.4 * lo)) * smoothstep(.62, .35, d) * (1. + .15 * hs) + .1 * sin(r * 9. - uMove * 2.) * lo + .06 * noise(p * 5. + uMove * .3);
}
vec3 env(vec3 r) { float a = r.y * .5 + .5; vec3 c = mix(shade(.55), mix(uBase, uB, .6), smoothstep(.15, .6, a)); c = mix(c, uA, smoothstep(.1, .0, abs(a - .58 - .08 * sin(r.x * 3. + uMove * .2)))); c = mix(c, uC, .8 * smoothstep(.12, 0., abs(r.x - .55 + .2 * r.y))); return mix(c, mix(uD, vec3(1), .5), smoothstep(.8, .95, a) + .8 * smoothstep(.07, 0., abs(r.x + .45 - .3 * r.y))); }
vec3 scene(vec2 p, vec2 uv) {
  float e = .007, h = metal(p); vec2 g = vec2(metal(p + vec2(e, 0)) - h, metal(p + vec2(0, e)) - h) / e; vec3 n = normalize(vec3(-g * .26, 1.)); vec3 v = normalize(vec3(p * .35, -1.)); vec3 r = reflect(v, n); vec3 c = env(r) * (.55 + .7 * smoothstep(-.1, .7, h)); float f = pow(1. - max(n.z, 0.), 3.); c = mix(c, uA, f * .35);
  c += vec3(1) * pow(max(dot(r, normalize(vec3(-.4, .6, .7))), 0.), 40.) * .8; return c * (1. - .35 * smoothstep(.12, 0., length(max(abs(p) - uCard, 0.))));
}
