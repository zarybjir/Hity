// Mlhovina: let svítícím plynem. Každá hloubka patří jednomu pásmu, údery v ní zažehnou světlo.
vec3 scene(vec2 p, vec2 uv) {
  vec3 rd = normalize(vec3(p, .9)), c = vec3(0); float z = .4 + .06 * hash(gl_FragCoord.xy), fl = beatAt(p, .45);
  for (int i = 0; i < 18; i++) {
    vec3 q = rd * z; q.z += uMove * .3 + uSeed; q.xy *= rot(q.z * .12); vec3 o = q; float a = 1.1;
    for (int j = 0; j < 4; j++) { q += sin(q.yzx * a + vec3(0, uMove * .22, uTime * .1)) / a; a *= 1.9; }
    float d = .045 + .28 * abs(sin(q.x * .7) + cos(q.y * .9) * .8 + .35 * sin(q.z)), k = float(i) / 18.;
    c += lamp(o.z * .07 + q.y * .05 + k * .3) * (.12 + 1.1 * soft(.05 + .85 * k) + 1.6 * fl) * exp(-z * .16) * .0056 / d; z += d + .02;
  }
  return film(c * c * 2.2 + c * .12);
}
