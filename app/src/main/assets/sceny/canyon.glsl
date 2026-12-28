// SVETLO
// Kaňon: řady ekvalizéru letí z hloubky po podlaze i po stropě, barvy běží od středu do stran.
vec3 scene(vec2 p, vec2 uv) {
  float roll = uMove * 1.1, fr = fract(roll), a = abs(p.y); vec3 c = uBase * uBase + vivid(.62) * .02 * exp(-a * 5.) * (1. + 3. * uPart.x);
  for (int i = 25; i >= 0; i--) {
    float k = float(i) + 1. - fr, z = .8 + k * .17, id = floor(roll) + float(i), X = p.x * z / .052, cx = floor(X), u = clamp(abs(cx + .5) / 40., 0., 1.), v = hist(.03 + .9 * u, k / 32.), Y = .5 * 1.06 - a * z * .92 + .22 * u * u;
    float up = v * v * v * (.42 + .2 * (1. - u)) + .035 + .05 * v; if (Y < 0. || Y > up + .02) continue;
    vec2 f = vec2(abs(fract(X) - .5), abs(fract(Y / .026) - .5)); if (abs(cx + .5) > 40.) continue; float w = z * px() / .052, on = smoothstep(.34 + w, .34 - w, f.x) * smoothstep(.42, .3, f.y) * step(floor(Y / .026) * .026, up), tip = smoothstep(.05, 0., abs(Y - up));
    vec3 m = spec(.02 + u * .82 + uSeed * .05 + .1 * Y); m = mix(m, vivid(u * .7), .35); float fog = exp(-k * .1); c = mix(c, m * (.22 + 2.2 * v * v + 1.2 * tip * v) * fog + m * .12 * uBlow.x * fog, on * (.35 + .65 * fog));
  }
  c += (spec(.02 + uSeed * .05) * .6 + .4) * .05 / (abs(p.x) * 3. + a * 9. + .06) * (.3 + uBlow.x + uPart.x); return deep(c * 1.1);
}
