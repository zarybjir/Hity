// Hladina: údery do ní házejí kameny, výšky ji čeří.
float level(vec2 p) {
  float h = .02 * uPart.y * sin(p.x * 9. + uMove * 2.) * cos(p.y * 8. - uMove * 1.6) + .012 * uPart.z * (noise(p * 24. + uTime * 3.) - .5);
  for (int i = 0; i < 8; i++) {
    vec4 q = uHits[i]; vec2 at = vec2((hash(q.z) * 2. - 1.) * wide() * .85, (hash(q.z + 3.) - .5) * .8);
    float d = length(p - at), w = d - q.x * .75;
    h += .075 * q.y * sin(w * 38.) * exp(-w * w * 45.) * exp(-q.x * 1.1) * smoothstep(0., .22, q.x);
  }
  return h;
}
vec3 scene(vec2 p, vec2 uv) {
  float e = .006, h = level(p); vec2 g = vec2(level(p + vec2(e, 0)) - h, level(p + vec2(0, e)) - h) / e;
  vec2 q = p + g * .1; float ca = 0.;
  for (int i = 0; i < 2; i++) { float k = float(i); vec2 v = q * (5. + k * 3.) + vec2(uMove * .3, -uMove * .23) * (1. - 2. * k); v += .7 * vec2(sin(v.y * 1.3 + uMove * .4), cos(v.x * 1.1 - uMove * .3)); ca += pow(1. - abs(sin(v.x) * cos(v.y)), 5.); }
  vec3 c = mix(uBase, mix(uB, uA, .5 + .5 * sin(q.x * 1.7 + uMove * .3)), .38 + .3 * smoothstep(-.5, .5, q.y) + .25 * uPart.x);
  c = mix(c, uC, .45 * ca * (.45 + uPart.y));
  float l = dot(g, normalize(vec2(-.6, .8)));
  c = mix(c, uDark > .5 ? uD : vec3(1), smoothstep(.12, 1.1, l) * .9);
  return mix(c, uDark > .5 ? shade(.5) : uD, smoothstep(.15, 1.3, -l) * .65);
}
