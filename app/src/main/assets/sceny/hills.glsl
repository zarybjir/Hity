// Krajina z papíru: po kopcích putuje to, co právě zaznělo.
vec3 scene(vec2 p, vec2 uv) {
  float x = p.x, H = uRes.y / min(uRes.x, uRes.y);
  vec3 c = mix(mix(uBase, uB, .2), uBase, uv.y);
  float sun = length(p - vec2(0, .04)) - uCard * 1.3 - .12 * uBlow.x; c = mix(c, mix(uC, uBase, .55), edge(sun - .09 - .07 * uPart.x)); c = mix(c, uC, edge(sun));
  for (int i = 0; i < 6; i++) {
    float k = float(i), dir = mod(k, 2.) * 2. - 1., a = clamp((x * dir / wide() * .5 + .5) * .55, 0., 1.);
    float v = hist(.75 - k * .13, a), y = mix(.66, .1, k / 5.) - .1 + .44 * v * v * mix(.75, 1.15, k / 5.) + .05 * uBlow.x * (.4 + k * .12) + .05 * sin(x * (2.2 + .5 * k) + k * 2. + uMove * .12 * dir);
    float d = (uv.y - y) * H; vec3 col = mix(pick(k * 1. + 1.), uBase, .55 - .1 * k); if (i == 5) col = mix(uD, uBase, .15); if (i == 3) col = uA;
    c = mix(c, c * .62, smoothstep(.05, -.01, d) * (1. - edge(d))); c = mix(c, col * (1. + .12 * smoothstep(-.03, 0., d)), edge(d));
  }
  return c;
}
