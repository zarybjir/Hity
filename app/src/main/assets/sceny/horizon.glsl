// Horizont událostí: prostor se kolem kartičky ohýbá, hudba padá v zářícím disku dovnitř.
vec3 disc(vec3 h, float up) {
  float r = length(h.xz), x = (r - 2.6) / 9.5; if (x < 0. || x > 1.) return vec3(0); float a = atan(h.z, h.x), sp = uMove * 1.1 + 40. / (r * sqrt(r));
  float age = 1. - x, v = trail(.08 + .5 * abs(fract(a / PI + .25) * 2. - 1.), age * .75); vec2 q = vec2(cos(a - 9. / r - uMove * .5), sin(a - 9. / r - uMove * .5)) * (2.4 + r * .25);
  float n = fbm(q * 1.7 + r * 1.9) , st = .35 + 1.5 * smoothstep(.25, .8, fbm(vec2(r * 5.5 + n * 2.2, 3. + n))); float dop = pow(1. + .62 * h.x / r, 3.);
  vec3 col = mix(mix(uD * uD + .25, uA * uA, smoothstep(0., .22, x)), mix(uC * uC, uB * uB, smoothstep(.45, .9, x)), smoothstep(.12, .6, x));
  return col * st * dop * (.25 + 1.9 * v * v + 1.4 * shock(x, .55)) * smoothstep(0., .03, x) * pow(1. - x, 1.6) * 2.4;
}
vec3 scene(vec2 p, vec2 uv) {
  float tilt = .13 + .05 * sin(uMove * .07); vec2 s = p * rot(.16 + .05 * sin(uTime * .05)); vec3 ro = vec3(0, 0, -17.), v = normalize(vec3(s * .435 / uCard * .33, 1.)); mat2 m = rot(tilt); ro.yz *= m; v.yz *= m;
  vec3 x = ro, hv = cross(x, v); float h2 = dot(hv, hv); vec3 c = vec3(0); float through = 1.; bool fell = false;
  for (int i = 0; i < 64; i++) {
    float r2 = dot(x, x), r = sqrt(r2); if (r < 1.) { fell = true; break; } if (r > 19. && dot(x, v) > 0.) break; float dt = clamp(.13 * r - .02, .05, 1.6); vec3 y = x; v -= 1.5 * h2 * x / (r2 * r2 * r) * dt; x += v * dt;
    if (y.y * x.y < 0.) { vec3 hit = mix(y, x, y.y / (y.y - x.y)); vec3 g = disc(hit, 0.); c += g * through; through *= 1. - .55 * min(1., dot(g, vec3(.4))); }
  }
  if (!fell) { vec3 d = normalize(v); vec2 g = vec2(atan(d.x, d.z), asin(d.y)) * 26.; float st = hash(floor(g)); c += through * (uD * uD + .2) * step(.955, st) * smoothstep(.2, 0., length(fract(g) - .5)) * (.25 + 1.3 * cap(fract(st * 91.)) * fract(st * 57.)); c += through * lamp(d.x * .2 + .6) * .1 * pow(fbm(d.xy * 3. + 5. + uSeed), 2.); }
  return film(c);
}
