// Op art: pruhy, které zvuk ohýbá a rozšiřuje.
vec3 scene(vec2 p, vec2 uv) {
  p *= 1. - .07 * uBlow.x;
  float d = abs(p.x) * .36, x = p.x;
  float low = hist(.06, d), mid = hist(.4, d);
  x += .16 * sin(p.y * 5. + uMove * .9 + p.x * 1.3) * (.35 + 1.1 * mid);
  for (int i = 0; i < 8; i++) { vec4 h = uHits[i]; float q = length(p) - h.x * 1.7; x += clamp(p.x * 6., -1., 1.) * .16 * h.y * exp(-q * q * 30.) * smoothstep(1.4, 0., h.x); }
  float s = x * 11. + uMove * .5, w = mix(.12, .44, low), id = floor(s);
  float f = abs(fract(s) - .5), aa = fwidth(s) + .001;
  vec3 ink = mod(id, 7.) == 3. ? uA : uB;
  if (mod(id, 7.) == 3.) w = mix(.2, .47, hist(.7, d));
  return mix(uBase, ink, smoothstep(aa, -aa, f - w));
}
