// Výšivka: křížkový vzor se vyšívá od středu podle hudby.
vec3 scene(vec2 p, vec2 uv) {
  p *= 1. - .07 * uBlow.x;
  float s = .036; vec2 q = p / s, id = floor(q), f = fract(q) - .5; vec2 a = abs(id + .5);
  float cloth = .5 + .25 * sin(q.x * 2. * PI * 2.) * sin(q.y * 2. * PI * 2.);
  vec3 c = mix(uBase, tint(.12), .35 * cloth);
  float per = 14., mx = abs(mod(a.x, per) - per * .5), my = a.y, dia = mx + abs(mod(my, 14.) - 7.);
  float age = length(a * s) * .34, v = hist(clamp(dia / 14. * .85, 0., 1.), age), on = 0.; vec3 col = uA;
  if (v > .42 + .16 * hash(id)) { on = 1.; col = dia < 3.5 ? uC : dia < 7.5 ? uA : dia < 10.5 ? uB : uD; }
  if (mod(floor(a.y) + 3., 14.) < 1.) { on = 1.; col = mod(floor(a.x), 4.) < 2. ? uA : uB; if (hist(.05, age) > .6) col = uC; }
  float x = min(abs(f.x - f.y), abs(f.x + f.y)) * .707, in1 = step(max(abs(f.x), abs(f.y)), .44);
  float size = .1 + .1 * v; vec3 thread = col * (.82 + .3 * step(abs(f.x - f.y), abs(f.x + f.y)));
  c = mix(c, c * .72, on * in1 * smoothstep(size + .12, size, x)); return mix(c, thread, on * in1 * smoothstep(size + .03, size - .03, x));
}
