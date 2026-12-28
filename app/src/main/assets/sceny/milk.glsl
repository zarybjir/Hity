// Zpětná vazba jako v MilkDropu: obraz letí ven od středu, do něj kreslí kruhová vlna.
vec3 scene(vec2 p, vec2 uv) {
  float f = uDt * 60., r = length(p), a = atan(p.y, p.x);
  vec2 q = p * (1. - (.008 + .03 * uPart.x + .05 * uBlow.x) * f * (.5 + .5 * smoothstep(0., 1.6, r)));
  q *= rot((.004 + .012 * sin(uMove * .31)) * f * (1. + uPart.y));
  q += .0035 * f * vec2(sin(p.y * 7. + uMove), cos(p.x * 6. - uMove * .8)) * (1. + uPart.y);
  vec3 c = mix(prev(q), uBase, .045 * f);
  float w = wave(abs(a) / PI), base = uCard * 1.12 + .07 * uBlow.x;
  float d = abs(r - base - w * (.2 + .3 * uPart.x));
  vec3 ink = mix(pick(floor(uMove * .8)), pick(floor(uMove * .8) + 1.), smoothstep(.7, 1., fract(uMove * .8)));
  c = mix(c, ink, smoothstep(.012 + .035 * uBlow.x, .0, d));
  c = mix(c, uD, smoothstep(.007, .0, d));
  float s = band(.75 + .2 * sin(a * 3.)); vec2 g = p * 9.; float star = step(.985, hash(floor(g) + floor(uMove * 6.)));
  return mix(c, uD, star * s * smoothstep(.4, .0, length(fract(g) - .5)) * uBlow.z);
}
