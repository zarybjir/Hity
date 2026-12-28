// Porcelán: hluboké vrstvy zvlněných hran, mezi kterými leží stín. Tvar hran kreslí hudba.
vec3 scene(vec2 p, vec2 uv) {
  vec2 q = p * rot(.32 + .06 * sin(uTime * .04)); float L = wide() + tall(); vec3 lo = uDark > .5 ? uBase * uBase * .6 : mix(uBase, uB, .35) * .55, body = uDark > .5 ? mix(uBase, uB, .35) : mix(uBase, vec3(1), .55); vec3 c = lo; float N = 13.;
  for (int i = 0; i < 13; i++) {
    float k = float(i), z = k / 12., v = trail(.06 + .8 * z, clamp(abs(q.x) / L, 0., 1.) * .45), s = mix(1.6, .75, z);
    float y = mix(1., -1., z) * tall() * 1.45 + (.13 * sin(q.x * 1.7 * s + k * .62 + uMove * .16 + uSeed) + .07 * sin(q.x * 3.9 * s - k * .95 - uMove * .22)) + .15 * (v - .35) * sin(q.x * 6. * s + k * 1.3 + uMove * .3); float dy = (.22 * cos(q.x * 1.7 * s + k * .62 + uMove * .16 + uSeed) * s + .27 * cos(q.x * 3.9 * s - k * .95 - uMove * .22) * s); float d = (q.y - y) / sqrt(1. + dy * dy);
    c *= 1. - .62 * exp(-max(d, 0.) * 11.) * (1. - edge(d)); // stín na vrstvě za ní
    float in1 = -d; vec3 m = mix(body, mix(body, lamp(.1 + z * .8 + .15 * dy), .75), .25 + .5 * v); float light = .62 + .38 * smoothstep(-.5, .7, dy * .8 + .3) - .5 * smoothstep(.0, .42, in1); m = m * light + mix(uC, uD, .5) * .35 * exp(-in1 * 38.) * (.3 + 1.2 * v * v); m += .75 * hi() * exp(-pow((in1 - .012) * 190., 2.)) * (.35 + v);
    c = mix(c, m, edge(d));
  }
  c += lamp(p.x * .2 + .3) * .5 * beatAt(p, .28); return pow(clamp(c, 0., 1.), vec3(.92));
}
