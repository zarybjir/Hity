// SVETLO
// Nadsvětelná rychlost: průlet tunelem rozmazaných světel, basy přidávají plyn.
float beam(vec2 d, float z, float t, float k, float s) { float n = noise(d * k + s) * .65 + noise(d * k * 2.7 + s * 2.) * .35; float l = noise(vec2(n * 15. + s, z * 1.3 + t)); return pow(n, 3.) * smoothstep(.42, .85, l) * 3.4; }
vec3 scene(vec2 p, vec2 uv) {
  vec2 c0 = .06 * vec2(sin(uMove * .23), .6 * cos(uMove * .31)), q = p - c0; float r = length(q) + .002, z = .5 / r, t = uMove * 1.5; vec2 d = q / r * rot(.5 * z * .25 + uMove * .05); vec3 c = vec3(0);
  for (int j = 0; j < 3; j++) { float o = 1. + (float(j) - 1.) * (.035 + .05 * uBlow.x), zz = z * o; vec3 ch = j == 0 ? vec3(1, .12, .08) : j == 1 ? vec3(.1, 1, .15) : vec3(.1, .15, 1.2);
    float b = beam(d, zz, t, 9., 3.) + .8 * beam(d, zz * 1.7, t * 1.4, 19., 11.) + .5 * beam(d, zz * 2.3, t * 1.9, 33., 23.); c += ch * b; }
  float reg = noise(d * 1.6 + vec2(z * .5 + t * .25, uSeed)), v = hist(clamp(abs(d.y) * .7 + .08, 0., 1.), clamp(z * .35, 0., 1.)); c *= smoothstep(.05, .3, r); vec3 m = vivid(reg * 1.6 + z * .12 - uMove * .04); c *= m * 1.15 * (.35 + 1.6 * v * v);
  for (int i = 0; i < 6; i++) { float k = float(i) + 1. - fract(uMove * .8), R = .62 / (k * .52), g = abs(r - R * (1. + .04 * sin(6. * atan(d.y, d.x) + k))); float arc = smoothstep(1.1, .7, R) * smoothstep(.35, .7, noise(d * 2.2 + (floor(uMove * .8) + float(i)) * 5.)), w = .012 + .03 * r; float hv = hist(.1 + .12 * k, k / 8.); c += vivid(k * .17 + floor(uMove * .8) * .17) * arc * exp(-g * g / (w * w)) * (.15 + 1.5 * hv * hv); }
  float side = q.x / max(-q.y, .001), road = smoothstep(1.75, 1.6, abs(side)) * step(q.y, 0.); c *= 1. - .86 * road; for (int i = 0; i < 3; i++) { float s = float(i) - 1., l = abs(side - s * .95); c += vivid(.3 * float(i)) * road * smoothstep(.1, .0, l) * (.12 + smoothstep(.55, .9, noise(vec2(z * 3. + t * 3., s * 9.))) * (1. + 2. * uPart.z)) ; }
  c += (vivid(.1 + uMove * .03) * .6 + .5) * .0025 / (r * r + .008) * (.35 + 1.2 * uPart.x); return deep(c * 1.1);
}
