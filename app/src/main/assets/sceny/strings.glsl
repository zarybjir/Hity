// Struny: každé pásmo rozkmitá jednu strunu.
vec3 scene(vec2 p, vec2 uv) {
  float grain = fbm(vec2(p.x * 1.6 + 3., p.y * 22.)) * .5 + .5 * fbm(vec2(p.x * 5., p.y * 60.));
  vec3 c = mix(uBase, uA, .1 + .22 * grain * (1. - .4 * uDark));
  float hole = length(p) - uCard * 1.35 - .03 * uBlow.x; c = mix(c, mix(uBase, vec3(0), .45), edge(hole) * .8); c = mix(c, uC, edge(abs(hole) - .012)); c = mix(c, uB, edge(abs(hole - .04) - .005));
  float H = uRes.y / min(uRes.x, uRes.y);
  for (int i = 0; i < 9; i++) {
    float k = float(i), b = (k + .4) / 9., v = band(b * .82), y0 = (uv.y - (k + .5) / 9.) * H, x = uv.x;
    float m = 1. + floor(k * .5), y = v * v * .16 * sin(PI * x) * sin(PI * x * m + k) * cos(uTime * (34. + 7. * k)) + 0.08 * v * wave(fract(x * .7 + b)) * sin(PI * x);
    float t = mix(.008, .0035, b) , spread = v * v * .15 * abs(sin(PI * x) * sin(PI * x * m + k));
    c = mix(c, mix(uD, uA, .3), .34 * smoothstep(spread + .003, spread * .5, abs(y0)) * step(.03, v));
    c = mix(c, vec3(0), .35 * edge(abs(y0 - y + .014) - t)); c = mix(c, mix(uB, uD, .35 + .65 * v), edge(abs(y0 - y) - t * (1. + .8 * v)));
  }
  return c;
}
