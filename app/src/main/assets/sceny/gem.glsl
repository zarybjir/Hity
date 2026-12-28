// Broušený kámen: pohled dovnitř briliantu. Světlo se odráží od faset a rozkládá se do barev.
vec3 sky(vec3 d) { float a = atan(d.y, d.x), b = d.z; float k = fract(a / (2. * PI) * 3. + b * .6 + uMove * .03); vec3 c = lamp(k) * (.1 + 1.6 * pow(soft(clamp(abs(k * 2. - 1.) * .85 + .05, 0., 1.)), 2.)); c += (uD * uD + .35) * 2.6 * smoothstep(.86, .97, sin(a * 4. + b * 7. + uMove * .25)) * (.35 + uPart.y); c += vec3(1.6) * smoothstep(.93, 1., sin(a * 3. - b * 11. - uMove * .17)) * (.3 + uBlow.y + uBlow.x); return c * (.35 + .65 * smoothstep(-1., .6, b)); }
float one(vec2 p, float ior, int ch) {
  vec3 q = vec3(p * .95, 0.), d = normalize(vec3(p * .32, 1.)); q.xy *= rot(uMove * .035 + uSeed); d.xy *= rot(uMove * .035 + uSeed); float am = 1.; 
  for (int i = 0; i < 7; i++) { float k = float(i), an = PI / 4.; float a = atan(q.y, q.x), s = floor(a / an + .5) * an; vec3 n = normalize(vec3(cos(s) , sin(s), .62 + .22 * sin(k * 2. + uMove * .06) + .1 * uPart.x)); float h = .34 + .13 * mod(k, 3.); float t = (dot(q, n) - h); if (t > 0.) { q -= 2. * t * n * vec3(1, 1, .5); d = reflect(d, n); am *= .9; } d = normalize(d + ior * n * .5); q.xy = q.xy * rot(.39 + .1 * k) + d.xy * .35; q.xy = abs(q.xy) - .16 * mod(k, 2.); }
  vec3 s = sky(d); return (ch == 0 ? s.r : ch == 1 ? s.g : s.b) * am;
}
vec3 scene(vec2 p, vec2 uv) { vec3 c = vec3(one(p, .1, 0), one(p, .125, 1), one(p, .155, 2)); c *= 1. + 1.5 * beatAt(p, .3); return film(mix(vec3(dot(c, vec3(.33))), c, .8) * .22 + c * c * .3); }
