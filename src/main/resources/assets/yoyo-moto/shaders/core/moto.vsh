#version 150

#moj_import <light.glsl>

in vec3 Position;
in vec4 Color; // r：0 原色、1 主漆、2 深漆、3 輪圈線；g：1 會發亮
in vec2 UV0;
in vec3 Normal;

uniform sampler2D Sampler2;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform mat3 IViewRotMat;
uniform int FogShape;
uniform vec3 MotoLight0;
uniform vec3 MotoLight1;
uniform vec3 MotoPaint;
uniform vec3 MotoPaint2;
uniform vec3 MotoPin; // 貼圖位移，z 是要不要發亮
uniform vec2 MotoLightmap;

out float vertexDistance;
out vec4 vertexColor;
out vec4 lightMapColor;
out vec2 texCoord0;

void main() {
    vec4 view = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * view;
    vec3 world = IViewRotMat * view.xyz;
    vertexDistance = FogShape == 0 ? length(world) : max(length(world.xz), abs(world.y));
    int tag = int(Color.r * 255.0 + 0.5);
    bool glow = Color.g > 0.0 || tag == 3 && MotoPin.z > 0.0;
    vec3 tint = tag == 1 ? MotoPaint : tag == 2 ? MotoPaint2 : vec3(1.0);
    vertexColor = minecraft_mix_light(MotoLight0, MotoLight1, Normal, vec4(tint, 1.0));
    lightMapColor = texelFetch(Sampler2, glow ? ivec2(15) : ivec2(MotoLightmap + 0.5), 0);
    texCoord0 = UV0 + (tag == 3 ? MotoPin.xy : vec2(0.0));
}
