// Světelná blána: desítky tenkých paprsků tkají prostorovou plochu, která se kroutí podle melodie.
vec3 scene(vec2 p, vec2 uv) {
  vec3 c = vec3(0); float W = wide(), x = p.x / W, a = abs(x), t = uMove * .16; float v = trail(.12, a * .5), m = trail(.45, a * .6), hi1 = trail(.75, a * .4);
  for (int l = 0; l < 2; l++) { float L = float(l), ph = L * 2.4 + uSeed, tw = p.x * (1.5 - .4 * L) + t * (1. - 1.6 * L) + ph, mid = tall() * (.42 * sin(p.x * 1.1 - t * .8 + ph) * (1. - .3 * L)), am = tall() * (.28 + .75 * v) * (.8 + .3 * sin(p.x * .7 + ph));
    for (int i = 0; i < 26; i++) { float k = float(i) / 25., u = k * 2. - 1., an = tw + u * (1.1 + .5 * sin(p.x * .8 + ph)), y = mid + am * sin(an) * (.55 + .45 * k) + .1 * m * sin(p.x * 7. + k * 5. - t * 5.) * k, dep = .5 + .5 * cos(an); float w = .0011 + .0035 * (1. - dep), d = abs(p.y - y); if (d > .22) continue; vec3 col = lamp(.05 + .45 * k + .25 * L + .12 * x); c += col * w / (d * d * 60. + d * .35 + w * 1.4) * (.02 + .16 * dep * dep) * (.35 + 1.5 * soft(.05 + .85 * k) + hi1 * .5); } }
  c += lamp(.3 + x * .3) * .5 * beatAt(p, .22); return film(c * 1.15);
}
