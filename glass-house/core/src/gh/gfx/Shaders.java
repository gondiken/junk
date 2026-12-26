package gh.gfx;

/** The programs that run on the graphics chip. */
public final class Shaders {
    public static final class Prog {
        public final int id;
        private final Gl gl;
        private final java.util.HashMap<String, Integer> at = new java.util.HashMap<String, Integer>();
        Prog(Gl gl, String v, String f, String... a) { this.gl = gl; id = gl.program(v, HEAD + f, a); }
        public int u(String n) {
            Integer i = at.get(n);
            if (i == null) at.put(n, i = gl.uniform(id, n));
            return i;
        }
    }

    private static final String HEAD = "#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\n";
    /** The end wall as a lamp: colour seen along a ray that starts at p. Blurred by b. */
    private static final String WALL =
        "uniform sampler2D uEnd; uniform float uEndZ;\n"
        + "vec3 wall(vec3 p, vec3 r, float b){ float t=(uEndZ-p.z)/max(r.z,0.02); vec3 q=p+r*t; vec2 u=vec2(q.x*0.1+0.5,1.0-q.y*0.1);\n"
        + " vec2 e=smoothstep(vec2(0.0),vec2(0.06),u)*smoothstep(vec2(0.0),vec2(0.06),1.0-u); return texture2D(uEnd,clamp(u,0.0,1.0),b).rgb*e.x*e.y*step(0.02,r.z); }\n";

    public final Prog ice, wall, stone, cast, decal, ui;

    public Shaders(Gl gl) {
        // The floor and the ice, with the target set into it.
        ice = new Prog(gl,
            "uniform mat4 uVP; attribute vec3 aPos; varying vec3 vP; void main(){ vP=aPos; gl_Position=uVP*vec4(aPos,1.0); }",
            WALL + "varying vec3 vP; uniform vec4 uEye; uniform sampler2D uGround, uRose, uNoise; uniform vec4 uLead; uniform vec4 uLeadC; uniform vec4 uLight; uniform vec4 uKeep;\n"
            + "void main(){\n"
            + " vec2 g=vec2((vP.x+5.0)*0.1,(19.0-vP.z)/24.0);\n"
            + " vec3 c=texture2D(uGround,g).rgb; c*=c;\n"
            + " float ax=abs(vP.x), on=1.0-smoothstep(1.945,1.955,ax);\n"
            + " vec3 v=normalize(uEye.xyz-vP); float dist=length(uEye.xyz-vP);\n"
            + " vec4 n1=texture2D(uNoise,vP.xz*0.9), n2=texture2D(uNoise,vP.xz*0.23+0.37);\n"
            + " float near=clamp(1.6-dist*0.11,0.0,1.0);\n"
            + " float peb=(n1.r-0.5)*near;\n"
            // Lines let into the ice.
            + " float w=0.012+dist*0.0006, l=0.0;\n"
            + " vec2 hd=vP.xz-vec2(0.0,13.0); float r=length(hd);\n"
            + " float outside=smoothstep(1.60,1.62,r);\n"
            + " l=max(l,(1.0-smoothstep(w,w*2.0,abs(vP.x)))*step(-1.4,vP.z)*step(vP.z,15.0));\n"
            + " l=max(l,1.0-smoothstep(w,w*2.0,abs(vP.z-13.0)));\n"
            + " l=max(l,1.0-smoothstep(w,w*2.0,abs(vP.z-14.6)));\n"
            + " l=max(l,1.0-smoothstep(w*2.4,w*3.6,abs(vP.z-7.6)));\n"
            + " vec3 ice=c*uLight.x*vec3(0.60,0.80,1.04)*(1.0+peb*0.16+(n2.g-0.5)*0.10)*(1.0-0.30*smoothstep(0.9,1.95,ax));\n"
            + " ice=mix(ice,vec3(0.030,0.045,0.075),l*outside*0.72);\n"
            // The rose window: glass under a skin of ice, lit from below; the leader's light fills the panes that count.
            + " vec2 ru=hd*(100.0/(208.0*1.6)); ru.y=-ru.y; vec3 gl=texture2D(uRose,ru+0.5).rgb; gl*=gl;\n"
            + " float lum=dot(gl,vec3(0.3,0.5,0.2));\n"
            + " vec3 house=gl*uLight.y*(0.93+n2.r*0.14);\n"
            + " float inl=1.0-smoothstep(uLead.x-0.02,uLead.x+0.02,r);\n"
            + " house=mix(house,uLeadC.rgb*(lum*1.5+0.06)+house*0.35,inl*uLeadC.a*0.62);\n"
            + " float rim=1.0-smoothstep(0.012,0.030,abs(r-uLead.x));\n"
            + " house+=(uLeadC.rgb+0.08)*rim*min(1.0,uLeadC.a*2.6)*1.5;\n"
            + " ice=mix(house,ice,outside);\n"
            // What the ice mirrors.
            + " vec3 nn=normalize(vec3((n1.r-0.5)*0.012,1.0,(n1.r-0.5)*0.024+(n1.g-0.5)*0.010));\n"
            + " vec3 rr=reflect(-v,nn); float f=0.02+0.98*pow(1.0-max(v.y,0.0),4.0);\n"
            + " vec3 m=wall(vP,rr,2.0); m=m*m;\n"
            + " ice+=m*(f*2.6)*mix(uKeep.x,1.0,outside)*uLight.z;\n"
            + " vec3 fl=c*uLight.x+m*f*0.7*uLight.z;\n"
            + " c=mix(fl,ice,on);\n"
            // Kerb: a rounded strip of worn metal along the sheet.
            + " float k=(ax-1.99)/0.045; float kb=1.0-smoothstep(0.85,1.0,abs(k)); float kn=sqrt(max(0.0,1.0-k*k));\n"
            + " c=mix(c,vec3(0.035,0.04,0.05)*(0.5+kn)+vec3(0.30,0.34,0.42)*pow(max(0.0,kn*0.75+sign(vP.x)*-k*0.4),14.0)*(0.6+0.8*n1.g),kb);\n"
            + " c*=uLight.w; c=1.0-exp(-c*1.7); gl_FragColor=vec4(sqrt(c),1.0); }",
            "aPos");
        wall = new Prog(gl,
            "uniform mat4 uVP; attribute vec3 aPos; attribute vec2 aUv; varying vec2 vU; varying vec3 vP; void main(){ vU=aUv; vP=aPos; gl_Position=uVP*vec4(aPos,1.0); }",
            "varying vec2 vU; varying vec3 vP; uniform sampler2D uTex; uniform vec4 uTone;\n"
            + "void main(){ vec3 c=texture2D(uTex,vU).rgb; c*=c; float up=smoothstep(10.0,6.6,vP.y); up=up*up*smoothstep(9.9,9.0,vP.y); c*=uTone.x; c+=vec3(0.006,0.009,0.016)*uTone.y; c*=up; c+=vec3(0.0009,0.0011,0.0020)*smoothstep(10.0,8.0,vP.y); gl_FragColor=vec4(sqrt(c),1.0); }",
            "aPos", "aUv");
        // Cut glass, leaded on top. The pattern is seen twice: on the surface, and again as its light on the stone's floor.
        stone = new Prog(gl,
            "uniform mat4 uVP; uniform vec4 uAt; uniform vec4 uTurn; attribute vec3 aPos; attribute vec3 aNor; varying vec3 vP,vN,vO; varying float vF;\n"
            + "vec3 rot(vec3 p){ return vec3(p.x*uTurn.x-p.z*uTurn.y,p.y,p.x*uTurn.y+p.z*uTurn.x); }\n"
            + "void main(){ vO=aPos; vec3 q=rot(aPos)*uAt.w; q.y*=uTurn.z; vP=q+uAt.xyz; vN=rot(aNor); vN.y*=uTurn.z; gl_Position=uVP*vec4(vP,1.0); }",
            WALL + "varying vec3 vP,vN,vO; uniform vec4 uEye,uMain,uSecond,uTurn,uAt,uKind; uniform sampler2D uTop;\n"
            + "vec3 pat(vec2 p){ vec2 u=clamp(p*0.49+0.5,0.004,0.996); return texture2D(uTop,(u+vec2(mod(uKind.x,4.0),floor(uKind.x*0.25+0.01)))*vec2(0.25,0.33333)).rgb; }\n"
            + "vec3 unrot(vec3 p){ return vec3(p.x*uTurn.x+p.z*uTurn.y,p.y,-p.x*uTurn.y+p.z*uTurn.x); }\n"
            + "void main(){\n"
            + " vec3 v=normalize(uEye.xyz-vP), n=normalize(vN); vec3 key=normalize(vec3(-0.35,0.75,0.55)); vec2 kw=vec2(-0.53,0.84);\n"
            + " float nv=max(dot(n,v),0.0), fr=0.04+0.96*pow(1.0-nv,5.0);\n"
            + " vec3 c; float a=uMain.a;\n"
            + " vec3 rr=reflect(-v,n); vec3 env=wall(vP,rr,1.2); env*=env;\n"
            + " float sp=pow(max(dot(rr,key),0.0),90.0), broad=pow(max(dot(rr,key),0.0),9.0);\n"
            + " if(uKind.y>0.5){\n"        // handle and band
            + "  float df=max(dot(n,key),0.0); c=uMain.rgb*(0.10+0.55*df+0.12*max(n.y,0.0))+mix(vec3(1.0),uMain.rgb,uKind.z)*(sp*2.2+pow(broad,2.0)*0.55)+env*mix(vec3(1.0),uMain.rgb*2.0,uKind.z)*(0.35+fr);\n"
            + " } else {\n"
            + "  float r=length(vO.xz);\n"
            + "  vec3 t=unrot(refract(-v,n,0.67)); vec2 q=vO.xz+t.xz/max(-t.y,0.35)*(vO.y*0.95+0.10);\n"
            + "  float ql=length(q); if(ql>0.96) q*=(1.92-min(ql,1.9))/ql;\n"
            + "  vec3 s=pat(vO.xz*0.925), d=pat(q);\n"
            + "  float top=smoothstep(0.28,0.46,vO.y);\n"
            + "  float lead=s.r*top; float gs=mix(0.75,s.g*1.25,top);\n"
            + "  vec3 tint=mix(uMain.rgb,uSecond.rgb,s.b*top); vec3 low=mix(uMain.rgb,uSecond.rgb,d.b)*(1.0-d.r*0.75);\n"
            // Light goes in on the far side and gathers on the near one.
            + "  vec3 kl=unrot(key); float side=dot(q,normalize(kl.xz));\n"
            // The longer the way through the glass, the deeper the colour.
            + "  float way=clamp(0.55/max(-t.y,0.30),0.6,1.9)*(0.55+0.9*sqrt(max(0.0,1.0-r*r*0.92)));\n"
            + "  vec3 deep=pow(max(low,vec3(0.004)),vec3(way)), thin=pow(max(tint,vec3(0.004)),vec3(0.62));\n"
            + "  float lit=0.10+1.25*pow(smoothstep(0.95,-0.95,side),1.6)+0.95*exp(-pow((ql-0.80)*6.0,2.0))*smoothstep(0.5,-0.6,side);\n"
            + "  c=deep*(0.35+0.65*d.g)*lit*1.15+tint*(0.10+0.36*gs)+thin*0.08*pow(1.0-nv,2.0);\n"
            + "  c*=mix(0.80+0.6*smoothstep(0.30,0.02,vO.y),1.0,top);\n"
            + "  vec3 lm=vec3(0.020,0.022,0.028)+vec3(0.42,0.46,0.55)*pow(s.g,2.2)*(0.35+0.65*max(dot(n,key),0.0));\n"
            + "  c=mix(c,lm,lead);\n"
            + "  vec2 hp=vec2(dot(rr,normalize(vec3(0.84,0.0,0.53))),rr.y-0.80); float hw=max(abs(hp.x)-0.035-0.03*smoothstep(0.08,-0.08,hp.y),abs(hp.y)-0.075); float pane=(1.0-smoothstep(0.0,0.018,hw))*step(0.0,dot(rr.xz,kw))*(1.0-0.9*(1.0-smoothstep(0.004,0.012,min(abs(hp.x),abs(hp.y)))));\n"
            + "  c+=env*(fr*1.8+0.05)*(1.0-lead*0.6)+vec3(0.95,0.98,1.0)*(pane*0.60+sp*0.4+broad*0.05)*(1.0-lead*0.5);\n"
            + " }\n"
            + " c*=uAt.y<-5.0?0.0:uKind.w; c=1.0-exp(-c*1.8); gl_FragColor=vec4(sqrt(c),a); }",
            "aPos", "aNor");
        // Pictures thrown on the ice as light.
        cast = new Prog(gl,
            "uniform mat4 uVP; attribute vec3 aPos; attribute vec2 aUv; attribute vec4 aCol; varying vec2 vU; varying vec4 vC; varying vec3 vP; void main(){ vU=aUv; vC=aCol; vP=aPos; gl_Position=uVP*vec4(aPos,1.0); }",
            "varying vec2 vU; varying vec4 vC; varying vec3 vP; uniform sampler2D uTex, uNoise;\n"
            + "void main(){ vec4 t=texture2D(uTex,vU,0.4); float n=texture2D(uNoise,vP.xz*0.35).g; vec3 c=t.rgb*vC.rgb*(0.8+0.4*n); gl_FragColor=vec4(c*1.12,t.a*vC.a); }",
            "aPos", "aUv", "aCol");
        // Shapes of light and shadow lying on the ice. aPar: kind, parameter.
        decal = new Prog(gl,
            "uniform mat4 uVP; attribute vec3 aPos; attribute vec2 aUv; attribute vec4 aCol; attribute vec2 aPar; varying vec2 vU; varying vec4 vC; varying vec2 vK; varying vec2 vW; void main(){ vW=aPos.xz; vU=aUv; vC=aCol; vK=aPar; gl_Position=uVP*vec4(aPos,1.0); }",
            "varying vec2 vU; varying vec4 vC; varying vec2 vK; varying vec2 vW; uniform vec4 uTime; uniform sampler2D uNoise;\n"
            + "void main(){ float a; float k=floor(vK.x+0.5); float r=length(vU);\n"
            + " if(k<0.5){ float e=1.0-abs(vU.x); a=smoothstep(0.0,0.55,e)*(0.80+0.20*sin(6.2832*(vU.y-uTime.x))); }\n"          // running ribbon
            + " else if(k<1.5){ a=1.0-smoothstep(vK.y*0.55,vK.y,abs(r-(1.0-vK.y))); }\n"                                                          // ring
            + " else if(k<2.5){ a=pow(max(0.0,1.0-r),vK.y); }\n"                                                                                  // soft disc
            + " else if(k<3.5){ float e=1.0-abs(vU.x); a=smoothstep(0.0,vK.y,e)*smoothstep(0.0,0.08,vU.y)*smoothstep(1.0,0.92,vU.y); }\n"        // plain stroke
            + " else if(k<4.5){ float t=atan(vU.x,vU.y); float g=smoothstep(0.5,0.62,r)*smoothstep(1.0,0.88,r); a=g*smoothstep(-0.2,0.2,sin(t*vK.y+uTime.y)); }\n" // dashed ring
            + " else if(k>5.5){ float t=atan(vU.x,vU.y)*0.159155; float n=texture2D(uNoise,vec2(t*5.0,r*0.10+vW.x*0.0)).g, m=texture2D(uNoise,vec2(t*2.0+0.37,r*0.07+0.5)).r, q=texture2D(uNoise,vW*0.55).b; float e=1.04-r-0.42*(1.0-n)*m-0.12*q; a=0.14*smoothstep(1.0,0.4,r)+smoothstep(0.0,0.16,e)*(0.26+0.55*smoothstep(0.38,0.72,n)*smoothstep(0.0,0.35,r)+0.22*smoothstep(0.08,0.0,abs(e-0.07))+0.10*q); }\n"      // frost
            + " else { vec2 q=vU; float s=abs(q.x)+0.35*q.y; a=smoothstep(0.70,0.60,s)*smoothstep(-1.0,-0.9,q.y)*step(-0.9,q.y); a*=smoothstep(0.18,0.30,s+0.12); }\n"
            + " gl_FragColor=vec4(vC.rgb,vC.a*a); }",
            "aPos", "aUv", "aCol", "aPar");
        ui = new Prog(gl,
            "uniform vec4 uScr; attribute vec2 aPos; attribute vec2 aUv; attribute vec4 aCol; attribute vec4 aPar; varying vec2 vU; varying vec4 vC; varying vec4 vK; varying vec2 vS;\n"
            + "void main(){ vU=aUv; vC=aCol; vK=aPar; vS=aPos; gl_Position=vec4(aPos.x*uScr.x-1.0,1.0-aPos.y*uScr.y,0.0,1.0); }",
            "varying vec2 vU; varying vec4 vC; varying vec4 vK; varying vec2 vS; uniform sampler2D uTex, uNoise;\n"
            + "float arch(vec2 p, vec2 b){ float r=b.x*1.45; float y=p.y+b.y-r*0.72; if(y<0.0){ vec2 q=vec2(abs(p.x)+r-b.x,y); return length(q)-r; } return max(abs(p.x)-b.x,p.y-b.y); }\n"
            + "void main(){ float k=vK.w;\n"
            + " if(k<-0.5&&k>-1.5){ float d=texture2D(uTex,vU).a; float e=vK.x; float a=smoothstep(0.5-vK.y-e,0.5-vK.y+e,d); gl_FragColor=vec4(vC.rgb,vC.a*a); return; }\n"     // letters
            + " if(k>1008.5&&k<1009.5){ vec4 t=texture2D(uTex,vU); vec3 c=t.rgb; float g=dot(c,vec3(0.3,0.55,0.15)); c=mix(vec3(g)*vec3(0.30,0.36,0.50),c,vK.x)*mix(0.55,1.0,vK.x); gl_FragColor=vec4(c*vC.rgb,t.a*vC.a); return; }\n" // picture, vK.x = how lit
            // The top of a stone, for small pictures of it: the colour is the glass, vK.xyz the second glass.
            + " if(k>1009.5&&k<1010.5){ vec3 t=texture2D(uTex,vU).rgb; vec3 c=mix(vC.rgb,vK.xyz,t.b); c=c*c*(0.25+0.95*t.g); c=mix(c,vec3(0.03)+vec3(0.35,0.38,0.45)*t.g*t.g,t.r); gl_FragColor=vec4(sqrt(c),vC.a); return; }\n"
            // Panes: 20 round, 21 pointed arch, 22 straight. vU is the place in points from the middle, vK.xy half sizes, vK.z how lit.
            + " if(k>1019.5){ float d; if(k<1020.5) d=length(vU)-vK.x; else if(k<1021.5) d=arch(vU,vK.xy); else { vec2 q=abs(vU)-vK.xy; d=max(q.x,q.y); }\n"
            + "  float a=1.0-smoothstep(-0.4,0.4,d); vec4 n=texture2D(uNoise,vS*0.0040+vK.xy*0.013); float st=(n.r-0.5)*0.55+(n.g-0.5)*0.25;\n"
            + "  float lead=2.6; float t=(-d-lead*0.5)/(lead*0.5); float in_=smoothstep(lead-0.4,lead+0.4,-d);\n"
            + "  float up=clamp(0.62-0.5*vU.y/max(vK.y,1.0),0.2,1.2); vec3 b=vC.rgb*vC.rgb; vec3 g=pow(b,vec3(1.0+st*0.6))*(0.75+0.55*up+st)*(1.0-0.40*exp((d+lead)*0.35));\n"
            + "  g+=(b+0.08)*0.6*exp(-pow((-d-lead*1.7)*1.1,2.0))*smoothstep(0.0,0.7,vU.y/max(vK.y,1.0)); g*=mix(0.13,1.0,vK.z); g=mix(g,vec3(dot(g,vec3(0.33)))*vec3(0.7,0.85,1.2),0.45*(1.0-vK.z));\n"
            + "  float nn=sqrt(max(0.0,1.0-t*t)); vec3 m=vec3(0.020,0.023,0.03)+vec3(0.18,0.20,0.25)*pow(nn,3.0)*(0.35+0.65*clamp(-vU.y/max(vK.y,1.0),0.0,1.0))*(0.7+n.b*0.6);\n"
            + "  gl_FragColor=vec4(sqrt(mix(m,g,in_)),a*vC.a); return; }\n"
            + " float d; if(vK.x<0.0) d=abs(length(vU)+vK.x+vK.y*0.5)-vK.y*0.5; else { vec2 q=abs(vU)-vK.xy+vK.z; d=length(max(q,0.0))+min(max(q.x,q.y),0.0)-vK.z; }\n"
            + " gl_FragColor=vec4(vC.rgb,vC.a*(1.0-smoothstep(-k,k,d))); }",
            "aPos", "aUv", "aCol", "aPar");
    }
}
