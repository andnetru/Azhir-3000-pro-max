#version 150
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
in vec2 uv;
out vec4 fragColor;
void main(){
    // Apply a colour filter only to the skin of the active game's apple.
    vec4 c=texture(Sampler0,uv);
    if(c.a<0.1)discard;
    if(c.r>c.g && (uv.y>0.24 || c.g-c.b<0.09)){
        float red=c.r-c.g;
        c.rgb=vec3(c.g+red*0.34,c.g+red*0.91,c.b*0.81);
    }
    vec4 mark=texture(Sampler1,uv);
    fragColor=vec4(mix(c.rgb,mark.rgb,mark.a),c.a);
}
