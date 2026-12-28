// Plameny: výška podle pásem, basy uprostřed.
vec3 scene(vec2 p, vec2 uv) {
  float x = abs(p.x) / wide(), v = soft(x * .8) * .75 + band(x * .8) * .3, up = uTime * .9 + uMove * .55;
  float n = fbm(vec2(p.x * 3.6, uv.y * 2.4 - up)) + .45 * fbm(vec2(p.x * 9. + 3., uv.y * 5. - up * 2.1)) - .7;
  float h = uv.y - (.08 + v * .95) - n * (.35 + .5 * uv.y);
  vec3 c = mix(uBase, uB, .18 * smoothstep(.5, 0., h));
  c = mix(c, uB, smoothstep(.02, -.01, h));
  c = mix(c, uA, smoothstep(-.12, -.15, h));
  c = mix(c, uC, smoothstep(-.3, -.33, h));
  c = mix(c, uD, smoothstep(-.52, -.55, h) * .9);
  vec2 g = vec2(p.x * 7., uv.y * 5. - up * 1.7); vec2 id = floor(g); float sp = step(.9 - .25 * uBlow.x, hash(id));
  return mix(c, uC, sp * smoothstep(.12, .05, length(fract(g) - .5 + .25 * sin(up * 3. + id.y))) * smoothstep(1., .3, uv.y));
}
