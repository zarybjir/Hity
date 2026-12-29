// SVETLO
// Kouř: dva proudy barevného dýmu se srazí za kartičkou a prosvítí je hudba.
vec3 scene(vec2 p, vec2 uv) {
  vec2 e = 3. / uRes; vec4 d = texture(uDye, uv); float a = dot(d.rgb, vec3(.33)), gx = dot(texture(uDye, uv + vec2(e.x, 0)).rgb, vec3(.33)) - a, gy = dot(texture(uDye, uv + vec2(0, e.y)).rgb, vec3(.33)) - a; vec3 n = normalize(vec3(-gx, -gy, .16)); vec3 l = normalize(vec3(-p, .28)); float lit = .30 + .9 * max(dot(n, l), 0.), rim = pow(1. - n.z, 1.6);
  vec3 c = uBase * uBase * .5; vec3 s = d.rgb / (.35 + a); c += s * (1. - exp(-a * a * 2.2)) * lit * (.55 + .5 * uPart.x) + s * rim * .7 + d.rgb * d.rgb * .06; c += glow(.4) * .004 * exp(-dot(p, p) * 3.) * (1. + 4. * uPart.x); return c;
}
// TELO 9000
void spot(float i) { vec3 h = rnd(i); float w = wide(); at = vec2((h.x * 2. - 1.) * w, (h.y - .5) * 2. * tall()); vec2 v = textureLod(uFlow, uv0(at), 0.).xy; vec3 d = textureLod(uDye, uv0(at), 2.).rgb; at += v * .12 * (h.z - .5) + .015 * vec2(sin(uMove + h.z * 60.), cos(uMove * .8 + h.y * 60.)); float z = h.z * h.z * h.z; size = .0010 + .010 * z * z; light = (d * .8 + glow(h.x) * .025) * (.3 + 2.2 * uPart.z + .8 * uBlow.x) * .000018 / (size * size); soft_ = .2; }
// TOK .5 26.
#define PAINT(t) (glow((t) * .25) * .7)
vec2 blot(vec4 h) { return vec2((hash(h.z) * 2. - 1.) * span().x * .3, (hash(h.z + 3.) - .5) * .4); }
vec4 jet(float k) { float s = mod(k, 2.) < .5 ? -1. : 1., t = uMove * .19 + k * 1.9 + uSeed; return vec4(s * span().x * .47, (k < 2. ? .14 : -.14) + .12 * sin(t), -s, .5 * sin(t * 1.6)); }
vec2 push(vec2 p) { vec2 f = vec2(0); for (int i = 0; i < 4; i++) { float k = float(i); vec4 j = jet(k); vec2 q = p - j.xy; float v = band(.07 + .19 * k); f += j.zw * (7. + 34. * v * v) * exp(-dot(q, q) * 160.); } for (int i = 0; i < 8; i++) { vec4 h = uHits[i]; if (h.x > .12) continue; vec2 q = p - blot(h); f += q * 480. * h.y * exp(-dot(q, q) * 70.); } return f; }
vec4 pour(vec2 p) { vec3 c = vec3(0); for (int i = 0; i < 4; i++) { float k = float(i); vec4 j = jet(k); vec2 q = p - j.xy; float v = band(.07 + .19 * k); c += glow(.25 * k + .1 + uMove * .01) * exp(-dot(q, q) * 170.) * (1.5 + 13. * v * v); } for (int i = 0; i < 8; i++) { vec4 h = uHits[i]; if (h.x > .1) continue; vec2 q = p - blot(h); c += glow(h.w * .25) * exp(-dot(q, q) * 300.) * 15. * h.y; } return vec4(c, 1.); }
