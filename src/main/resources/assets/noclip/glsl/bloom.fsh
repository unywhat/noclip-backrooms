in vec2 uv; layout(location=0) out vec4 O; uniform sampler2D uSrc; uniform int uMode; uniform float uMix;
void main(){ vec2 e=1./vec2(textureSize(uSrc,0)); vec3 c=vec3(0);
  if(uMode==0){ for(int x=-1;x<=1;x++) for(int y=-1;y<=1;y++){ vec3 s=min(texture(uSrc,uv+vec2(x,y)*e).rgb,vec3(24)); c+=s/(1.+max(s.r,max(s.g,s.b))*.2); } c/=9.; }
  else { c=texture(uSrc,uv).rgb*4.; c+=2.*(texture(uSrc,uv+vec2(e.x,0)).rgb+texture(uSrc,uv-vec2(e.x,0)).rgb+texture(uSrc,uv+vec2(0,e.y)).rgb+texture(uSrc,uv-vec2(0,e.y)).rgb); c+=texture(uSrc,uv+e).rgb+texture(uSrc,uv-e).rgb+texture(uSrc,uv+vec2(e.x,-e.y)).rgb+texture(uSrc,uv+vec2(-e.x,e.y)).rgb; c/=16.; }
  O=vec4(c,uMix); }
