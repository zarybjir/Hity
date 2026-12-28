// Tiskový rastr: od kartičky se šíří kruhy tak, jak zní hudba.
float grid(vec2 p, float s, float ang, float f, float shift) {
  vec2 q = rot(ang) * p / s, id = floor(q) + .5, c = transpose(rot(ang)) * id * s;
  float v = hist(f + .1 * sin(atan(c.y, c.x) * 2.), length(c) * .4 + shift);
  return edge((length(q - id) - .7 * smoothstep(.12, .95, v)) * s);
}
vec3 scene(vec2 p, vec2 uv) {
  p *= 1. - .1 * uBlow.x;
  vec3 c = uBase;
  vec3 a = uDark > .5 ? uB : mix(vec3(1), uB, .95);
  c = mix(c, a, grid(p, .085, .26, .5, .0) * .95);
  c = mix(c, uDark > .5 ? uA : c * uA + uA * .12, grid(p + .012, .1, .78, .08, .0));
  c = mix(c, uD, grid(p, .06, 1.3, .85, .02) * .85);
  return c;
}
