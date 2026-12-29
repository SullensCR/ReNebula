#version 330

#moj_import <renebula:custom_sky_params.glsl>
#moj_import <renebula:noise.glsl>
#moj_import <renebula:custom_sky.glsl>
#moj_import <renebula:custom_sky_cache.glsl>

out vec4 fragColor;

void main() {
    vec3 dir = octDecode(gl_FragCoord.xy / CACHE_SIZE);
#ifdef CLOUD_LAYER
    fragColor = skyClouds(dir, hash12(gl_FragCoord.xy));
#else
    fragColor = skyBackground(dir);
#endif
}
