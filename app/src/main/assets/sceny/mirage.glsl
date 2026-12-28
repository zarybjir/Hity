// SVETLO
// Fata morgána: dvě zrcadlené krajiny ze světelných nití a hvězdného prachu, mezi nimi tma a žhavý bod.
vec2 core() { return vec2(.1 * sin(uMove * .17), .075); }
vec3 scene(vec2 p, vec2 uv) {
  float y = abs(p.y), s = p.y < 0. ? 1. : 0.; vec2 q = p - core(); float r = length(q), a = atan(q.x, abs(q.y)); vec3 c = uBase * uBase * .3;
  float n = fbm(vec2(p.x * 1.4 + uMove * .04, y * 2.6 + s * 7.) + uSeed), fine = fbm(vec2(p.x * 5. - uMove * .05, y * 8. + s * 3.) + n * 3.); c += mix(glow(.3), glow(.72), smoothstep(-.8, .8, p.x + .5 * sin(uMove * .1))) * .06 * n * n * (.35 + fine) * smoothstep(.02, .3, y);
  float ray = noise(vec2(a * 13., uMove * .15)) * noise(vec2(a * 37. + 5., -uMove * .1)); c += mix(glow(.3), glow(.55), .4) * ray * ray * .3 * exp(-r * 1.3) * smoothstep(.05, .4, y) * (.4 + 1.6 * uPart.y);
  float hz = exp(-pow((y - .055) * 38., 2.)); float mist = fbm(vec2(p.x * 2.2 + s * 5. + uMove * .1, y * 26.)); c += mix(glow(.35), glow(.6), .5 + .5 * sin(p.x * 2. + s)) * hz * (.25 + .9 * uPart.x) * mist * mist * 1.8 * exp(-abs(p.x) * .5); c += glow(.72) * .035 * exp(-y * 9.) * smoothstep(.03, .09, y);
  c *= mix(.12, 1., smoothstep(.028, .06, y)); vec3 hot = mix(glow(.3), vec3(1), .6); c += hot * (.0035 + .006 * uBlow.x + .003 * uPart.x) / (r * r + .0006) * .16; c += hot * .0011 / (abs(q.y) + .0035) * exp(-abs(q.x) * 1.7) * (.35 + uBlow.x + .5 * uPart.x); return c;
}
// TELO 100000
float hill(float x, float age, float k) { float u = abs(x); float v = hist(clamp(.03 + u * .42, 0., 1.), age), e = exp(-u * u * .35); return (v * v * 1.05 * e + .10 * sin(x * 1.9 + k * 1.3 + uMove * .3) + .07 * sin(x * 4.3 - k * 2.1 - uMove * .42) + .10) * (1. - .35 * exp(-x * x * 9.)); }
void spot(float i) {
  float up = mod(i, 2.) < .5 ? 1. : -1., j = floor(i / 2.); bool dust = i > 78000.;
  vec3 h = rnd(i); float R = 26., row = mod(j, R), u = (floor(j / R) + h.x) / 1500.; if (dust) { row = h.x * 30. - 2.; u = h.y; }
  float k = row / R, z = .95 + 2.6 * k, x = (u * 2. - 1.) * (2.3 + 2.2 * z) * .72 + .2 * up; float H = hill(x, k * .55, k * 6. + up); float Y = .30 + H * .72; if (dust) Y += (h.z * h.z - .15) * .7;
  at = vec2(x, up * (.035 + Y * .9)) / z; at.y = up * max(.05, abs(at.y) + .02); at.x += .03 * up; float foc = abs(z - (1.55 + .25 * sin(uMove * .13))), blur = .0009 + .010 * foc * foc * (dust ? 1. : .16); 
  float hot = smoothstep(.25, .8, H); vec3 m = mix(glow(.72 + .1 * sin(x * 1.3 + up)), glow(.32 + .1 * sin(x + k * 3.)), smoothstep(-.5, .6, sin(x * .9 + up * 1.2 + k * 2. + uMove * .07))); m = mix(m, vec3(1), .55 * hot);
  float fog = exp(-k * .9); if (dust) { float tw = .5 + .5 * sin(uMove * 2. + h.x * 60.); size = blur * (.6 + 1.3 * h.z) + .0008; light = m * (.10 + .5 * tw * uPart.z + .25 * hot) * fog * .000016 / (size * size) ; soft_ = .35; }
  else { size = blur + .0009; light = m * (.35 + 3.4 * hot) * fog * .0000115 / (size * size + 1e-6); soft_ = 1.; }
}
