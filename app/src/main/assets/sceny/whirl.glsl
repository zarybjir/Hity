// SVETLO
// Vír: hladina z bodů se stáčí do spirály, tóny po ní běží od středu jako hřebeny vln.
vec3 scene(vec2 p, vec2 uv) { vec3 c = uBase * uBase * .4; float r = length(p * vec2(.6, 1.1)); c += glow(.45) * .022 * exp(-r * 2.6) * (.5 + 1.8 * uPart.x); c += glow(.7) * .015 * pow(fbm(p * 1.7 + uSeed), 2.); return c; }
// TELO 110000
void spot(float i) {
  vec3 h = rnd(i); float N = 520., k = mod(i, N), ring = floor(i / N), R = 211., u = (ring + .5) / R, a = (k + .5 * mod(ring, 2.)) / N * 2. * PI, r = .22 + 3.3 * pow(u, 1.15); float sw = a + 2.6 * log(r + .25) - uMove * .22; float arm = .5 + .5 * sin(sw * 3. + .7 * sin(r * 2.)), b = abs(fract(sw / (2. * PI)) * 2. - 1.), v = hist(.04 + .8 * b, clamp(r * .26, 0., 1.)); float H = v * v * 1.05 * (.4 + .6 * arm) + .32 * arm * smoothstep(.1, 1.2, r) - .75 * exp(-r * r * 2.2) + .03 * sin(r * 30. - uMove * 3.) * v; H += .5 * shock(r * .5, .8);
  vec3 q = look3(vec3(r * cos(a + .05 * uMove), H * .62, r * sin(a + .05 * uMove)), .0, -.92, 3.3); at = q.xy * 1.35 + vec2(0, .06); float hot = smoothstep(.35, 1.15, H); vec3 m = mix(glow(.58 + .12 * arm), glow(.18 + .1 * r), smoothstep(.05, .7, H)); m = mix(m, vec3(1), .5 * hot); lens(q.z, 3.0, .075, .0058, m, .34 * (.42 + 7. * hot + 1.6 * v * v)); }
