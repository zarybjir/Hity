
// Částice: scéna funkcí spot(i) určí místo, poloměr a světlo každé z uCount teček.
uniform float uCount;
out vec4 vLight; out float vSoft;
vec2 at; float size; vec3 light; float soft_; // soft_: 1 obláček, 0 ostrý kotouček, -1 kapka inkoustu
void spot(float i);
// Objektiv: tečka v hloubce z je ostrá jen v rovině focus, jinak se rozostří, světla zůstává stejně.
void lens(float z, float focus, float open, float grain, vec3 c, float power) { size = grain / z + open * abs(1. / z - 1. / focus); light = c * power * grain * grain / (z * z * size * size); soft_ = size > grain / z * 2.5 ? .25 : 1.; }
vec3 look3(vec3 w, float yaw, float pitch, float far) { w.xz *= rot(yaw); w.yz *= rot(pitch); return vec3(w.xy / (w.z + far), w.z + far); } // pohled na prostor, z je vzdálenost
void main() {
  at = vec2(9); size = 0.; light = vec3(0); soft_ = 1.; spot(float(gl_VertexID));
  for (int i = 0; i < 6; i++) { vec4 t = uTouch[i]; if (t.z < .01) continue; vec2 d = at - t.xy; float r = length(d) + 1e-4, e = t.z * exp(-r * r * 26.); at += (d / r * .13 + uSlide[i].xy * .05) * e; if (soft_ >= 0.) light *= 1. + 2.5 * e; } // částice před prstem uhnou a rozzáří se
  float unit = min(uRes.x, uRes.y), d = size * 2. * unit, real = max(d, 2.3); // menší než bod se jen ztlumí
  gl_Position = vec4((at * unit + uCenter) / uRes * 2. - 1., 0, 1); gl_PointSize = min(real, 220.); vLight = vec4(light * min(1., d * d / (real * real)), 1.); vSoft = soft_ < 0. ? -1. : real < 3.5 ? 1. : soft_; if (soft_ < 0.) vLight.rgb = mix(vec3(1), light, min(1., d / real));
}
