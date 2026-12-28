// Nit melodie: každé vlákno zapisuje výšku a sílu zpěvu, jak plyne čas. Na konci letí papírový drak.
vec3 scene(vec2 p, vec2 uv) {
  float T = tall(), W = wide(); vec3 c = mix(mix(uBase, uB, .22), uBase, uv.y); c = mix(c, mix(uBase, uD, .35), .55 * smoothstep(.35, .75, fbm(p * vec2(1.1, 2.6) + vec2(uTime * .035, 0))));
  c = mix(c, uC, .18 * smoothstep(.5, .8, fbm(p * vec2(.8, 2.) + vec2(uTime * .02 + 9., 4.))));
  float side = p.x < 0. ? -1. : 1., x = abs(p.x), a = clamp((W - x) / W, 0., 1.) * .72; // novější zvuk je u okrajů, starší doplouvá ke kartičce
  float pt = (pitch(a) + pitch(a + .035) + pitch(a + .07)) / 3., v = (voice(a) + voice(a + .02) + voice(a + .04)) / 3.;
  if (abs(p.y - T * (-.62 + 1.2 * pt)) < .3) for (int i = 0; i < 11; i++) {
    float k = float(i), o = (k - 5.) / 5., tw = sin(x * 5. + uMove * .35 + side + k * .55), y = T * (-.62 + 1.2 * pt) + o * (.03 + .17 * v) * tw + .03 * sin(x * 2.4 - uTime * .4 + k * .2);
    float w = .0022 + .0065 * v * (1. - abs(o) * .5), d = abs(p.y - y); vec3 col = mix(pick(floor(k / 3.)), uD, .25 + .35 * (.5 + .5 * cos(x * 5. + uMove * .35 + side + k * .55)));
    c = mix(c, c * .8, .35 * smoothstep(.022, 0., abs(p.y - y + .016))); c = mix(c, col, smoothstep(w + px(), w - px() * .3, d) * smoothstep(0., .12, a + .06));
  }
  float pn = (pitch(.01) + pitch(.045) + pitch(.08)) / 3., vn = soft(.55); vec2 at = vec2(side * (W - .17), T * (-.62 + 1.2 * pn)); vec2 q = (p - at); q.x *= side; q *= rot(-.5 - .4 * vn + .1 * sin(uTime * 1.3)); float s = .1 + .03 * vn;
  float d = (abs(q.x) * .75 + abs(q.y) * (q.y < 0. ? .62 : 1.)) - s * .8; c = mix(c, c * .75, .5 * smoothstep(.03, 0., d - .008) * (1. - edge(d)));
  c = mix(c, q.x * q.y > 0. ? uA : mix(uA, uD, .55), edge(d)); c = mix(c, uD, edge(min(abs(q.x), abs(q.y)) - .0025) * edge(d));
  if (length(p - at) < .4) for (int i = 0; i < 4; i++) { float k = float(i) + 1.; vec2 r = p - at - vec2(-side * (.05 + .045 * k), -.09 - .035 * k + .02 * sin(uTime * 2.5 - k)); float b = max(abs(r.y) - abs(r.x) * .7, abs(r.x) - .017); c = mix(c, pick(k), edge(b)); }
  return c;
}
