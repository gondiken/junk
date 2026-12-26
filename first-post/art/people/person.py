"""Builds one body type with clothes, shoes and hair styles."""
import sys, os, math; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from mh import *
import bpy, bmesh
from mathutils import Vector, Matrix
from mathutils.bvhtree import BVHTree
B='PELVIS SPINE CHEST NECK HEAD CLAV UARM FARM HAND THIGH SHIN FOOT TOE CLAV2 UARM2 FARM2 HAND2 THIGH2 SHIN2 FOOT2 TOE2'.split()
BI={b:i for i,b in enumerate(B)}
def bonemap(n):
    s='2' if n.endswith('.L') else ''; q=n.split('.')[0]
    if q in('root','spine05','pelvis'): return 'PELVIS'
    if q in('spine04','spine03'): return 'SPINE'
    if q in('spine02','spine01','breast'): return 'CHEST'
    if q in('clavicle','shoulder01'): return 'CLAV'+s
    if q.startswith('upperarm'): return 'UARM'+s
    if q=='lowerarm01': return 'FARM'+s
    if q=='lowerarm02': return 'FARM'+s
    if q=='wrist' or q.startswith('metacarpal') or q.startswith('finger'): return 'HAND'+s
    if q.startswith('neck'): return 'NECK'
    if q.startswith('upperleg'): return 'THIGH'+s
    if q.startswith('lowerleg'): return 'SHIN'+s
    if q=='foot': return 'FOOT'+s
    if q.startswith('toe'): return 'TOE'+s
    return 'HEAD'
W=np.zeros((N,len(B))); WF={}
for b,l in weights.items():
    for v,w in l:
        W[v,BI[bonemap(b)]]+=w
        if b.startswith('finger') or b.startswith('metacarpal') or b.startswith('wrist'): WF.setdefault(b,{})[v]=w
W/=np.maximum(W.sum(1,keepdims=True),1e-6)
Wraw={}
for b,l in weights.items():
    a=np.zeros(N)
    for v,w in l: a[v]=w
    Wraw[b]=a

def rot(p,c,axis,ang):
    a=axis/np.linalg.norm(axis); q=p-c; C,S=math.cos(ang),math.sin(ang)
    return c+q*C+np.cross(a,q)*S+np.outer(q@a,a)*(1-C)

def body(sex):
    d=macro(sex,muscle=.68 if sex=='male' else .66,weight=.36 if sex=='male' else .34,height=.55,prop=.95)
    E='expression/units/caucasian/'
    add=[('eyes/%s-eye-scale-incr',.95 if sex=='male' else 1.05),('eyes/%s-eye-height2-incr',.35),('eyes/%s-eye-bag-decr',.6)]
    for t,w in add:
        for s in 'lr': d+=w*T(t%s)
    d+=.20*T(E+'mouth-corner-puller')+.12*T(E+'eyebrows-left-up')+.12*T(E+'eyebrows-right-up')+.40*T(E+'mouth-compression')
    if sex=='female': d+=.35*T('head/head-oval')+.35*T('mouth/mouth-upperlip-volume-incr')+.35*T('mouth/mouth-lowerlip-volume-incr')+.3*T('nose/nose-scale-horiz-decr')+.25*T('chin/chin-triangle')
    else: d+=.30*T('chin/chin-width-incr')+.25*T('chin/chin-prominent-incr')+.25*T('head/head-square')
    return d
FACES=[('african',lambda s:T('macrodetails/african-%s-young'%s)-(T('macrodetails/caucasian-%s-young'%s)+T('macrodetails/asian-%s-young'%s)+T('macrodetails/african-%s-young'%s))/3),
 ('asian',lambda s:T('macrodetails/asian-%s-young'%s)-(T('macrodetails/caucasian-%s-young'%s)+T('macrodetails/asian-%s-young'%s)+T('macrodetails/african-%s-young'%s))/3),
 ('caucasian',lambda s:T('macrodetails/caucasian-%s-young'%s)-(T('macrodetails/caucasian-%s-young'%s)+T('macrodetails/asian-%s-young'%s)+T('macrodetails/african-%s-young'%s))/3),
 ('noselong',lambda s:.8*T('nose/nose-scale-vert-incr')+.6*T('nose/nose-hump-incr')),
 ('nosesmall',lambda s:.7*T('nose/nose-scale-vert-decr')+.6*T('nose/nose-curve-concave')),
 ('jaw',lambda s:.9*T('chin/chin-width-incr')+.6*T('head/head-square')),
 ('narrow',lambda s:.8*T('chin/chin-triangle')+.8*T('head/head-oval')),
 ('round',lambda s:.8*T('head/head-round')+.5*T('cheek/l-cheek-volume-incr')+.5*T('cheek/r-cheek-volume-incr')),
 ('cheek',lambda s:.9*T('cheek/l-cheek-bones-incr')+.9*T('cheek/r-cheek-bones-incr')),
 ('mouth',lambda s:.7*T('mouth/mouth-scale-horiz-incr')+.5*T('mouth/mouth-lowerlip-volume-incr')),
 ('brow',lambda s:.9*T('eyebrows/eyebrows-trans-down')+.6*T('forehead/forehead-nubian-incr')) ]
U='expression/units/caucasian/'
def both(n,k): return k*(T(U+n%'left')+T(U+n%'right'))
# What a face can do, on top of whose it is.
MOODS=[('blink',lambda s:both('eye-%s-closure',1.)),
 ('smile',lambda s:.85*T(U+'mouth-corner-puller')+.25*T(U+'mouth-upward-retraction')+both('eye-%s-slit',.25)+both('eyebrows-%s-up',.2)),
 ('cheer',lambda s:.20*T(U+'mouth-open')+.80*T(U+'mouth-corner-puller')+.30*T(U+'mouth-retraction')+.25*T(U+'mouth-upward-retraction')+both('eye-%s-slit',.35)+both('eyebrows-%s-up',.55)),
 ('sad',lambda s:.65*T(U+'mouth-depression')+both('eyebrows-%s-inner-up',.9)+both('eye-%s-closure',.22)),
 ('effort',lambda s:.45*T(U+'mouth-compression')+.25*T(U+'mouth-retraction')+both('eyebrows-%s-down',.75)+both('eye-%s-slit',.45))]
FIX=np.array([-1,1,-1])*.1

def stylise(d,sex,J):
    """Slightly larger head and hands: reads well from across a pitch."""
    h=(W[:,BI['HEAD']]+.35*W[:,BI['NECK']])[:,None]
    k=.07 if sex=='male' else .10
    out=d+(d-J['HEAD'])*k*h
    for s in('','2'):
        out=out+(d-J['HAND'+s])*.02*W[:,BI['HAND'+s]][:,None]
    for s in '.R','.L': out=arm(out,s)
    return out
def arm(d,s):
    """An elbow no wider than the arm, half-way between shoulder and wrist where elbows are."""
    u,e,w=joint(d,'upperarm01'+s),joint(d,'lowerarm01'+s),joint(d,'wrist'+s); side=np.sign(u[0])
    a,b=e-u,w-e; la,lb=np.linalg.norm(a),np.linalg.norm(b); a/=la; b/=lb
    k='' if s=='.R' else '2'; own=W[:,BI['UARM'+k]]+W[:,BI['FARM'+k]]+W[:,BI['HAND'+k]]
    near=np.minimum(np.linalg.norm((d-u)-np.outer((d-u)@a,a),axis=1),np.linalg.norm((d-e)-np.outer((d-e)@b,b),axis=1))
    # Joints are marked by small cubes that no bone carries.
    own=np.where(W.sum(1)<.01,((near<.05)&(d[:,0]*side>0)&((d-u)@a>-.02)).astype(float),own)
    t=np.where((d-e)@(a+b)<0,(d-u)@a/la-1,(d-e)@b/lb)
    thin=np.interp(t,[-.45,-.15,.08,.35,.75,1.],[0,-.10,-.14,-.03,.0,.06])
    ax=np.where((t<0)[:,None],a,b); r=(d-e)-ax*((d-e)*ax).sum(1)[:,None]
    return d+r*(thin*own*(t<1.02))[:,None]+np.outer(np.clip(t+1,0,1)*own,a)*.024-np.outer(np.clip(t,0,1)*own,b)*.016

def fingers(d,sexjoint,side,grip):
    """Curls the fingers; returns new vertices. Works on the A pose mesh."""
    s='.R' if side>0 else '.L'
    jp=lambda b,e='head':sexjoint(d,b+s,e)
    wrist=jp('wrist'); idx=jp('finger2-1'); pky=jp('finger5-1'); mid=jp('finger3-1')
    fdir=mid-wrist; fdir/=np.linalg.norm(fdir); across=idx-pky; across/=np.linalg.norm(across)
    palm=np.cross(fdir,across)*side; palm/=np.linalg.norm(palm)   # pointing out of the palm
    tip=jp('finger3-3','tail'); 
    # Modelled with the fingers as far apart as they go; a hand at rest has them side by side, the thumb near the first.
    flat=lambda v:(v-palm*(v@palm))/np.linalg.norm(v-palm*(v@palm))
    d=d.copy(); way=flat(jp('finger3-3','tail')-mid)
    for f,fan in((1,None),(2,11.),(4,-9.),(5,-24.)):
        chain=['finger%d-%d%s'%(f,k,s) for k in(1,2,3)]; c=sexjoint(d,chain[0]); w=np.clip(sum(Wraw[x] for x in chain),0,1)[:,None]
        now=flat(sexjoint(d,chain[2],'tail')-c); ang=math.atan2(np.cross(now,way)@palm,now@way)
        turn=ang*.62 if fan is None else ang-math.radians(fan)*side
        d=d*(1-w)+rot(d,c,palm,turn)*w
    for f in range(1,6):
        for k in(1,2,3):
            n='finger%d-%d%s'%(f,k,s); a=sexjoint(d,n); b=sexjoint(d,n,'tail')-a; b/=np.linalg.norm(b); q=d-a
            d=d+(q-np.outer(q@b,b))*np.clip(Wraw[n],0,1)[:,None]*(.10 if f==1 else .22)
    out=d.copy()
    for f in range(1,6):
        chain=['finger%d-%d%s'%(f,k,s) for k in(1,2,3)]
        P=[sexjoint(d,c) for c in chain]
        if f>1:
            ang=[30+4*f,42+3*f,26]
        else: ang=[16,22,18]
        wsum=[sum(Wraw[c] for c in chain[k:]) for k in range(3)]
        for k in(2,1,0):
            if f>1: ax=np.cross(fdir,palm)
            else:
                td=P[1]-P[0]; td/=np.linalg.norm(td)
                ax=np.cross(td,palm*.75+(-across)*(.2) + fdir*(.35 if grip else 0))
            m=wsum[k]>1e-3
            r=rot(out[m],P[k],ax,math.radians(ang[k])*(-1 if f>1 else 1))
            w=np.clip(wsum[k][m],0,1)[:,None]
            out[m]=out[m]*(1-w)+r*w
    # Handle: across the palm, leaning towards the fingers
    axis=across+fdir*.42; axis/=np.linalg.norm(axis)
    centre=wrist+fdir*np.linalg.norm(mid-wrist)*.86+palm*.031
    return out,dict(axis=axis,palm=palm,centre=centre,wrist=wrist,fdir=fdir)

def mesh(name,V,F):
    m=bpy.data.meshes.new(name); m.from_pydata([(v[0],-v[2],v[1]) for v in V],[],[list(map(int,f)) for f in F]); m.update()
    o=bpy.data.objects.new(name,m); bpy.context.scene.collection.objects.link(o); return o
def back(o,deps=False):
    if deps:
        e=o.evaluated_get(bpy.context.evaluated_depsgraph_get()); m=e.to_mesh()
    else: m=o.data
    a=np.empty(len(m.vertices)*3); m.vertices.foreach_get('co',a); a=a.reshape(-1,3)
    return np.stack([a[:,0],a[:,2],-a[:,1]],1),[list(p.vertices) for p in m.polygons]
def compact(V,F):
    u=sorted({v for f in F for v in f}); r={v:i for i,v in enumerate(u)}
    return V[u],[[r[v] for v in f] for f in F],u
def cut(V,F,planes):
    """Keeps what is on the negative side of every plane (point, normal)."""
    o=mesh('cut',V,F); bm=bmesh.new(); bm.from_mesh(o.data)
    for p,n in planes:
        bmesh.ops.bisect_plane(bm,geom=bm.verts[:]+bm.edges[:]+bm.faces[:],dist=1e-5,plane_co=(p[0],-p[2],p[1]),plane_no=(n[0],-n[2],n[1]),clear_outer=True)
    bmesh.ops.remove_doubles(bm,verts=bm.verts[:],dist=.0015)
    bm.to_mesh(o.data); bm.free(); r=back(o); bpy.data.objects.remove(o); return r
def subdiv(V,F,n=1):
    o=mesh('sd',V,F); m=o.modifiers.new('s','SUBSURF'); m.levels=n; r=back(o,True); bpy.data.objects.remove(o); return r
def normals(V,F):
    n=np.zeros_like(V)
    for f in F:
        for i in range(1,len(f)-1):
            c=np.cross(V[f[i]]-V[f[0]],V[f[i+1]]-V[f[0]])
            for v in(f[0],f[i],f[i+1]): n[v]+=c
    return n/np.maximum(np.linalg.norm(n,axis=1,keepdims=True),1e-9)
def border(F,n,rings=0):
    c={}
    for f in F:
        for i in range(len(f)):
            e=tuple(sorted((f[i],f[(i+1)%len(f)]))); c[e]=c.get(e,0)+1
    b=np.zeros(n,bool)
    for e,k in c.items():
        if k==1: b[list(e)]=True
    for _ in range(rings):
        q=b.copy()
        for e in c:
            if b[e[0]] or b[e[1]]: q[list(e)]=True
        b=q
    return b
def drape(V,F,bodyV,bodyF,pin,frames=45,stiff=8,shrink=-.03,gap=.006,mass=.25):
    """Lets the garment settle on the body."""
    sc=bpy.context.scene
    b=mesh('col',bodyV,bodyF); c=b.modifiers.new('c','COLLISION'); b.collision.thickness_outer=gap; b.collision.cloth_friction=12
    o=mesh('cloth',V,F); g=o.vertex_groups.new(name='pin')
    for i,w in enumerate(pin):
        if w>0: g.add([i],float(w),'REPLACE')
    m=o.modifiers.new('c','CLOTH'); s=m.settings; s.quality=7; s.mass=mass; s.tension_stiffness=s.compression_stiffness=stiff; s.shear_stiffness=stiff*.6; s.bending_stiffness=.25; s.vertex_group_mass='pin'; s.pin_stiffness=1; s.shrink_min=shrink; s.shrink_max=shrink
    m.collision_settings.collision_quality=3; m.collision_settings.distance_min=gap; m.collision_settings.use_self_collision=False
    s.air_damping=3; m.point_cache.frame_start=1; m.point_cache.frame_end=frames; sc.frame_start=1; sc.frame_end=frames
    for f in range(1,frames+1): sc.frame_set(f)
    r=back(o,True)
    bpy.data.objects.remove(o); bpy.data.objects.remove(b); return r
def smooth(V,F,k=.5,it=1,mask=None):
    nb=[set() for _ in V]
    for f in F:
        for i in range(len(f)): a,b=f[i],f[(i+1)%len(f)]; nb[a].add(b); nb[b].add(a)
    for _ in range(it):
        avg=np.array([V[list(s)].mean(0) if s else V[i] for i,s in enumerate(nb)])
        V=V*(1-k)+avg*k if mask is None else np.where(mask[:,None],V*(1-k)+avg*k,V)
    return V
