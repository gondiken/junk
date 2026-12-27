package ashore.gfx;

/** All shaders. Plain shapes are drawn small and out of sight; from them comes a guide of flat colours, and only the strokes laid after that guide are ever seen. */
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
        + "vec3 finish(vec3 c,vec3 p,float far){float k=1.-exp(-far*Air.w);c=mix(c,Air.rgb,k);if(p.y<brim(p))c=mix(c,wet(c*1.12),Sea.y);c*=Duo.z;if(Duo.w>0.)c=mix(c,vec3(dot(c,vec3(.33))),Duo.w);return c;}\n";
    static final String BONES = "uniform vec4 B[126];uniform vec4 Map[4];in float bi;in vec3 bw;\n"
        + "void bone(inout vec3 p,inout vec3 n,inout vec3 t){vec4 r0=vec4(0),r1=vec4(0),r2=vec4(0);float k=bi;float w4=1.-bw.x-bw.y-bw.z;for(int i=0;i<4;i++){float q=floor(k/64.);int b=int(k-q*64.+.5)*3;k=q;float w=i==0?bw.x:i==1?bw.y:i==2?bw.z:w4;if(w>.004){r0+=B[b]*w;r1+=B[b+1]*w;r2+=B[b+2]*w;}}vec4 h=vec4(p,1);p=vec3(dot(r0,h),dot(r1,h),dot(r2,h));n=normalize(vec3(dot(r0.xyz,n),dot(r1.xyz,n),dot(r2.xyz,n)));t=vec3(dot(r0.xyz,t),dot(r1.xyz,t),dot(r2.xyz,t));}\n"
        + "float mat(float m){if(m<15.5){int i=int(m+.5);return Map[i>>2][i&3];}return m;}\n";
    static final String NOBONES = "void bone(inout vec3 p,inout vec3 n,inout vec3 t){}\nfloat mat(float m){return m;}\n";

    /** Out of sight: what stands where. First picture: material, thing, dark drawing on it, kind and looseness. Second: the way it looks, and light. */
    static String wash(boolean bones) {
        return HEAD + "in vec3 p,n;in float m;" + (bones ? BONES + "in vec2 uv;" : NOBONES) + "out vec3 W,N;out vec2 F;flat out float M;void main(){vec3 q=p,o=n,t=n;bone(q,o,t);W=q;N=o;F=" + (bones ? "uv" : "vec2(0)") + ";M=mat(m);gl_Position=VP*vec4(q,1.);}";
    }
    static final String WASH_F = HEAD + "in vec3 W,N;in vec2 F;flat in float M;uniform vec4 Id;uniform sampler2D Face;layout(location=0) out vec4 o;layout(location=1) out vec4 o1;void main(){vec3 n=normalize(N);if(dot(n,Eye.xyz-W)<0.)n=-n;float k=F.x>0.?(Id.z>.5?texture(Face,F).r:0.):-F.x;o=vec4(M/255.,Id.x/255.,k,Id.y/255.);o1=vec4(n*.5+.5,lit(W+n*.05));}";
    /** The same with the gap, for the few moments it is needed: throwing points away costs speed. */
    static final String WASH_GAP_F = WASH_F.replace("vec3 n=normalize(N);", "vec2 sq=gl_FragCoord.xy*2./Id2.xy-1.;if(gap(sq,1./gl_FragCoord.w,vn(gl_FragCoord.xy*18./Id2.y),W.y))discard;vec3 n=normalize(N);").replace("uniform vec4 Id;", "uniform vec4 Id,Id2;");
    static final String NOTHING_F = "#version 300 es\nprecision mediump float;out vec4 o;void main(){o=vec4(1.);}";

    static String shade(boolean bones) {
        return HEAD + "in vec3 p,n;in float m;" + (bones ? BONES : NOBONES) + "void main(){vec3 q=p,o=n,t=n;bone(q,o,t);gl_Position=SM*vec4(q,1.);}";
    }


    // ---- the bed of the sea
    static final String SAND = "uniform vec4 Mid;float patch_(vec2 p){return vn(p*Land.z)*.6+vn(p*Land.z*3.1+9.)*.4;}\nvec3 sand(vec3 q,vec3 n,float s,float j){float k=patch_(q.xz);float d=dot(n,Sun.xyz)*s*Sun.w;vec3 c=pal(Land.y,1);float w=k+j;float lt=smoothstep(.02,.10,d);c=mix(c,mix(pal(Land.y,2),pal(Land.y,2)*vec3(.80,.72,.78),smoothstep(.56,.62,w)),lt);c=mix(c,pal(Land.y,3),smoothstep(.70,.86,d+(w-.5)*.6)*lt*.55);return mix(c,c*vec3(.55,.62,.80),Land.w*smoothstep(.45,.6,w));}\n";
    static final String BED = HEAD + SAND + "in vec2 p;out vec3 W;void main(){vec2 u=p*abs(p);vec2 q=Mid.xy+u*Mid.z;W=vec3(q.x,dune(q),q.y);gl_Position=VP*vec4(W,1.);}";
    static final String BED_F = HEAD + "in vec3 W;layout(location=0) out vec4 o;layout(location=1) out vec4 o1;void main(){vec3 n=duneN(W.xz);o=vec4(1.,0.,0.,0.);o1=vec4(n*.5+.5,lit(W+vec3(0,.06,0)));}";

    // ---- the guide
    /** One triangle over everything. */
    static final String FULL = "#version 300 es\nprecision highp float;in vec2 p;out vec2 U;void main(){U=p*.5+.5;gl_Position=vec4(p,0.,1.);}";
    /** Flat colours from what stands where: smoothed light cut into four tones, dark lines where something stands before something else, air, water and sky. Second picture: edges, looseness, features to paint finely, how much of a figure it is. */
    static final String GUIDE_F = HEAD + SAND + "in vec2 U;uniform mat4 IV;uniform sampler2D A,B,Z;uniform vec4 Gs,Gh;layout(location=0) out vec4 o;layout(location=1) out vec4 o1;\n"
        // Gh: a sea that is only drawn: how far from the top in widths, time, seed, is there one
        + "vec3 ghost(vec3 c){if(Gh.w<.5)return c;float x=U.x,y=(1.-U.y)*Gs.y/Gs.x,k=x*13.,i=floor(k),f=k-i;f=f*f*(3.-2.*f);float ln=Gh.x+.018*sin(x*11.+Gh.y*9.)+.012*sin(x*27.-Gh.y*14.)+.022*(mix(h1(i+Gh.z),h1(i+1.+Gh.z),f)-.5);if(y<ln)return c;float l=dot(c,vec3(.333));vec3 q=mix(vec3(.02,.06,.12),vec3(.03,.22,.31),smoothstep(.10,.24,l));q=mix(q,vec3(.09,.64,.65),smoothstep(.36,.46,l));return mix(q,vec3(.62,.96,.87),smoothstep(.66,.76,l));}\n"
        + "vec3 place(vec2 u,float z){vec4 a=IV*vec4(vec3(u,z)*2.-1.,1.);return a.xyz/a.w;}\n"
        + "float lin(float z){return Look.x/(1.0005-z);}\n"      // Look.x is half of what lies between near and far, so this grows with the distance
        + "void main(){ivec2 t=ivec2(gl_FragCoord.xy),z1=textureSize(A,0)-1;vec4 a=texelFetch(A,t,0);float d=texelFetch(Z,t,0).r;int m=int(a.r*255.+.5);\n"
        + "if(d>.99999){vec3 q=normalize(place(U,.5)-Eye.xyz);o=vec4(ghost(finish(skyc(q),Eye.xyz+q*300.,0.)),1.);float e=0.;for(int i=0;i<4;i++){ivec2 s=clamp(t+ivec2((i&1)*2-1,(i>>1)*2-1),ivec2(0),z1);if(texelFetch(Z,s,0).r<.99999)e=1.;}o1=vec4(e,0.,0.,0.);return;}\n"
        + "vec3 W=place(U,d);float far=distance(W,Eye.xyz);vec4 b=texelFetch(B,t,0);vec3 n=(b.xyz-.5)*2.;float s=b.w,w=1.,edge=0.,lo=0.,ld=log(far);int id=int(a.g*255.+.5);\n"
        + "for(int i=0;i<8;i++){ivec2 of=i<4?ivec2((i&1)*2-1,(i>>1)*2-1):i<6?ivec2((i&1)*4-2,0):ivec2(0,(i&1)*4-2);ivec2 q=clamp(t+of,ivec2(0),z1);vec4 x=texelFetch(A,q,0);bool same=int(x.g*255.+.5)==id;float dq=texelFetch(Z,q,0).r;float lq=dq>.99999?ld+2.:log(distance(place((vec2(q)+.5)/Gs.xy,dq),Eye.xyz));lo+=lq-ld;if(same&&abs(lq-ld)<.08){vec4 y=texelFetch(B,q,0);n+=(y.xyz-.5)*2.;s+=y.w;w+=1.;}if(i<4&&(!same||abs(x.r-a.r)>.002))edge=1.;}\n"
        + "n=normalize(n);s/=w;float kf=a.a*255.+.5;float loose=floor(kf/16.);int kind=int(kf-loose*16.);\n"
        + "vec3 c=m==255?sand(W,n,s,0.):flatly(float(m),n,s,0.);if(kind==1){vec2 g=vec2(W.x+W.z*.62,W.y+W.z*.35);float up=step(abs(n.y),.55);float k1=smoothstep(.50,.62,vn(g*.42+3.)*.65+vn(g*1.3)*.35),k2=smoothstep(.55,.66,vn(g*.33+41.)*.7+vn(g*1.1+7.)*.3),k3=up*smoothstep(.62,.74,vn(vec2(g.x*2.6,W.y*.28+g.x)))*.8;c=mix(c,c*vec3(.66,.66,.88)+vec3(.01,.01,.04),max(k1*.75,k3));c=mix(c,c*vec3(1.16,1.05,.86)+vec3(.05,.02,0.),k2*.8*(1.-k3));}\n"
        + "c=mix(c,vec3(.10,.04,.11),a.b*.86);if(kind>0){float je=smoothstep(.22,.6,lo/4.);c=mix(c,vec3(.07,.04,.15),je*(kind==1?.75:.9));}\n"
        + "vec3 fc=finish(c,W,far);if(Low.w>0.&&kind!=2&&kind!=5&&n.y<.8){float px=Look.y/Low.w;vec2 dd=(U*2.-1.-Low.yz)*vec2(Gs.x/Gs.y,1.)/px;float k=smoothstep(.5,1.6,far-Low.w)*(1.-smoothstep(.5,1.7,length(dd*vec2(1.3,.85))));vec3 mist=Air.rgb*(.30/max(.12,dot(Air.rgb,vec3(.33)))*.6+.75);fc=mix(fc,min(mist,vec3(.95)),k*.55);}o=vec4(ghost(fc),1.);float fig=kind==0?0.:kind==1?.16*exp(-max(0.,far-14.)*.03):1.;if(kind==0&&edge<.5)edge=0.;float fine=kind>1?mix(.85,.10,smoothstep(210.,640.,Gs.z*Look.y/far)):kind==1?.12:0.;o1=vec4(edge*(kind==1?exp(-max(0.,far-20.)*.02):1.),loose/15.,clamp(fine+a.b*step(1.5,float(kind))*1.2,0.,1.),fig);}";
    /** Which way the shapes run, from the guide: twice the angle, so that opposite ways agree, and stronger at strong edges. */
    static final String FLOW_F = "#version 300 es\nprecision highp float;in vec2 U;uniform sampler2D A,B,N,Z;uniform vec4 Gs;uniform mat4 View;layout(location=0) out vec4 o;layout(location=1) out vec4 o1;vec3 g(vec2 d){return textureLod(A,U+d/Gs.xy,.6).rgb;}\n"
        + "void main(){vec3 a=g(vec2(-1.6,-1.6)),b=g(vec2(0,-1.6)),c=g(vec2(1.6,-1.6)),d=g(vec2(-1.6,0)),e=g(vec2(1.6,0)),f=g(vec2(-1.6,1.6)),h=g(vec2(0,1.6)),i=g(vec2(1.6,1.6));vec3 x=c+2.*e+i-a-2.*d-f,y=f+2.*h+i-a-2.*b-c;float xx=dot(x,x),yy=dot(y,y),xy=dot(x,y);vec2 v=vec2(xx-yy,2.*xy);v/=length(v)+.12;\n"
        + "vec4 q=texture(B,U);vec3 n=(textureLod(N,U,0.).xyz-.5)*2.;vec2 s=(View*vec4(n,0.)).xy;float z=textureLod(Z,U,0.).r;float an=z>.9999?1.1+sin(U.x*5.+U.y*3.)*.5:q.a<.01?1.5708+.16*sin(U.x*7.+U.y*23.):.35;vec2 w=vec2(cos(2.*an),sin(2.*an));if(q.a>.01){float l=dot(s,s);w=mix(w,vec2(s.x*s.x-s.y*s.y,2.*s.x*s.y)/max(l,1e-4),smoothstep(.02,.2,l));}v+=w*.035;o=vec4(v*.48+.5,0.,1.);\n"
        + "vec2 p=.75/Gs.xy;vec4 k=max(max(texture(B,U+p),texture(B,U-p)),max(texture(B,U+vec2(p.x,-p.y)),texture(B,U+vec2(-p.x,p.y))));o1=vec4(k.r,k.g,k.b,q.a);}";
    static final String BLUR_F = "#version 300 es\nprecision highp float;in vec2 U;uniform sampler2D A,B;uniform vec4 Gs;layout(location=0) out vec4 o;layout(location=1) out vec4 o1;void main(){vec2 d=Gs.zw;vec4 a=texture(A,U)*.24,b=texture(B,U)*.34;for(int i=1;i<=3;i++){float k=i==1?1.3:i==2?3.1:5.;float w=i==1?.21:i==2?.12:.05,v=i==1?.27:i==2?.06:0.;a+=(texture(A,U+d*k)+texture(A,U-d*k))*w;b+=(texture(B,U+d*k)+texture(B,U-d*k))*v;}o=a;o1=b;}";
    /** Small shapes of her, of creatures and of people, from which rough lines are drawn round them. */
    static final String MASK_F = "#version 300 es\nprecision highp float;in vec2 U;uniform sampler2D A;uniform vec4 Gs;out vec4 o;void main(){vec4 r=vec4(0);ivec2 z=textureSize(A,0)-1;for(int i=0;i<16;i++){vec2 q=U+(vec2(i&3,i>>2)-1.5)*.55/Gs.xy;float f=texelFetch(A,clamp(ivec2(q*vec2(z+1)),ivec2(0),z),0).a*255.+.5;int k=int(mod(f,16.));r+=vec4(k==2,k==4,k==5,k==3);}o=r/16.;}";

    // ---- the strokes
    /** Every stroke has a home in the picture. It is laid down near it, then goes with the thing it was laid on, until that turns away, it has gone too far, or the hand lays it anew. What is kept: its place in the world, on which moving thing, and when. */
    static final String LIVE_F = "#version 300 es\nprecision highp float;precision highp int;precision highp sampler2D;precision highp usampler2D;uniform usampler2D Was;uniform sampler2D A,B,C,Z,I;uniform mat4 VP,IV;uniform vec4 Eye,Tk,Un,Ly[4],Lw[4],Lj[4],Mv[162];\n"      // Tk: tick, is it a new one, looseness, forget everything; Un: units across and up, fewer strokes; Ly: first, how many, across, up; Lw: spacing, width, blur, only details; Lj: turn, colour
        + "layout(location=0) out uvec4 o;layout(location=1) out vec4 oc;layout(location=2) out vec4 oa;\n"
        + "bool own(vec2 v,vec2 d,vec4 m){vec4 a=textureLod(I,clamp(v+d,.001,.999),0.),b=textureLod(I,clamp(v-d,.001,.999),0.);return abs(a.r-m.r)+abs(b.r-m.r)<.003&&abs(a.g-m.g)+abs(b.g-m.g)<.003;}\n"
        + "uint hs(uint x){x^=x>>16;x*=0x7feb352du;x^=x>>15;x*=0x846ca68bu;x^=x>>16;return x;}float r(uint s,uint k){return float(hs(s*31u+k*7919u+17u)>>8)/16777216.;}\n"
        + "void main(){ivec2 t=ivec2(gl_FragCoord.xy);int i=t.y*256+t.x;int l=i<int(Ly[1].x)?0:i<int(Ly[2].x)?1:i<int(Ly[3].x)?2:3;int n=int(Ly[l].y);int k=i-int(Ly[l].x);oc=vec4(0);oa=vec4(0);o=uvec4(0u);if(k>=n)return;\n"
        + "int c=int((uint(k)*7919u+13u)%uint(n));int nx=int(Ly[l].z);vec2 cell=vec2(c%nx,c/nx);uint sd=hs(uint(i)+1u);float st=Lw[l].x;vec2 home=(cell+vec2(r(sd,1u),r(sd,2u))-.5)*st;\n"
        + "uvec4 w=texelFetch(Was,t,0);uint it=w.w&255u;vec3 P=uintBitsToFloat(w.xyz);bool sky=it==255u;if(it>0u&&it<54u){int j=int(it)*3;vec4 h=vec4(P,1.);P=vec3(dot(Mv[j],h),dot(Mv[j+1],h),dot(Mv[j+2],h));}\n"
        + "vec4 q=VP*vec4(sky?P+Eye.xyz:P,1.);bool ok=Tk.w<.5&&w.w!=0u&&q.w>.1;vec2 u=q.xy/q.w*.5+.5;uint tick=uint(Tk.x);\n"
        + "if(ok){ok=all(lessThan(abs(u-.5),vec2(.56)))&&length(u*Un.xy-home)<max(st*1.6,l==0?70.:46.);vec2 v=clamp(u,.001,.999);float d=textureLod(Z,v,0.).r;if(sky)ok=ok&&d>.99999;else{vec4 g=IV*vec4(vec3(v,d)*2.-1.,1.);float zd=1./g.w,zp=q.w;ok=ok&&d<.99999&&abs(zd-zp)<.10+.06*zp;}\n"
        + "if(ok&&Tk.y>.5){vec4 b=textureLod(C,v,0.);float p=min(1.,(.018+.10*b.a)*(1.-.65*b.b)+Tk.z+b.g);ok=r(sd,tick*5u+3u)>p;}}\n"
        + "uint born=(w.w>>8)&65535u;if(!ok){born=(tick+uint(Tk.w>.5))&65535u;u=home;if(Tk.y>.5||Tk.w<.5)u+=(vec2(r(sd,born*3u+7u),r(sd,born*3u+8u))-.5)*st*.9;u/=Un.xy;vec2 v=clamp(u,.001,.999);float d=textureLod(Z,v,0.).r;vec4 g=IV*vec4(vec3(u,min(d,.9999))*2.-1.,1.);P=g.xyz/g.w;it=uint(textureLod(I,v,0.).g*255.+.5);if(d>.99999){it=255u;P=normalize(P-Eye.xyz)*300.;}}\n"
        + "o=uvec4(floatBitsToUint(P),it|(born<<8)|0x80000000u);\n"
        + "uint s2=sd^(born*2654435u);vec2 v=clamp(u,.002,.998);vec4 b=textureLod(C,v,0.);float det=clamp(b.r*1.5+b.b,0.,1.),fig=clamp(b.a+b.r*1.6,0.,1.);vec4 me4=textureLod(I,v,0.);bool body=it>0u&&it<54u;if(body){float tall=Un.y*.5*length(vec3(VP[0][1],VP[1][1],VP[2][1]))/max(.1,(VP*vec4(P,1.)).w);det=max(det,mix(.9,.35,smoothstep(210.,640.,tall)));fig=max(fig,.9);}float on=1.;if(Lw[l].w>.5&&r(sd,9u)>det*Un.z)on=0.;if(l>0&&r(sd,10u)>.18+.82*fig)on=0.;\n"
        + "vec3 g=textureLod(A,v,body&&l>1?0.:Lw[l].z).rgb;float z=r(s2,1u)+r(s2,2u)+r(s2,3u)-1.5;float cj=Lj[l].y*(body?.6:1.);g*=1.+z*2.*cj+(vec3(r(s2,4u),r(s2,5u),r(s2,6u))-.5)*1.8*cj;vec2 f=textureLod(B,v,0.).xy-.5;float an=.5*atan(f.y,f.x)+1.5708+(r(s2,7u)+r(s2,8u)-1.)*2.4*(Lj[l].x*(body?.55:1.)+Tk.z*.35+b.g*.5);float lr=r(s2,12u),cut=1.;if(it>0u&&it!=255u&&l<3&&fig>.5){vec2 dd=vec2(cos(an),sin(an))/Un.xy*(l==0?98.8:l==1?38.4:16.8)*.46*(.55+pow(lr,1.5));int e0=int(textureLod(I,clamp(v+dd,.001,.999),0.).g*255.+.5),e1=int(textureLod(I,clamp(v-dd,.001,.999),0.).g*255.+.5);int me=int(it);float q0=r(s2,21u);if(e0!=me&&e1!=me){on=l>0&&q0<.05?1.:0.;cut=.3;}else if(e0!=me||e1!=me){lr*=.25;cut=.45;if(l<2&&q0>(l==0?.0:.4))on=0.;}}float wr=r(s2,11u)*cut;if(body&&l>0&&on>.5){vec2 hf=.42*Lw[l].y*(l==3?7.:6.)/Un.xy*(.55+pow(lr,1.5));bool a0=own(v,vec2(cos(an),sin(an))*hf,me4),a1=own(v,vec2(-sin(an),cos(an))*hf,me4);if(!a0){if(a1)an+=1.5708;else{if(l==1)on=0.;lr*=.2;wr*=.5;}}}else if(!body&&it==0u&&l<3&&r(s2,22u)>.22){vec2 hf=.40*Lw[l].y*(l==0?4.6:6.)/Un.xy*(.55+pow(lr,1.5));if(!own(v,vec2(cos(an),sin(an))*hf,me4)){if(own(v,vec2(cos(an),sin(an))*hf*.5,me4))lr*=.3;else if(own(v,vec2(-sin(an),cos(an))*hf*.6,me4)){an+=1.5708;lr*=.3;}else{lr*=.1;wr*=l==0?.3:.6;}}}oc=vec4(g,on);if(l==3&&it>0u&&b.b>.55){float q=smoothstep(.55,1.,b.b);wr*=1.-.9*q;lr*=1.-.9*q;}oa=vec4(fract(an/3.14159265),wr,lr,r(s2,13u));}";
    /** Lays a stroke: a bent strip of eight corners. */
    static final String STROKE = "#version 300 es\nprecision highp float;precision highp int;precision highp sampler2D;precision highp usampler2D;in float a;uniform usampler2D Was;uniform sampler2D Cs,As;uniform mat4 VP;uniform vec4 Eye,Un,La;out vec2 U;flat out vec4 C;\n"      // La: first, width, length, paint
        + "void main(){int i=gl_InstanceID+int(La.x);ivec2 t=ivec2(i&255,i>>8);vec4 c=texelFetch(Cs,t,0);U=vec2(0);C=vec4(0);gl_Position=vec4(2.,2.,2.,1.);if(c.a<.5)return;uvec4 w=texelFetch(Was,t,0);vec3 P=uintBitsToFloat(w.xyz);if((w.w&255u)==255u)P+=Eye.xyz;vec4 q=VP*vec4(P,1.);if(q.w<.05)return;vec4 r=texelFetch(As,t,0);float an=r.x*3.14159265;vec2 d=vec2(cos(an),sin(an));\n"
        + "float W=La.y*(.5+1.1*pow(r.y,1.6)),L=La.y*La.z*(.55+pow(r.z,1.5));int k=int(a+.5);float s=float(k>>1)/3.-.5,e=float(k&1)-.5,b=(fract(r.w*37.)-.5)*.5;vec2 g=vec2(-d.y,d.x);vec2 o=d*(L*s)+g*(b*L*(s*s-.08)*2.);vec2 m=normalize(d+g*(b*s*4.));o+=vec2(-m.y,m.x)*(W*e);float sp=floor(fract(r.w*91.)*11.99);U=vec2(fract(r.w*53.)<.5?.5+s:.5-s,(sp+.04+.92*(e+.5))/12.);gl_Position=vec4(q.xy/q.w+o*2./Un.xy,0.,1.);C=vec4(c.rgb,La.w);}";
    static final String STROKE_F = "#version 300 es\nprecision mediump float;in vec2 U;flat in vec4 C;uniform sampler2D Spr;out vec4 o;void main(){vec2 s=texture(Spr,U).rg;float a=min(1.,s.r*C.a);if(a<.02)discard;o=vec4(C.rgb*(s.g*1.18)*a,a);}";
    static final String UNDER_F = "#version 300 es\nprecision mediump float;in vec2 U;uniform sampler2D A;out vec4 o;void main(){o=vec4(textureLod(A,U,1.2).rgb*.94,1.);}";
    /** Onto the screen: colours torn apart, or only two or three left for a blow, and a little grain. */
    static final String SHOW_F = "#version 300 es\nprecision highp float;in vec2 U;uniform sampler2D A;uniform vec4 Fx;out vec4 o;void main(){vec3 c=texture(A,U).rgb;if(Fx.x>0.){c.r=texture(A,U-vec2(Fx.x,0.)).r;c.b=texture(A,U+vec2(Fx.x,0.)).b;}vec3 I=vec3(.05,.06,.11),R=vec3(1.,.23,.18),B=vec3(.95,.91,.82);float l=dot(c,vec3(.33));if(Fx.y>2.5)c=l<.40?I:B*.94;else if(Fx.y>1.5)c=mix(I,B,smoothstep(.34,.40,l));else if(Fx.y>.5)c=mix(mix(I,R,smoothstep(.26,.32,l)),B,smoothstep(.60,.68,l));\n"
        + "vec2 q=floor(gl_FragCoord.xy*.5);float g=fract(sin(dot(q,vec2(12.9898,78.233)))*43758.5453)-.5;o=vec4(c*(1.+.05*g),1.);}";

    // ---- lines and letters, already in pixels
    static final String LINE = "#version 300 es\nprecision highp float;uniform vec4 Scr;in vec3 p;in vec2 u;in vec4 c;out vec2 U;out vec4 C;void main(){U=u;C=c;gl_Position=vec4(p.x*Scr.x-1.,1.-p.y*Scr.y,p.z,1.);}";
    static final String LINE_F = "#version 300 es\nprecision mediump float;in vec2 U;in vec4 C;uniform sampler2D Spr;out vec4 o;void main(){vec2 s=texture(Spr,U).rg;float a=clamp(s.r*C.a*1.15,0.,1.);o=vec4(C.rgb*s.g*1.12*a,a);}";
    /** The same, and some lines carry the colour of another place. */
    static final String LINE_W_F = "#version 300 es\nprecision mediump float;in vec2 U;in vec4 C;uniform sampler2D Spr,A;out vec4 o;void main(){vec2 s=texture(Spr,U).rg;float a=clamp(s.r*C.a*1.15,0.,1.);vec3 c=C.r<-.5?textureLod(A,vec2(-1.-C.r,C.g),3.).rgb*1.12:C.rgb;o=vec4(c*s.g*1.12*a,a);}";
    /** The same, hidden by what stands before it. */
    static final String LINE_Z_F = "#version 300 es\nprecision highp float;in vec2 U;in vec4 C;uniform sampler2D Spr,Z;uniform vec4 Scr;out vec4 o;void main(){if(gl_FragCoord.z>textureLod(Z,gl_FragCoord.xy*Scr.zw,0.).r+.00001)discard;vec2 s=texture(Spr,U).rg;float a=clamp(s.r*C.a*1.15,0.,1.);o=vec4(C.rgb*s.g*1.12*a,a);}";
    static final String TEXT_F = "#version 300 es\nprecision mediump float;in vec2 U;in vec4 C;uniform sampler2D Spr;out vec4 o;void main(){float a=smoothstep(.42,.58,texture(Spr,U).r)*C.a;o=vec4(C.rgb*a,a);}";
}
