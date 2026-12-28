// Příliv: moře z tisíců světel v hlubokém prostoru. Vlny jsou poslední vteřiny skladby, zaostřeno je na střed.
vec3 scene(vec2 p, vec2 uv) {
  float T = tall(), hz = T * .62, roll = uMove * .5, fr = fract(roll), n0 = floor(roll); vec3 c = lamp(.55) * .09 * exp(-abs(p.y - hz) * 7.) * (.5 + 2. * soft(.3));
  for (int i = 0; i < 44; i++) {
    float k = float(i) + 1. - fr, id = n0 + float(i), z = .5 + k * k * .0035 + k * .06, s = .62 / z, off = .5 * mod(id, 2.), sp = .085, cx = floor(p.x / s / sp - off + .5), wx = (cx + off) * sp, age = k / 44.;
    float u = clamp(abs(wx) * .2 + .03, 0., .95), lift = .1 * sin(wx * 1.7 + id * .16 + uSeed) + .05 * sin(wx * 4.3 - id * .23), low = p.y - hz - (lift - .78) * s; if (low < -.03 || low > .38 * s + .03) continue; float v = hist(u, age * .7), y = .3 * v * v * (1.25 - .6 * u) + lift; vec2 at = vec2(wx * s, hz + (y - .78) * s); float R = min(abs(1. / z - .62) * .011 + .0016 + px() * .5, sp * s * .5), d = length(p - at), blur = .0034 / R;
    c += mix(lamp(.05 + u * .6 + .25 * age), uD * uD + .3, v * v * .55) * (.1 + 2.6 * v * v) * smoothstep(R + px(), R * .45, d) * min(blur * blur, 1.6) * exp(-k * .03);
  }
  return film(c * 1.5);
}
