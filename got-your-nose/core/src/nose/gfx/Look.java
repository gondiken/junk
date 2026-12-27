package nose.gfx;

/** The programs that run on the graphics chip. */
final class Look {
    private Look() { }

    static final String[] ATTR = {"aP", "aN", "aT", "aUv", "aM"};
    static final int[] SIZES = {3, 3, 3, 2, 2};

    /** Bends a head: bulging cheeks (uB), a puckered mouth (uK: how much, middle in uH), and what swings on it (uS). */
    private static final String BEND =
        "uniform vec4 uB[3];uniform vec4 uH;uniform vec4 uK;uniform vec4 uS;\n"
        + "vec3 bend(vec3 p){\n"
        + " if(uK.w>.5){\n"
        + "  vec3 q=p;\n"
        + "  for(int i=0;i<3;i++){vec3 d=q-uB[i].xyz;p+=normalize(q)*uB[i].w*exp(-dot(d,d)*7.);}\n"
        + "  if(q.z<0.&&uK.x!=0.){vec2 d=(q.xy-uH.xy)/1.25;float a=length(d),b=atan(d.y,d.x);\n"
        + "   p.z+=.42*uK.x*exp(-a*a*6.);p+=normalize(q)*uK.x*.075*cos(b*15.+.6*sin(b*3.))*exp(-pow((a-.40)/.21,2.));}\n"
        + " }\n"
        + " return p;}\n";

    static final String VS = "#version 300 es\nprecision highp float;\n"
        + "in vec3 aP,aN,aT;in vec2 aUv,aM;uniform mat4 uV,uM,uL;out vec3 vP,vN,vT,vO;out vec2 vUv;out vec4 vL;out float vG,vS;\n" + BEND
        + "void main(){\n"
        + " vec3 t=normalize(aT),n=aN,p=aP,o;\n"
        + " o=bend(p);\n"
        + " if(uK.w>.5){vec3 b=cross(n,t);float e=.012;vec3 x=bend(p+t*e)-o,y=bend(p+b*e)-o;vec3 m=cross(x,y);n=normalize(m);t=normalize(x);}\n"
        + " o+=(uS.xyz+.25*uS.w*vec3(sin(p.y*3.+uS.w*3.),0.,cos(p.x*3.)))*aM.y;\n"
        + " vec4 w=uM*vec4(o,1.);vP=w.xyz;vO=aP;\n"
        // lengths differ along the axes, so directions are divided by the square of each length
        + " vec3 s=1./vec3(dot(uM[0].xyz,uM[0].xyz),dot(uM[1].xyz,uM[1].xyz),dot(uM[2].xyz,uM[2].xyz));\n"
        + " vN=mat3(uM)*(n*s);vT=mat3(uM)*t;vS=dot(aT,aT)>2.?-1.:1.;vUv=aUv;vG=aM.x;vL=uL*w;gl_Position=uV*w;}";

    static final String FS = "#version 300 es\nprecision highp float;precision highp sampler2D;\n"
        + "in vec3 vP,vN,vT,vO;in vec2 vUv;in vec4 vL;in float vG,vS;out vec4 oC;\n"
        + "uniform sampler2D uC,uN,uD;uniform vec4 uE,uH,uAir,uAir2,uTint,uKey,uFx;uniform vec4 uO[10];uniform float uCount;\n"
        + "const vec3 KD=vec3(-.462,.606,-.647);\n"
        // how much of a square window is seen in the direction r; b: how blurred
        + "float win(vec3 r,vec3 d,vec3 x,vec2 h,float b){float k=dot(r,d);if(k<=0.)return 0.;vec3 y=cross(d,x);vec2 q=abs(vec2(dot(r,x),dot(r,y))/k)-h;vec2 e=smoothstep(b,-b,q);return e.x*e.y;}\n"
        + "float shade(){vec3 p=vL.xyz*.5+.5;if(p.x<0.||p.x>1.||p.y<0.||p.y>1.)return 1.;float s=0.,t=1./1536.;\n"
        + " float a=fract(sin(dot(gl_FragCoord.xy,vec2(12.9,78.2)))*43758.5)*6.28;vec2 u=vec2(cos(a),sin(a));mat2 m=mat2(u,-u.y,u.x);\n"
        + " vec2 o[8];o[0]=vec2(.3,.1);o[1]=vec2(-.35,.45);o[2]=vec2(.1,-.6);o[3]=vec2(.8,-.2);o[4]=vec2(-.8,-.3);o[5]=vec2(.45,.85);o[6]=vec2(-.4,-.9);o[7]=vec2(-.75,.6);\n"
        + " for(int i=0;i<8;i++)s+=texture(uD,p.xy+m*o[i]*t*3.4).r>p.z-.0022?1.:0.;return s/8.;}\n"
        + "vec3 film(vec3 c){\n"
        + " c=mat3(.842479,.0423282,.0423757,.0784336,.878469,.0784336,.0792237,.0791661,.879143)*c;\n"
        + " c=clamp((log2(max(c,1e-6))+12.47393)/16.5,0.,1.);vec3 a=c*c,b=a*a;\n"
        + " c=15.5*b*a-40.14*b*c+31.96*b-6.868*a*c+.4298*a+.1191*c-.00232;\n"
        + " c=pow(max(c,0.),vec3(1.32));float l=dot(c,vec3(.2126,.7152,.0722));c=l+1.22*(c-l);\n"
        + " return mat3(1.19688,-.0528969,-.0529716,-.0980209,1.1519,-.0980435,-.0990297,-.0989612,1.15107)*c;}\n"
        + "void main(){\n"
        + " if(uH.w>0.&&vO.z<0.){vec2 h=(vO.xy-uH.xy)/uH.zw;if(dot(h,h)<1.)discard;}\n"
        + " vec3 n=normalize(vN),v=normalize(uE.xyz-vP);if(dot(n,v)<0.&&uFx.y<.5)n=-n;\n"
        + " vec3 t=normalize(vT-n*dot(vT,n)),b=cross(n,t)*vS,m=texture(uN,vUv).xyz*2.-1.;n=normalize(t*m.x+b*m.y+n*m.z);\n"
        + " vec3 c=texture(uC,vUv).rgb;c=c*c*(.305+.695*c)*uTint.rgb;\n"
        + " float g=vG,ao=1.;\n"
        // big round things near by darken what they stand on
        + " for(int i=0;i<int(uCount);i++){vec3 d=uO[i].xyz-vP;float l=length(d),r=uO[i].w;if(l>r*1.02&&l<r*3.){float k=max(0.,dot(n,d)/l);ao*=1.-.75*k*r*r/(l*l);}}\n"
        + " float s=shade(),nl=dot(n,KD);\n"
        + " vec3 soft=sqrt(c+.004)*c;\n"
        + " float w=.14;vec3 lit=c*max(nl,0.)*s+soft*max(0.,(nl+w)/(1.+w)-max(nl,0.))*(.25+.75*s)*.8;\n"
        + " vec3 o=lit*uKey.rgb*uKey.w;\n"
        + " o+=c*ao*(uAir.rgb*(.55+.45*dot(n,vec3(.5,-.1,-.85)))+uAir2.rgb*max(0.,dot(n,vec3(.72,.1,-.68)))*.6+vec3(1.,.72,.45)*max(0.,dot(n,vec3(.55,.62,.56)))*1.1+vec3(.4,.75,1.)*max(0.,dot(n,vec3(-.75,.2,.62)))*.7);\n"
        // what the shine mirrors: the big window, a second one behind, two strips, the coloured walls
        + " vec3 r=reflect(-v,n);float f=.04+.96*pow(1.-max(dot(n,v),0.),5.),bl=mix(.34,.022,g),bf=mix(.5,.11,g);\n"
        + " vec3 X=normalize(vec3(.78,.1,-.46));vec3 q=vec3(1.,.95,.88)*uKey.w*(win(r,KD,X,vec2(.066),bl)*mix(1.2,75.,g*g)*(.25+.75*s)+win(r,KD,X,vec2(.12),bf)*2.6);\n"
        + " q+=vec3(1.,.75,.5)*win(r,normalize(vec3(.55,.75,.35)),vec3(.54,-.8,0.),vec2(.35),bf)*5.+vec3(.55,.8,1.)*win(r,normalize(vec3(-.86,.15,.45)),vec3(.46,0.,.88),vec2(.12,.6),bf)*4.;\n"
        + " q+=uAir2.rgb*win(r,normalize(vec3(.85,.05,-.45)),vec3(.46,0.,.88),vec2(.3,.7),bf)*1.6+uAir.rgb*(.75+.5*r.y);\n"
        + " o+=q*f*(.25+.95*g)*ao;\n"
        + " if(uFx.w>.5)o=vec3(.012,.004,.010)+.05*uAir2.rgb*pow(1.-max(dot(n,v),0.),3.);\n"
        + " o=mix(o,vec3(uFx.z),uFx.x);o=film(o);\n"
        + " oC=vec4(o+(fract(sin(dot(gl_FragCoord.xy,vec2(12.98,78.23)))*43758.5)-.5)*.012,1.)*uTint.a;}";

    static final String VS_SHADE = "#version 300 es\nprecision highp float;\nin vec3 aP,aN,aT;in vec2 aUv,aM;uniform mat4 uV,uM;\n" + BEND
        + "void main(){vec3 o=bend(aP);o+=uS.xyz*aM.y;gl_Position=uV*uM*vec4(o,1.);}";
    static final String FS_SHADE = "#version 300 es\nprecision mediump float;\nvoid main(){}";

    /** The wall behind: a lit middle that falls off to the corners, with rays or rings printed on it. */
    static final String VS_WALL = "#version 300 es\nin vec2 aP;out vec2 vP;void main(){vP=aP;gl_Position=vec4(aP,.9999,1.);}";
    static final String FS_WALL = "#version 300 es\nprecision highp float;in vec2 vP;out vec4 oC;uniform vec4 uA,uB,uC,uF;\n"
        + "void main(){vec2 p=vP*vec2(uF.x,1.)-vec2(0.,uF.y);float d=length(p*vec2(1.,.82));vec3 c=mix(uC.rgb,uB.rgb,smoothstep(0.,.75,d));c=mix(c,uA.rgb,smoothstep(.55,1.45,d));\n"
        + " float a=atan(p.y,p.x);float k=uF.z>1.5?smoothstep(-.02,.02,sin(d*26.-uF.w*1.6)):uF.z>.5?smoothstep(-.06,.06,sin(a*14.+uF.w*.25)):.5;c*=1.+(k-.5)*uA.w*smoothstep(.1,.6,d);\n"
        + " vec2 q=vP*vec2(uF.x,1.);float t=1.-vP.y,X=vP.x*uF.x;\n"
        // the market: a striped awning; the kitchen: tiles; the circus: a tent; the palace: a curtain
        + " if(uB.w>.5&&uB.w<1.5){float w=.13,i=floor(X/w),f=fract(X/w)-.5,e=.17+.055*sqrt(max(0.,1.-4.*f*f));float in_=smoothstep(e+.004,e-.004,t);float s=mod(i,2.);vec3 b=mix(uA.rgb*.9,uC.rgb*1.12,s)*(1.-.35*smoothstep(0.,.2,abs(t-.0)))*(.86+.14*cos(f*6.28));c*=1.-.30*smoothstep(e+.10,e,t)*(1.-in_);c=mix(c,b,in_);}\n"
        + " else if(uB.w<2.5&&uB.w>1.5){vec2 g=abs(fract(q/.23)-.5);float l=smoothstep(.475,.495,max(g.x,g.y));c*=1.-.16*l;vec2 h=fract(q/.23);c*=1.+.05*(h.y-h.x);}\n"
        + " else if(uB.w<3.5&&uB.w>2.5){vec2 z=vec2(q.x,q.y-1.15);float b=atan(z.x,-z.y),s=smoothstep(-.03,.03,sin(b*22.));c=mix(c,c*mix(.72,1.18,s),smoothstep(-.35,.6,q.y));float e=.74+.03*abs(sin(X*24.));}\n"
        + " else if(uB.w>3.5){float s=abs(vP.x);float e=.62+.16*vP.y*vP.y*sign(vP.y)+.02*sin(vP.y*7.);float in_=smoothstep(e-.01,e+.01,s);float f=sin((s*uF.x-.12*vP.y)*62.);c*=1.-.35*smoothstep(e-.16,e,s)*(1.-in_);c=mix(c,uA.rgb*(1.05+.45*f)*(1.-.25*smoothstep(.0,.05,s-e)*0.),in_);}\n"
        + " oC=vec4(c+(fract(sin(dot(gl_FragCoord.xy,vec2(12.98,78.23)))*43758.5)-.5)*.012,1.);}";
}
