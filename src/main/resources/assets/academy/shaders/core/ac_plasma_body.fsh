#version 150

uniform int ballCount;
uniform vec4 balls[16]; // xyz: camera-space position, w: size
uniform float alpha;

in vec3 camspace;

out vec4 fragColor;

float f(vec3 position) {
    float ret = 0.0;
    for (int i = 0; i < ballCount; ++i) {
        float distance = max(0.1, length(position - balls[i].xyz));
        ret += alpha * balls[i].w / (distance * distance);
    }
    return clamp(ret, 0, 2);
}

vec4 rayMarch(vec3 begin, vec3 dir) {
    dir *= 0.15;

    vec3 pos = begin;
    vec4 accum = vec4(0, 0, 0, 0);
    for (int i = 0; i < 20 && accum.a < 1; ++i) {
        float density = f(pos);
        float a = 0.075 * density;
        vec3 crl = mix(vec3(0.43, 0.74, 1), vec3(0.98, 0.51, 0.92), 1 - density / 2);

        accum.rgb = mix(accum.rgb, crl, a / (accum.a + a));
        accum.a += a;
        pos += dir;
    }

    if (accum.a < 0.2) {
        accum.a = 2 * accum.a - 0.2;
    }
    return accum;
}

void main() {
    vec3 cam = camspace;
    cam.z = -cam.z;
    vec3 dir = normalize(cam);
    vec4 rc = rayMarch(cam - dir * 3, dir);
    rc.a = clamp(rc.a, 0, 1) * (0.5 + alpha * 0.5);
    fragColor = rc;
}
