package ashore.gfx;

/** All shaders. The picture is flat strokes over a flat wash; both ask the same functions for their colour. */
final class Shaders {
    private Shaders() { }

    static final String HEAD = "#version 300 es\nprecision highp float;precision highp int;precision highp sampler2D;\n"
        + "uniform mat4 VP,SM;uniform vec4 Eye,Sun,Air,Sea,Duo,Look,Land;uniform sampler2D Sh,Pal;uniform vec4 Sky[7];uniform vec4 Hole,Low;\n"
        // Eye: place, height of the picture. Sun: towards it, strength. Air: colour, thickness. Sea: level, strength, time, glitch. Duo: kind, turn, brightness, grey. Look: x and y scale of the view, tick, width in pixels. Land: dunes, paleness, patch size, wetness
        + "float h1(float n){return fract(sin(n*12.9898)*43758.5453);}\n"
        + "float h2(vec2 p){vec3 q=fract(vec3(p.xyx)*.1031);q+=dot(q,q.yzx+33.33);return fract((q.x+q.y)*q.z);}\n"
        + "float vn(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(h2(i),h2(i+vec2(1,0)),f.x),mix(h2(i+vec2(0,1)),h2(i+vec2(1,1)),f.x),f.y);}\n"
        + "float dune(vec2 p){float s=smoothstep(13.,42.,abs(p.x));return Land.x*s*(sin(p.x*.11+1.3*sin(p.y*.05))+.7*sin(p.y*.08+p.x*.03)+1.2);}\n"
        + "vec3 duneN(vec2 p){float e=.7;return normalize(vec3(dune(p-vec2(e,0))-dune(p+vec2(e,0)),2.*e,dune(p-vec2(0,e))-dune(p+vec2(0,e))));}\n"
        + "float lit(vec3 p){vec3 q=(SM*vec4(p,1.)).xyz*.5+.5;if(any(greaterThan(abs(q-.5),vec3(.495))))return 1.;float r=0.;ivec2 z=textureSize(Sh,0);ivec2 b=ivec2(q.xy*vec2(z));for(int i=0;i<4;i++)r+=step(q.z-.0016,texelFetch(Sh,b+ivec2(i&1,i>>1),0).r);return r*.25;}\n"
        // Hole: a gap in whatever stands between the eye and her: middle and size in the picture, and how far away she is; Low: what lies under her feet stays
        + "bool gap(vec2 q,float w,float e,float y){if(Hole.z<=0.||w>Hole.w||y<Low.x)return false;vec2 d=(q-Hole.xy)*vec2(Look.w/Eye.w,1.);return length(d*vec2(1.25,1.))<Hole.z*(.9+.2*e);}\n"
        + "vec3 pal(float m,int k){return texelFetch(Pal,ivec2(k,int(m+.5)),0).rgb;}\n"
        + "vec3 flatly(float m,vec3 n,float s,float j){float d=dot(n,Sun.xyz)*s*Sun.w+j,a=n.y*.62+.42+j;vec3 c=mix(pal(m,0),pal(m,1),smoothstep(.12,.30,a));c=mix(c,pal(m,2),smoothstep(.10,.18,d));return mix(c,pal(m,3),smoothstep(.70,.80,d));}\n"
        + "vec3 skyc(vec3 d){float a=Sky[6].x;float t=acos(clamp(dot(d,normalize(vec3(sin(a),Sky[6].y,cos(a)))),-1.,1.));t+=.16*sin(d.x*3.1+d.y*7.+1.)+.10*sin(d.y*13.-d.x*5.)+Sky[6].z*max(d.y,0.);t*=Sky[6].w;vec3 c=mix(Sky[0].rgb,Sky[1].rgb,smoothstep(.10,.26,t));c=mix(c,Sky[2].rgb,smoothstep(.34,.52,t));c=mix(c,Sky[3].rgb,smoothstep(.62,.82,t));c=mix(c,Sky[4].rgb,smoothstep(.95,1.2,t));return mix(c,Sky[5].rgb,smoothstep(1.4,1.8,t));}\n"
        + "float brim(vec3 p){return Sea.x+(.16*sin(p.x*.8+Sea.z*2.1)+.12*sin(p.z*.6-Sea.z*1.7+p.x*.3)+.10*sin(p.x*2.3+p.z*1.1+Sea.z*4.))*min(1.,Sea.y*2.);}\n"
        + "vec3 wet(vec3 c){float l=dot(c,vec3(.36,.42,.22));vec3 q=mix(vec3(.02,.06,.12),vec3(.03,.22,.31),smoothstep(.08,.20,l));q=mix(q,vec3(.09,.62,.65),smoothstep(.34,.44,l));return mix(q,vec3(.62,.96,.87),smoothstep(.66,.76,l));}\n"
        + "vec3 finish(vec3 c,vec3 p,float far){float k=1.-exp(-far*Air.w);c=mix(c,Air.rgb,k);if(p.y<brim(p))c=mix(c,wet(c*1.12),Sea.y);c*=Duo.z;if(Duo.w>0.)c=mix(c,vec3(dot(c,vec3(.33))),Duo.w);if(Duo.x>.5){float l=dot(c,vec3(.33));c=Duo.x<1.5?mix(mix(vec3(.05,.06,.11),vec3(1.,.23,.18),smoothstep(.22,.28,l)),vec3(.95,.91,.82),smoothstep(.52,.6,l)):mix(vec3(.05,.06,.11),vec3(.95,.91,.82),smoothstep(.34,.40,l));}return c;}\n";
    static final String BONES = "uniform vec4 B[126];uniform vec4 Map[4];in float bi;in vec3 bw;\n"
        + "void bone(inout vec3 p,inout vec3 n,inout vec3 t){vec4 r0=vec4(0),r1=vec4(0),r2=vec4(0);float k=bi;float w4=1.-bw.x-bw.y-bw.z;for(int i=0;i<4;i++){float q=floor(k/64.);int b=int(k-q*64.+.5)*3;k=q;float w=i==0?bw.x:i==1?bw.y:i==2?bw.z:w4;if(w>.004){r0+=B[b]*w;r1+=B[b+1]*w;r2+=B[b+2]*w;}}vec4 h=vec4(p,1);p=vec3(dot(r0,h),dot(r1,h),dot(r2,h));n=normalize(vec3(dot(r0.xyz,n),dot(r1.xyz,n),dot(r2.xyz,n)));t=vec3(dot(r0.xyz,t),dot(r1.xyz,t),dot(r2.xyz,t));}\n"
        + "float mat(float m){if(m<15.5){int i=int(m+.5);return Map[i>>2][i&3];}return m;}\n";
    static final String NOBONES = "void bone(inout vec3 p,inout vec3 n,inout vec3 t){}\nfloat mat(float m){return m;}\n";

    static String wash(boolean bones) {
        return HEAD + "in vec3 p,n;in float m;" + (bones ? BONES : NOBONES) + "out vec3 W,N;flat out float M;void main(){vec3 q=p,o=n,t=n;bone(q,o,t);W=q;N=o;M=mat(m);gl_Position=VP*vec4(q,1.);}";
    }
    static final String WASH_F = HEAD + "in vec3 W,N;flat in float M;out vec4 o;void main(){vec3 n=normalize(N);if(dot(n,Eye.xyz-W)<0.)n=-n;vec3 c=flatly(M,n,lit(W+n*.05),0.)*.93;o=vec4(finish(c,W,distance(W,Eye.xyz)),1.);}";
    /** The same with the gap, for the few moments it is needed: throwing points away costs speed. */
    static final String WASH_GAP_F = WASH_F.replace("vec3 n=normalize(N);", "vec2 sq=gl_FragCoord.xy*2./vec2(Look.w,Eye.w)-1.;if(gap(sq,1./gl_FragCoord.w,vn(gl_FragCoord.xy*18./Eye.w),W.y))discard;vec3 n=normalize(N);");
    static final String NOTHING_F = "#version 300 es\nprecision mediump float;out vec4 o;void main(){o=vec4(1.);}";

    static String shade(boolean bones) {
        return HEAD + "in vec3 p,n;in float m;" + (bones ? BONES : NOBONES) + "void main(){vec3 q=p,o=n,t=n;bone(q,o,t);gl_Position=SM*vec4(q,1.);}";
    }

    static final String STROKE_F = "#version 300 es\nprecision mediump float;in vec2 U;flat in vec4 C;uniform sampler2D Spr;out vec4 o;void main(){vec2 s=texture(Spr,U).rg;float a=min(1.,s.r*C.a);if(a<.02)discard;o=vec4(C.rgb*(s.g*1.18)*a,a);}";
    /** Lays a bent strip of 8 corners along the direction d (in pixels) round a centre in clip space. */
    static final String LAY = "out vec2 U;flat out vec4 C;\nvoid lay(vec4 c,vec2 d,float L,float w,float sd){int i=gl_VertexID>>1;float q=float(i)/3.-.5,e=float(gl_VertexID&1)-.5,b=(h1(sd*7.7)-.5)*.5;vec2 g=vec2(-d.y,d.x);vec2 o=d*(L*q)+g*(b*L*(q*q-.08)*2.);vec2 t=normalize(d+g*(b*q*4.));o+=vec2(-t.y,t.x)*(w*e);float k=floor(h1(sd*3.1)*11.99);U=vec2(h1(sd*5.3)<.5?.5+q:.5-q,(k+.04+.92*(e+.5))/12.);gl_Position=vec4(c.xy+o*2./vec2(Look.w,Eye.w)*c.w,c.zw);}\n"
        + "void gone(){gl_Position=vec4(2.,2.,2.,1.);U=vec2(0);C=vec4(0);}\n";

    static String strokes(boolean bones) {
        return HEAD + "in vec3 p,n,t;in vec4 a;" + (bones ? BONES : NOBONES) + LAY + (bones ? "\n#define BIG 1.6\n" : "\n#define BIG 2.0\n")   // a: material, tint, width, seed
            + "uniform vec4 Str;void main(){vec3 q=p,o=n,d=t;float sd=a.w;bone(q,o,d);\n"      // Str: width in metres, live part, smallest width in pixels, how loose
            + "vec3 v=Eye.xyz-q;float far=length(v);v/=far;float f=dot(o,v);if(f<-.04){gone();return;}\n"
            + "vec4 c=VP*vec4(q,1.);if(c.w<.12||abs(c.x)>c.w*1.25||abs(c.y)>c.w*1.2||gap(c.xy/c.w,c.w,h1(sd*61.),q.y)){gone();return;}\n"
            + "float ep=floor(Look.z*Str.y+sd*97.);float e=h1(sd*31.7+ep*1.37);float ppm=Eye.w*.5*Look.y/c.w;float w=a.z*Str.x*ppm;float mn=Str.z;float keep=clamp(w*w/(mn*mn),.045,1.);if(sd>keep){gone();return;}w/=sqrt(keep);float rk=sd/keep;\n"
            + "w*=rk<.12?(BIG):rk<.38?1.3:.55+.5*h1(sd*9.1);w=min(w,Eye.w*.06);\n"
            + "vec4 c2=VP*vec4(q+d*.05,1.);vec2 g=(c2.xy/c2.w-c.xy/c.w)*vec2(Look.w,Eye.w);float gl=length(g);g=gl>1e-5?g/gl:vec2(0,1);float j=(e-.5)*(.5*min(1.,a.z*1.5)+Str.w)+(h1(sd*2.3)-.5)*.35;float cs=cos(j),sn=sin(j);g=mat2(cs,sn,-sn,cs)*g;\n"
            + "vec2 sh=(vec2(h1(sd*41.+ep),h1(sd*43.+ep*1.7))-.5)*w*(.35+Str.w*1.6);c.xy+=sh*2./vec2(Look.w,Eye.w)*c.w;\n"
            + "vec3 tc=vec3(mod(a.y,256.),mod(floor(a.y/256.),256.),floor(a.y/65536.))/200.;float z=h1(sd*11.9+ep*.71)-.5;vec3 col=flatly(mat(a.x),o,lit(q+o*.07),z*.16*min(1.,a.z*1.4))*tc*(1.+z*.16+vec3(h1(sd*13.),h1(sd*15.),h1(sd*19.))*.10-.05);\n"
            + "col=finish(col,q,far);float L=w*(3.4+3.*h1(sd*23.));L*=clamp(gl/(.1*ppm),.35,1.);lay(c,g,min(L,Eye.w*.2),w,sd);float dl=w*.9/ppm+.02;gl_Position.z-=dl*Look.x/max(c.w-dl,.1);C=vec4(col,1.);}";
    }

    /** Pieces of line where a surface turns away: a and b are the ends, fa and fb the way the two triangles beside it look. */
    static String edges(boolean bones) {
        return HEAD + "in vec3 p,q,fa,fb;in float s;" + (bones ? "uniform vec4 B[126];in float bi;in vec3 bw;\nvoid bone(inout vec3 p,inout vec3 e,inout vec3 n,inout vec3 t){vec4 r0=vec4(0),r1=vec4(0),r2=vec4(0);float k=bi;float w4=1.-bw.x-bw.y-bw.z;for(int i=0;i<4;i++){float z=floor(k/64.);int b=int(k-z*64.+.5)*3;k=z;float w=i==0?bw.x:i==1?bw.y:i==2?bw.z:w4;if(w>.004){r0+=B[b]*w;r1+=B[b+1]*w;r2+=B[b+2]*w;}}vec4 h=vec4(p,1);p=vec3(dot(r0,h),dot(r1,h),dot(r2,h));h=vec4(e,1);e=vec3(dot(r0,h),dot(r1,h),dot(r2,h));n=vec3(dot(r0.xyz,n),dot(r1.xyz,n),dot(r2.xyz,n));t=vec3(dot(r0.xyz,t),dot(r1.xyz,t),dot(r2.xyz,t));}\n" : "void bone(inout vec3 p,inout vec3 e,inout vec3 n,inout vec3 t){}\n")
            + "uniform vec4 Ln,Lc,Ld;uniform vec4 Hue[4];out vec4 K;\n"      // Ln: width, wobble, how much is drawn, size of the pieces; Lc: seed, passes; Ld: middle of the thing, spread
            + "vec2 px(vec4 c){return c.xy/c.w*vec2(Look.w,Eye.w)*.5;}\n"
            + "vec2 wb(vec2 u,float s){return vec2(vn(u*.021+s)+.5*vn(u*.06+s*1.7),vn(u*.021+s+37.)+.5*vn(u*.06+s*1.7+11.))-.75;}\n"
            + "void main(){vec3 a=p,b=q,x=fa,y=fb;vec3 ra=p,rb=q;bone(a,b,x,y);vec3 v=Eye.xyz-(a+b)*.5;float s0=dot(x,v),s1=dot(y,v);gl_Position=vec4(2,2,2,1);K=vec4(0);if(s0*s1>0.)return;\n"
            + "vec3 mid=(ra+rb)*.5*Ln.w;float cell=h2(floor(mid.xy+vec2(mid.z,mid.z*.7))+Lc.x*7.31);if(cell>Ln.z)return;\n"
            + "vec4 A=VP*vec4(a,1.),C=VP*vec4(b,1.);if(A.w<.15||C.w<.15||gap(A.xy/A.w,A.w,.5,a.y)||gap(C.xy/C.w,C.w,.5,b.y))return;vec2 u=px(A),w=px(C);vec2 d=w-u;float l=length(d);if(l<.3)return;d/=l;vec4 ctr=VP*vec4(Ld.xyz,1.);vec2 out_=normalize((u+w)*.5-px(ctr)+.01);\n"
            + "float end=float(gl_VertexID>>1),sd=float(gl_VertexID&1)-.5;vec4 c=end<.5?A:C;vec2 z=end<.5?u:w;z+=wb(z+Lc.x*50.,Lc.x)*Ln.y+out_*Ld.w*(.4+.6*cell/Ln.z);vec2 o=d*(end-.5)*Ln.x*1.0+vec2(-d.y,d.x)*sd*Ln.x*(.35+1.1*vn(z*.03+Lc.x));z+=o;\n"
            + "gl_Position=vec4(z*2./vec2(Look.w,Eye.w)*c.w,c.z-Lc.y*Look.x/max(c.w-Lc.y,.1),c.w);int hi=int(h1(cell*91.+3.)*3.999);K=vec4(Hue[hi].rgb,Hue[hi].a);}";
    }
    static final String EDGE_F = "#version 300 es\nprecision mediump float;in vec4 K;out vec4 o;void main(){o=vec4(K.rgb*K.a,K.a);}";

    // ---- sky
    static final String SKYW = HEAD + "uniform mat4 IV;in vec2 p;out vec3 D;void main(){gl_Position=vec4(p,.99999,1.);vec4 a=IV*vec4(p,1.,1.);D=a.xyz/a.w-Eye.xyz;}";
    static final String SKYW_F = HEAD + "in vec3 D;out vec4 o;void main(){vec3 d=normalize(D);o=vec4(finish(skyc(d)*.96,Eye.xyz+d*300.,0.),1.);}";
    static final String SKY = HEAD + "in vec4 a;" + LAY + "void main(){float sd=a.w;vec3 d=normalize(a.xyz);float ep=floor(Look.z*Sea.w+sd*97.);vec4 c=VP*vec4(Eye.xyz+d*300.,1.);if(c.w<1.||abs(c.x)>c.w*1.4||abs(c.y)>c.w*1.4){gone();return;}float j=(h1(sd*2.3)-.5)*.9+(h1(sd*71.+ep)-.5)*Sea.w*2.;vec2 g=vec2(cos(j-.5),sin(j-.5));float w=Eye.w*(sd<.12?.042:sd<.45?.021:.0095)*(.7+.6*h1(sd*9.));float z=h1(sd*11.9)-.5;vec3 col=skyc(d)*(1.+z*.14+vec3(h1(sd*13.),h1(sd*15.),h1(sd*19.))*.08-.04);col=finish(col,Eye.xyz+d*300.,0.);c.z=c.w*.9999;lay(c,g,w*(4.+4.*h1(sd*23.)),w,sd);C=vec4(col,1.);}";

    // ---- the bed of the sea
    static final String SAND = "uniform vec4 Mid;float patch_(vec2 p){return vn(p*Land.z)*.6+vn(p*Land.z*3.1+9.)*.4;}\nvec3 sand(vec3 q,vec3 n,float s,float j){float k=patch_(q.xz);float d=dot(n,Sun.xyz)*s*Sun.w;vec3 c=pal(Land.y,1);float w=k+j;float lt=smoothstep(.02,.10,d);c=mix(c,mix(pal(Land.y,2),pal(Land.y,2)*vec3(.80,.72,.78),smoothstep(.56,.62,w)),lt);c=mix(c,pal(Land.y,3),smoothstep(.70,.86,d+(w-.5)*.6)*lt*.55);return mix(c,c*vec3(.55,.62,.80),Land.w*smoothstep(.45,.6,w));}\n";
    static final String BED = HEAD + SAND + "in vec2 p;out vec3 W;void main(){vec2 u=p*abs(p);vec2 q=Mid.xy+u*Mid.z;W=vec3(q.x,dune(q),q.y);gl_Position=VP*vec4(W,1.);}";
    static final String BED_F = HEAD + SAND + "in vec3 W;out vec4 o;void main(){vec3 n=duneN(W.xz);o=vec4(finish(sand(W,n,lit(W+vec3(0,.06,0)),0.)*.95,W,distance(W,Eye.xyz)),1.);}";
    static final String BEDS = HEAD + SAND + LAY + "in float a;uniform vec4 Grid;void main(){float g=Grid.y;float id=float(gl_InstanceID);vec2 ij=vec2(mod(id,g),floor(id/g));vec2 cell=ij+ceil((Mid.xy/Grid.x-g*.5-ij)/g)*g;float sd=fract(h2(cell+Grid.z*17.)*.983+a*1e-9);\n"      // Grid: cell, count, ring, width
        + "vec2 q=(cell+vec2(h1(sd*5.),h1(sd*8.7)))*Grid.x;float r=max(abs(q.x-Mid.x),abs(q.y-Mid.y))/(Grid.x*g*.5);if(r>.62+.36*h1(sd*6.1)){gone();return;}vec3 P=vec3(q.x,dune(q),q.y);vec4 c=VP*vec4(P,1.);if(c.w<.2||abs(c.x)>c.w*1.5||c.y<-c.w*1.6||c.y>c.w*1.2){gone();return;}\n"
        + "vec3 n=duneN(q);float ep=floor(Look.z*Sea.w+sd*97.);float an=(vn(q*.13)-.5)*2.4+(h1(sd*2.3)-.5)*.7+(h1(sd*71.+ep)-.5)*Sea.w*3.;vec3 t=vec3(cos(an),0,sin(an)*.8);t=normalize(t-n*dot(n,t));vec3 b=cross(n,t);float z=h1(sd*11.9)-.5;float s=lit(P+vec3(0,.05,0));vec3 col=sand(P,n,s,z*.18)*(1.+z*.15+vec3(h1(sd*13.),h1(sd*15.),h1(sd*19.))*.07-.035);col=finish(col,P,distance(P,Eye.xyz));\n"
        + "int i=gl_VertexID>>1;float u=float(i)/3.-.5,e=float(gl_VertexID&1)-.5,bd=(h1(sd*7.7)-.5)*.5;float w=Grid.w*(.55+1.1*h1(sd*3.77)*h1(sd*3.77)),L=w*(3.6+3.*h1(sd*23.));vec3 o=t*(L*u)+b*(bd*L*(u*u-.08)*2.+w*e);float k=floor(h1(sd*3.1)*11.99);U=vec2(h1(sd*5.3)<.5?.5+u:.5-u,(k+.04+.92*(e+.5))/12.);o.y+=dune(q+o.xz)-P.y-o.y;gl_Position=VP*vec4(P+o,1.);gl_Position.z-=(.03+.03*Grid.x)*Look.x/max(gl_Position.w-.1,.2);C=vec4(col,1.);}";

    // ---- lines and letters, already in pixels
    static final String LINE = "#version 300 es\nprecision highp float;uniform vec4 Scr;in vec3 p;in vec2 u;in vec4 c;out vec2 U;out vec4 C;void main(){U=u;C=c;gl_Position=vec4(p.x*Scr.x-1.,1.-p.y*Scr.y,p.z,1.);}";
    static final String LINE_F = "#version 300 es\nprecision mediump float;in vec2 U;in vec4 C;uniform sampler2D Spr;out vec4 o;void main(){vec2 s=texture(Spr,U).rg;float a=clamp(s.r*C.a*1.15,0.,1.);o=vec4(C.rgb*s.g*1.12*a,a);}";
    static final String TEXT_F = "#version 300 es\nprecision mediump float;in vec2 U;in vec4 C;uniform sampler2D Spr;out vec4 o;void main(){float a=smoothstep(.42,.58,texture(Spr,U).r)*C.a;o=vec4(C.rgb*a,a);}";
}
