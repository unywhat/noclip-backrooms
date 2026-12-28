#version 330 core
layout(location=0) in vec3 aP; layout(location=1) in vec3 aN; layout(location=2) in vec2 aT; layout(location=3) in uvec4 aB; layout(location=4) in vec4 aW;
layout(location=5) in vec4 iA; layout(location=6) in vec4 iB; layout(location=7) in vec4 iC; layout(location=8) in vec4 iTint; // rows of the instance matrix, colour + glow
uniform mat4 uVP; uniform mat4 uBones[40]; uniform bool uSkin; uniform float uTime2, uSway; uniform vec3 uCam2; uniform float uZ;
out vec3 P,N; out vec2 T; flat out vec4 C;
void main(){
  vec4 p=vec4(aP,1); vec3 n=aN; if(uSkin){ mat4 m=uBones[aB.x]*aW.x+uBones[aB.y]*aW.y+uBones[aB.z]*aW.z+uBones[aB.w]*aW.w; p=m*p; n=mat3(m)*n; }
  vec3 w=vec3(dot(iA,p),dot(iB,p),dot(iC,p)); if(uSway>0.) w.xz+=vec2(sin(uTime2*1.3+w.x*.7+w.z*.4),cos(uTime2*1.1+w.z*.6))*uSway*aP.y*aP.y*.06;
  P=w; N=normalize(vec3(dot(iA.xyz,n),dot(iB.xyz,n),dot(iC.xyz,n))); T=aT; C=iTint; gl_Position=uVP*vec4(w-uCam2,1); gl_Position.z=mix(gl_Position.z,(gl_Position.z+gl_Position.w)*.02-gl_Position.w,uZ);
}
