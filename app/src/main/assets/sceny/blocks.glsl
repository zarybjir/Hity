// Prostorový analyzátor: sloupce rostou z města pásem a času.
vec3 scene(vec2 p, vec2 uv) {
  p *= 1. - .07 * uBlow.x;
  vec3 dir = normalize(vec3(-.75, -1., .75)), ro = vec3(0), right = normalize(vec3(1, 0, 1)), up = normalize(cross(right, dir)); up *= sign(up.y);
  float zoom = 5.; ro = right * p.x * zoom + up * (p.y - .05) * zoom - dir * 9.; ro.xz += vec2(100.);
  vec2 cell = floor(ro.xz), st = sign(dir.xz), inv = 1. / abs(dir.xz), side = (st * (cell - ro.xz) + (st * .5 + .5) * 1. + (1. - (st * .5 + .5)) * 0.) * inv;
  side = vec2(dir.x > 0. ? (cell.x + 1. - ro.x) : (ro.x - cell.x), dir.z > 0. ? (cell.y + 1. - ro.z) : (ro.z - cell.y)) * inv;
  float t = 0.; vec3 c = uBase; int face = 0;
  for (int i = 0; i < 44; i++) {
    vec2 g = cell - 100.; float far = length(g + .5), n = hash(cell);
    float v = hist(clamp(abs(g.x - g.y) * .045 + n * .06, .02, .95), clamp(abs(g.x + g.y) * .05, 0., 1.)), h = .2 + 3.4 * v * v;
    float tn = min(side.x, side.y), y0 = ro.y + dir.y * t, y1 = ro.y + dir.y * tn;
    if (y0 < h && i > 0) { vec3 k = pick(n * 9.); c = face == 0 ? mix(k, vec3(0), .28) : mix(k, vec3(0), .52); float e = h - y0; c = mix(c, uD, smoothstep(.12, .0, e) * v); break; }
    if (y1 < h) { vec3 k = pick(n * 9.); c = mix(mix(k, uBase, .55), mix(k, uD, .3), smoothstep(.2, .85, v)); break; }
    t = tn; if (side.x < side.y) { side.x += inv.x; cell.x += st.x; face = 0; } else { side.y += inv.y; cell.y += st.y; face = 1; }
  }
  return c;
}
