package wire.gfx;

/** Draws the scene: a plaster wall, a wooden shelf, things made of wire, and the shadows they throw on both. */
public final class Stage {
    private static final String HEAD = "precision highp float;\n";
    /** Light shared by everything: the lamp, how it falls off, and the colours of light and shade (already linear). */
    private static final String LIGHT = "uniform vec4 u_lamp; uniform vec4 u_glow; uniform vec4 u_dim; uniform vec4 u_pool;\n"
        + "vec3 tone(vec3 c){ c=c*(1.0+c*0.12)/(1.0+c*0.42); return pow(c,vec3(0.4545)); }\n"
        + "float pool(vec3 p){ vec2 d=(p.xy-u_pool.xy)*vec2(0.62,1.0); return mix(1.0,exp(-dot(d,d)*u_pool.w),u_pool.z); }\n";
    private static final String WIRE_V = HEAD + "attribute vec3 a_pos; attribute vec3 a_nor; attribute vec4 a_col; attribute vec2 a_run; uniform mat4 u_mvp; uniform vec4 u_move; varying vec3 v_pos; varying vec3 v_nor; varying vec4 v_col; varying vec2 v_run;\n"
        + "void main(){ vec3 p=a_pos*u_move.w+u_move.xyz; v_pos=p; v_nor=a_nor; v_col=a_col; v_run=a_run; gl_Position=u_mvp*vec4(p,1.0); }";
    private static final String WIRE_F = HEAD + LIGHT + "uniform vec4 u_eye; uniform vec4 u_wall; uniform vec4 u_wood; varying vec3 v_pos; varying vec3 v_nor; varying vec4 v_col; varying vec2 v_run;\n"
        + "float h(float p){ return fract(sin(mod(p,997.0)*12.9898)*4375.85); }\n"
        + "float wave(float p){ float i=floor(p),f=p-i; f=f*f*(3.0-2.0*f); return mix(h(i),h(i+1.0),f); }\n"
        + "void main(){ vec3 n=normalize(v_nor); vec3 e=normalize(u_eye.xyz-v_pos); vec3 l=normalize(u_lamp.xyz-v_pos); float g=min(v_col.a,0.95); float hot=clamp(v_col.a-1.0,0.0,1.0);\n"
        // Worked by hand: dull and bright lengths, streaks along it, and nips from the pliers where bare metal shows.
        + " float along=wave(v_run.x*0.45); float dull=0.66+0.42*wave(v_run.x*0.17+40.0)+0.10*sin(v_run.y*4.0+along*5.0); float cell=floor(v_run.x/13.0); float at=v_run.x/13.0-cell; float nip=step(0.52,h(cell+3.0))*smoothstep(0.10,0.02,abs(at-0.2-0.6*h(cell)))*smoothstep(-0.1,0.9,sin(v_run.y+6.28*h(cell+9.0)))*smoothstep(0.35,0.6,g)*step(g,0.92); vec3 base=mix(v_col.rgb,v_col.rgb*0.55+vec3(0.13,0.12,0.105),nip*0.8);\n"
        + " vec3 r=reflect(-e,n); float up=r.y*0.5+0.5; vec3 room=mix(u_wood.rgb*0.45,u_wall.rgb*0.75,smoothstep(0.35,0.62,up)); room=mix(room,u_glow.rgb*0.95,smoothstep(0.80,0.97,dot(r,normalize(l+vec3(0.0,0.35,0.0)))));\n"
        + " float p=pool(v_pos); float d=max(dot(n,l),0.0); float f=pow(1.0-max(dot(n,e),0.0),4.0); vec3 hv=normalize(l+e); float nh=max(dot(n,hv),0.0); float s=pow(nh,38.0)*(0.25+1.25*along*along)+pow(nh,160.0)*2.2*along+nip*pow(nh,8.0)*0.35;\n"
        + " vec3 amb=mix(u_wood.rgb,u_wall.rgb,n.y*0.4+0.6)*0.55*u_glow.a*(0.4+0.6*p); vec3 c=base*(amb+u_glow.rgb*d*1.05*p)*dull; c+=(room*(0.10+0.55*f)*g*dull+u_glow.rgb*s*1.3*g)*p; gl_FragColor=vec4(mix(tone(c),vec3(1.0,0.60,0.02)*(0.72+0.38*max(dot(n,e),0.0)),hot),1.0); }";
    private static final String FLAT_V = HEAD + "attribute vec3 a_pos; attribute vec3 a_nor; uniform mat4 u_mvp; uniform vec4 u_move; uniform vec4 u_fat; void main(){ gl_Position=u_mvp*vec4(a_pos*u_move.w+u_move.xyz+a_nor*u_fat.x,1.0); gl_Position.z=0.0; }";
    private static final String FLAT_F = HEAD + "uniform vec4 u_col; void main(){ gl_FragColor=u_col; }";
    private static final String WALL_V = HEAD + "attribute vec3 a_pos; uniform mat4 u_mvp; varying vec3 v_pos; void main(){ v_pos=a_pos; gl_Position=u_mvp*vec4(a_pos,1.0); }";
    private static final String WALL_F = HEAD + LIGHT + "uniform vec4 u_wall; uniform vec4 u_shelf; uniform vec4 u_map; uniform vec4 u_win; uniform sampler2D u_tex; uniform sampler2D u_rel; uniform sampler2D u_sha; varying vec3 v_pos;\n"
        + "float sh(vec2 q){ return texture2D(u_sha,q).r; }\n"
        + "void main(){ vec2 uv=v_pos.xy/2.9; vec3 a=texture2D(u_tex,uv).rgb; a=a*a*1.45; vec3 n=texture2D(u_rel,uv).rgb*2.0-1.0; n=normalize(vec3(n.xy*1.25,n.z)); vec3 l=u_lamp.xyz-v_pos; float d2=dot(l,l); l/=sqrt(d2);\n"
        // The lamp is raked low across the wall so the trowel marks show.
        + " vec3 k=normalize(vec3(l.xy*1.5,l.z)); float lit=max(dot(n,k),0.0)/max(k.z,0.2)*0.80; float fall=u_lamp.w/d2; lit*=0.35+0.65*fall;\n"
        + " vec2 q=(v_pos.xy-u_map.xy)*u_map.zw+0.5; float o=0.0022; float s=(sh(q)*2.0+sh(q+vec2(o,o*0.6))+sh(q+vec2(-o,o*1.4))+sh(q+vec2(o*0.4,-o*1.9))+sh(q+vec2(-o*0.9,-o*0.8))+sh(q+vec2(o*1.7,-o*0.5))+sh(q+vec2(-o*0.3,o*2.2)))/8.0;\n"
        // What the shelf itself hides from the lamp.
        + " float y=v_pos.y-v_pos.x*u_shelf.w; float t=max(-y,0.0)/(u_lamp.y-y); vec2 z=mix(v_pos.xz,u_lamp.xz,t); float w=0.012+0.10*t; float under=smoothstep(0.0,0.02,-y)*smoothstep(u_shelf.z+w,u_shelf.z-w,z.y)*smoothstep(u_shelf.x-w,u_shelf.x+w,z.x)*smoothstep(u_shelf.y+w,u_shelf.y-w,z.x);\n"
        + " s=max(s,under*0.96);\n"
        + " vec2 g=vec2(v_pos.x-u_win.x+(v_pos.y-u_win.y)*0.42,v_pos.y-u_win.y+(v_pos.x-u_win.x)*0.10); vec2 c=abs(g)/vec2(1.05,0.95); float e=0.05; vec2 b=smoothstep(vec2(1.0+e),vec2(1.0-e),c); vec2 m=abs(fract(g/vec2(0.70,0.633)+0.5)-0.5); m=smoothstep(vec2(0.035),vec2(0.085),abs(m-vec2(0.0))); float pane=b.x*b.y*m.x*m.y; float sun=u_win.z*pane;\n"
        + " float p=pool(v_pos); float base=mix(1.0,0.80,step(0.001,u_win.z)); vec3 light=u_glow.rgb*lit*(base+sun)*(1.0-s)*p; float corner=1.0-0.30*exp(-abs(y)*9.0);\n"
        + " vec3 col=a*u_wall.rgb*(light*1.02+u_dim.rgb*u_dim.a*corner*(0.55+0.45*p)*(1.0-0.25*s)); gl_FragColor=vec4(tone(col),1.0); }";
    private static final String WOOD_V = HEAD + "attribute vec3 a_pos; attribute vec3 a_nor; attribute vec2 a_uv; uniform mat4 u_mvp; varying vec3 v_pos; varying vec3 v_nor; varying vec2 v_uv; void main(){ v_pos=a_pos; v_nor=a_nor; v_uv=a_uv; gl_Position=u_mvp*vec4(a_pos,1.0); }";
    private static final String WOOD_F = HEAD + LIGHT + "uniform vec4 u_wall; uniform vec4 u_wood; uniform vec4 u_eye; uniform vec4 u_map; uniform sampler2D u_tex; uniform sampler2D u_rel; uniform sampler2D u_sha; varying vec3 v_pos; varying vec3 v_nor; varying vec2 v_uv;\n"
        + "float sh(vec2 q){ return texture2D(u_sha,q).r; }\n"
        + "void main(){ vec3 a=texture2D(u_tex,v_uv).rgb; a=a*a*2.7; float worn=smoothstep(0.12,0.40,v_nor.y*v_nor.z); a=mix(a,a*1.15+vec3(0.16,0.15,0.13),worn); vec3 r=texture2D(u_rel,v_uv).rgb*2.0-1.0; vec3 n=normalize(v_nor); float top=step(0.7,n.y); n=normalize(n+(top>0.5?vec3(r.x,0.0,-r.y):vec3(r.x,r.y,0.0))*0.55); vec3 l=u_lamp.xyz-v_pos; float d2=dot(l,l); l/=sqrt(d2); vec3 e=normalize(u_eye.xyz-v_pos);\n"
        + " vec2 q=(v_pos.xz-u_map.xy)*u_map.zw+0.5; vec2 o=vec2(0.0011,0.005); float s=(sh(q)*2.0+sh(q+o)+sh(q-o)+sh(q+vec2(o.x,-o.y))+sh(q+vec2(-o.x,o.y))+sh(q+vec2(o.x*1.8,0.0))+sh(q-vec2(o.x*1.8,0.0)))/8.0*top;\n"
        + " float p=pool(v_pos); float d=max(dot(n,l),0.0)*(0.35+0.65*u_lamp.w/d2); float g=pow(max(dot(n,normalize(l+e)),0.0),22.0)*0.20+pow(1.0-max(dot(n,e),0.0),4.0)*0.18*top; float c=mix(1.0,0.45+0.55*smoothstep(0.0,0.30,v_pos.z),top);\n"
        + " vec3 col=a*u_wood.rgb*(u_glow.rgb*d*1.12*(1.0-s)*p+u_dim.rgb*u_dim.a*0.95*c*(0.55+0.45*p)*(1.0-0.3*s)); col+=(u_glow.rgb*g*(1.0-s*0.8)*p)*a*0.9; gl_FragColor=vec4(tone(col),1.0); }";

    public static final float DEEP = 1.0f, THICK = 0.13f;
    public Gl gl; public int w = 1, h = 1; public final Letters letters, print;
    /** Everything that moves is bent anew into this each frame. */
    public final Wire live = new Wire();
    /** Lies on top of everything, without a shadow. */
    public final Wire over = new Wire();
    /** Hangs on the wall or from above, and stays level when the shelf rocks. */
    public final Wire hang = new Wire();
    /** Only its shadow is seen. */
    public final Wire ghost = new Wire();
    public Place place = Place.ALL[0]; private float[] wall = new float[4], wood = new float[4], glow = new float[4], dim = new float[4]; public final float[] lamp = new float[4];
    /** The camera: what it looks at, from how far, and how much is seen across. */
    public float cx = 0, cy = 1.02f, wide = 6.2f, eyeUp = 1.75f, back = 9.5f;
    /** The lamp's own swing, and how tight its pool of light is. */
    public float winX = 0, eyeX = 0, lampX = 0, pool = 0, poolX = 0, poolY = 1;
    /** Draws the shade under the shelf out to both sides, for something to be read there: 0 to 1. */ public float shade = 0; public float left = -3.4f, right = 3.4f; /** Height of the shelf's ends when it rocks: rise per metre. */ public float tilt = 0;
    private int pw, pf, pl, po; private int[][] u = new int[4][]; private int boardN; private int plaster, relief, oak, grain, sWall, sShelf, fWall, fShelf, wallB, woodB; private float builtL = 99, builtR = 99;
    private final float[] turn = new float[16], tipped = new float[16], sm2 = new float[16], mvp = new float[16], proj = new float[16], view = new float[16], sm = new float[16]; private final Files files; private float ex, ey, ez, pitch, tanV;
    private static final String[] NAMES = {"u_mvp", "u_move", "u_lamp", "u_glow", "u_dim", "u_pool", "u_eye", "u_wall", "u_wood", "u_fat", "u_col", "u_shelf", "u_map", "u_win", "u_tex", "u_rel", "u_sha"};
    private static final int MVP = 0, MOVE = 1, LAMP = 2, GLOW = 3, DIM = 4, POOL = 5, EYE = 6, WALL = 7, WOOD = 8, FAT = 9, COL = 10, SHELF = 11, MAP = 12, WIN = 13, TEX = 14, REL = 15, SHA = 16;
    private final java.util.ArrayList<Wire> still = new java.util.ArrayList<Wire>(); private final java.util.ArrayList<float[]> moves = new java.util.ArrayList<float[]>();

    public Stage(Files f) { files = f; letters = new Letters(f, false); print = new Letters(f, true); place(0); }
    private int tex(String n, boolean repeat) { Pic p = files.picture(n); return gl.texture(p.w, p.h, p.rgba, repeat); }
    public void created(Gl g) {
        gl = g; String[] a3 = {"a_pos", "a_nor", "a_col", "a_run"};
        pw = gl.program(WIRE_V, WIRE_F, a3); pf = gl.program(FLAT_V, FLAT_F, a3); pl = gl.program(WALL_V, WALL_F, new String[]{"a_pos"}); po = gl.program(WOOD_V, WOOD_F, new String[]{"a_pos", "a_nor", "a_uv"});
        int[] ps = {pw, pf, pl, po}; for (int i = 0; i < 4; i++) { u[i] = new int[NAMES.length]; for (int k = 0; k < NAMES.length; k++) u[i][k] = gl.uniform(ps[i], NAMES[k]); }
        plaster = tex("plaster.jpg", true); relief = tex("plaster_n.jpg", true); oak = tex("wood.jpg", true); grain = tex("wood_n.jpg", true);
        int[] t = gl.target(2048, 1024, true); fWall = t[0]; sWall = t[1]; t = gl.target(2048, 512, true); fShelf = t[0]; sShelf = t[1];
        for (Wire x : new Wire[]{live, over, hang, ghost}) x.vb = x.ib = -1; builtL = 99; wallB = -1; woodB = -1; for (Wire x : made) x.vb = -1;
    }
    private final java.util.HashSet<Wire> made = new java.util.HashSet<Wire>();
    /** Sets the room; a part between 0 and 1 is on the way from one to the next. */
    public void place(float at) {
        int i = Math.max(0, Math.min(5, (int) at)), j = Math.min(5, i + 1); float t = at - i; Place a = Place.ALL[i], b = Place.ALL[j]; place = a; t = Math.max(0, Math.min(1, t)); float[] c = new float[4];
        lin(a.wall, wall); lin(b.wall, c); blend(wall, c, t); lin(a.wood, wood); lin(b.wood, c); blend(wood, c, t); lin(a.light, glow); lin(b.light, c); blend(glow, c, t); lin(a.shade, dim); lin(b.shade, c); blend(dim, c, t);
        float br = a.bright + (b.bright - a.bright) * t, dm = a.dim + (b.dim - a.dim) * t; for (int k = 0; k < 3; k++) glow[k] *= br * 1.28f; glow[3] = dm * 1.6f; dim[3] = dm * 1.5f;
        spot[0] = a.lx + (b.lx - a.lx) * t; spot[1] = a.ly + (b.ly - a.ly) * t; spot[2] = a.lz + (b.lz - a.lz) * t; win[0] = t < 0.5f ? a.wx : b.wx; win[1] = t < 0.5f ? a.wy : b.wy; win[2] = (t < 0.5f ? a.ws : b.ws) * Math.abs(1 - 2 * t);
    }
    private final float[] spot = new float[3], win = new float[3];
    private static void blend(float[] a, float[] b, float t) { for (int i = 0; i < 3; i++) a[i] += (b[i] - a[i]) * t; }
    private static void lin(int c, float[] o) { o[0] = Wire.lin(c >> 16); o[1] = Wire.lin(c >> 8); o[2] = Wire.lin(c); o[3] = 1; }
    public void size(int w, int h) { this.w = w; this.h = h; }
    public float tall() { return wide * h / w; }
    /** Where a point in the scene is on the screen, in pixels from the top left. */
    public float[] see(float x, float y, float z) { float[] m = mvp; float cw = m[3] * x + m[7] * y + m[11] * z + m[15]; return new float[]{(1 + (m[0] * x + m[4] * y + m[8] * z + m[12]) / cw) * w / 2, (1 - (m[1] * x + m[5] * y + m[9] * z + m[13]) / cw) * h / 2}; }
    /** The place on a plane of depth z that lies under a pixel. */
    public float[] under(float px, float py, float z) { float nx = (px * 2 / w - 1) * tanV * w / h, ny = (1 - py * 2 / h) * tanV, cp = (float) Math.cos(pitch), sp = (float) Math.sin(pitch), dy = ny * cp + sp, dz = -cp + ny * sp, t = (z - ez) / dz; return new float[]{ex + nx * t, ey + dy * t}; }

    /** Starts a frame. */
    public void begin() {
        live.clear(); over.clear(); hang.clear(); ghost.clear(); still.clear(); moves.clear();
        ex = cx; ey = cy + eyeUp; ez = back + 0.5f; pitch = -(float) Math.atan2(eyeUp, back); tanV = wide * h / w / 2 / (float) Math.hypot(back, eyeUp); M4.perspective(proj, tanV, w / (float) h, 1, 40); M4.view(view, ex, ey, ez, 0, pitch); M4.mul(mvp, proj, view);
        lamp[0] = spot[0] + lampX + cx * 0.6f + eyeX; lamp[1] = spot[1]; lamp[2] = spot[2]; lamp[3] = spot[2] * spot[2] * 1.55f;
    }
    /** Adds something that keeps its shape, at a place and size. */
    public void add(Wire s, float x, float y, float z, float size) { still.add(s); moves.add(new float[]{x, y, z, size}); }

    private void load(Wire s, boolean moving) { if (s.vb < 0) { s.vb = gl.buffer(s.v, Math.max(1, s.verts) * Wire.F, moving); s.ib = gl.places(s.n, Math.max(1, s.count), moving); if (!moving) made.add(s); } else if (moving) { gl.update(s.vb, s.v, Math.max(1, s.verts) * Wire.F); gl.updatePlaces(s.ib, s.n, Math.max(1, s.count)); } s.drawn = s.count; }
    /** Forgets something that is never drawn again. */
    public void drop(Wire s) { if (s != null && s.vb >= 0) { gl.delete(s.vb); gl.delete(s.ib); s.vb = -1; made.remove(s); } }
    private void draw(Wire s, int move, float[] m) { if (s.drawn == 0) return; gl.set4(move, m[0], m[1], m[2], m[3]); gl.bind(s.vb, Wire.SIZES); gl.drawPlaces(s.ib, s.drawn); }
    private static final float[] HERE = {0, 0, 0, 1};

    private void shadows(float mx, float hx, float my, float hy, boolean onWall) {
        java.util.Arrays.fill(sm, 0); float lx = lamp[0], ly = lamp[1], lz = lamp[2];
        // The lamp's rays, carried on to the wall (z = 0) or to the board (y = 0), then mapped onto the picture.
        if (onWall) { row(0, lz, 0, -lx, 0, mx, hx, 0, 0, -1, lz); row(1, 0, lz, -ly, 0, my, hy, 0, 0, -1, lz); sm[3] = 0; sm[7] = 0; sm[11] = -1; sm[15] = lz; }
        else { row(0, ly, -lx, 0, 0, mx, hx, 0, -1, 0, ly); row(1, 0, -lz, ly, 0, my, hy, 0, -1, 0, ly); sm[3] = 0; sm[7] = -1; sm[11] = 0; sm[15] = ly; }
        gl.into(onWall ? fWall : fShelf); gl.viewport(0, 0, 2048, onWall ? 1024 : 512); gl.clear(0, 0, 0, 1); gl.use(pf); gl.depth(false, false); gl.cull(false); gl.blend(Gl.BLEND_OFF); M4.mul(sm2, sm, turn); gl.setMatrix(u[1][MVP], onWall ? sm2 : sm); gl.set4(u[1][COL], 1, 1, 1, 1); gl.set4(u[1][FAT], 0.0015f, 0, 0, 0);
        draw(live, u[1][MOVE], HERE); draw(ghost, u[1][MOVE], HERE); gl.setMatrix(u[1][MVP], sm); draw(hang, u[1][MOVE], HERE); for (int i = 0; i < still.size(); i++) draw(still.get(i), u[1][MOVE], moves.get(i));
    }
    private void row(int r, float a, float b, float c, float d, float mid, float half, float wa, float wb, float wc, float wd) { sm[r] = (a - mid * wa) / half; sm[4 + r] = (b - mid * wb) / half; sm[8 + r] = (c - mid * wc) / half; sm[12 + r] = (d - mid * wd) / half; }

    private void light(int[] n) { gl.set4(n[LAMP], lamp[0], lamp[1], lamp[2], lamp[3]); gl.set4v(n[GLOW], 1, glow); gl.set4v(n[DIM], 1, dim); gl.set4(n[POOL], poolX, poolY, pool, 0.55f); gl.setMatrix(n[MVP], mvp); gl.set4v(n[WALL], 1, wall); gl.set4v(n[WOOD], 1, wood); gl.set4(n[EYE], ex, ey, ez, 1); }

    /** Draws all that was laid out since begin. */
    public void end() {
        load(live, true); load(over, true); load(hang, true); load(ghost, true); float ct = (float) Math.cos(tilt), st = (float) Math.sin(tilt); java.util.Arrays.fill(turn, 0); turn[0] = ct; turn[1] = st; turn[4] = -st; turn[5] = ct; turn[10] = turn[15] = 1; M4.mul(tipped, mvp, turn); for (Wire s : still) if (s.vb < 0) load(s, false);
        float mx = cx, hx = Math.max(4.1f, wide * 0.62f), my = 1.0f, hy = hx / 2; shadows(mx, hx, my, hy, true); float bz = DEEP / 2; shadows(mx, hx, bz, 0.62f, false);
        gl.into(-1); gl.viewport(w, h); gl.clear(0.3f, 0.3f, 0.3f); gl.depth(true, true); gl.blend(Gl.BLEND_OFF); gl.cull(false);
        if (wallB < 0) { float s = 40, y0 = -14, y1 = 14; wallB = gl.buffer(new float[]{-s, y0, 0, s, y0, 0, s, y1, 0, -s, y0, 0, s, y1, 0, -s, y1, 0}, 18, false); }
        if (left != builtL || right != builtR) board();
        gl.use(pl); int[] n = u[2]; light(n); gl.set4(n[SHELF], left - 0.25f - 9 * shade, right + 0.25f + 9 * shade, DEEP + 9 * shade, tilt); gl.set4(n[MAP], mx, my, 0.5f / hx, 0.5f / hy); gl.set4(n[WIN], win[0] + winX, win[1], win[2], 0);
        gl.bindTexture(0, plaster); gl.bindTexture(1, relief); gl.bindTexture(2, sWall); gl.sampler(n[TEX], 0); gl.sampler(n[REL], 1); gl.sampler(n[SHA], 2); gl.bind(wallB, new int[]{3}); gl.drawTriangles(0, 6);
        gl.use(po); n = u[3]; light(n); gl.setMatrix(n[MVP], tipped); gl.set4(n[MAP], mx, bz, 0.5f / hx, 0.5f / 0.62f); gl.bindTexture(0, oak); gl.bindTexture(1, grain); gl.bindTexture(2, sShelf); gl.sampler(n[TEX], 0); gl.sampler(n[REL], 1); gl.sampler(n[SHA], 2); gl.bind(woodB, new int[]{3, 3, 2}); gl.drawTriangles(0, boardN);
        gl.use(pw); n = u[0]; light(n); gl.setMatrix(n[MVP], tipped); draw(live, n[MOVE], HERE); gl.setMatrix(n[MVP], mvp); draw(hang, n[MOVE], HERE); for (int i = 0; i < still.size(); i++) draw(still.get(i), n[MOVE], moves.get(i));
        if (over.count > 0) { gl.depth(false, false); gl.depth(true, true); draw(over, n[MOVE], HERE); }
    }
    private void board() {
        builtL = left; builtR = right; float a = left - 0.25f, b = right + 0.25f, d = DEEP, t = -THICK, k = 1 / 4.2f; int n = Math.max(2, Math.round((b - a) / 0.035f)); float[] o = new float[(12 + n * 24) * 8]; int i = 0; boardN = 12 + n * 24;
        // The edge to the front has been knocked and rubbed for years: its corner is worn off, more in some places, with a chip here and there.
        float[] cut = new float[n + 1], low = new float[n + 1]; for (int q = 0; q <= n; q++) { float x = a + (b - a) * q / n; cut[q] = 0.011f + 0.005f * (float) Math.sin(x * 5.3) + 0.004f * (float) Math.sin(x * 17.1 + 1) + (float) Math.max(0, Math.sin(x * 2.9 + 2) * Math.sin(x * 11.7) - 0.80) * 0.13f; low[q] = t + 0.0015f * (float) Math.sin(x * 9.1) + 0.0015f * (float) Math.sin(x * 23.7) + (float) Math.max(0, Math.sin(x * 3.7) * Math.sin(x * 13.3) - 0.90) * 0.08f; }
        for (int q = 0; q < n; q++) { float x0 = a + (b - a) * q / n, x1 = a + (b - a) * (q + 1) / n, c0 = cut[q], c1 = cut[q + 1], g = (c1 - c0) / (x1 - x0) * 0.5f;
            i = quad(o, i, x0, 0, d - c0, x1, 0, d - c1, x1, 0, 0, x0, 0, 0, 0, 1, 0, x0 * k, 0.49f, x1 * k, 0.01f); i = quad(o, i, x0, -c0, d, x1, -c1, d, x1, 0, d - c1, x0, 0, d - c0, g, 0.7f, 0.7f, x0 * k, 0.47f, x1 * k, 0.45f);
            i = quad(o, i, x0, low[q], d, x1, low[q + 1], d, x1, -c1, d, x0, -c0, d, 0, 0, 1, x0 * k + 0.3f, 0.62f, x1 * k + 0.3f, 0.52f); i = quad(o, i, x0, low[q], d - 0.05f, x1, low[q + 1], d - 0.05f, x1, low[q + 1], d, x0, low[q], d, 0, -1, 0, x0 * k, 0.62f, x1 * k, 0.60f); }
        i = quad(o, i, a, t, 0, a, t, d, a, 0, d, a, 0, 0, -1, 0, 0, 0.1f, 0.62f, 0.13f, 0.52f); quad(o, i, b, t, d, b, t, 0, b, 0, 0, b, 0, d, 1, 0, 0, 0.1f, 0.62f, 0.13f, 0.52f);
        if (woodB >= 0) gl.delete(woodB); woodB = gl.buffer(o, o.length, false);
    }
    private static int quad(float[] o, int i, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, float nx, float ny, float nz, float u0, float v0, float u1, float v1) {
        float[][] p = {{ax, ay, az, u0, v0}, {bx, by, bz, u1, v0}, {cx, cy, cz, u1, v1}, {ax, ay, az, u0, v0}, {cx, cy, cz, u1, v1}, {dx, dy, dz, u0, v1}};
        for (float[] q : p) { o[i++] = q[0]; o[i++] = q[1]; o[i++] = q[2]; o[i++] = nx; o[i++] = ny; o[i++] = nz; o[i++] = q[3]; o[i++] = q[4]; } return i;
    }
}
