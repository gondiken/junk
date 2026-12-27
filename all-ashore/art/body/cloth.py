# the coat: cut from the body's own shape, then draped by a cloth simulation while the body moves into its pose
import bpy,numpy as np,face,mh,mesh,poses,sys,time
from scipy.spatial import cKDTree
def bodyweights():
    n=len(face.V0);names=[b for b in mh.ORD if mh.W.get(b)];M=np.zeros((n,len(names)),'f4')
    for k,b in enumerate(names):
        a=np.array(mh.W[b]);M[a[:,0].astype(int),k]=a[:,1]
    return names,M/np.maximum(M.sum(1,keepdims=True),1e-6)
def coat_rest(V,vox=.155,off=.29,hem=-3.1,front_open=True,full=1.):
    """rest-pose coat: the body's volume made thick and plain, joined with a flared skirt, remade in even squares, then cut open"""
    import bmesh
    bpy.ops.wm.read_factory_settings(use_empty=True)
    F=face.F[face.G=='body'];ids,G=np.unique(F,return_inverse=True);G=G.reshape(-1,4);P=V[ids].copy();J=mh.joints(V);B=mh.SK['bones']
    from scipy.sparse import coo_matrix
    i=G.ravel();j=np.roll(G,-1,1).ravel();n=len(P);A=coo_matrix((np.ones(2*len(i)),(np.r_[i,j],np.r_[j,i])),(n,n)).tocsr();A.data[:]=1;dg=np.asarray(A.sum(1)).ravel()
    front=np.exp(-((P[:,1]-3.6)/1.1)**2)*(P[:,2]>.3)*(np.abs(P[:,0])<1.7)
    for k in range(60):
        Q=(A@P)/dg[:,None];w=np.clip(.25+(k<60)*front,0,.95)[:,None]*(1 if k<14 else front[:,None]);P=P*(1-w)+Q*w
    N=mesh.vnorm(P,np.concatenate([G[:,[0,1,2]],G[:,[0,2,3]]]));sl=np.clip((np.abs(P[:,0])-1.8)/.9,0,1);P=P+N*(off+.05*sl+.10*front)[:,None]
    vs=[P];fs=[G];b=n;m=40;a=np.linspace(0,2*np.pi,m,endpoint=False);R=[]
    for y,rx,rz in((2.3,1.05,.72),(1.4,1.22,.95),(.4,1.48,1.20),(-1,1.72,1.42),(-2.2,1.95,1.62),(-3.4,2.15,1.8),(-5.,2.3,1.95),(-6.6,2.45,2.1)):
        k=1+(full-1)*np.clip((2.3-y)/4,0,1);R.append(np.c_[rx*k*np.cos(a),np.full(m,y),.12+rz*k*np.sin(a)])
    vs.append(np.concatenate(R));q=[]
    for r in range(len(R)-1):
        for k in range(m):q.append((b+r*m+k,b+r*m+(k+1)%m,b+(r+1)*m+(k+1)%m,b+(r+1)*m+k))
    fl=[f.tolist() for f in G]+q+[tuple(b+np.arange(m)[::-1]),tuple(b+(len(R)-1)*m+np.arange(m))]
    me=bpy.data.meshes.new('r');me.from_pydata(np.concatenate(vs).tolist(),[],fl);ob=bpy.data.objects.new('r',me);bpy.context.collection.objects.link(ob);bpy.context.view_layer.objects.active=ob;ob.select_set(True)
    me.remesh_voxel_size=vox;me.use_remesh_fix_poles=False;bpy.ops.object.voxel_remesh()
    bm=bmesh.new();bm.from_mesh(me);el=lambda s:J[B['lowerarm01.'+s]['head']];wr=lambda s:J[B['wrist.'+s]['head']]
    def cut(co,no,keep=None):
        g=bm.verts[:]+bm.edges[:]+bm.faces[:];bmesh.ops.bisect_plane(bm,geom=g,plane_co=co,plane_no=no)
        d=[f for f in bm.faces if (np.array(f.calc_center_median())-co)@np.array(no)>0 and (keep is None or keep(f.calc_center_median()))];bmesh.ops.delete(bm,geom=d,context='FACES')
    cut(np.array([0,hem,0]),(0,-1,0),lambda c:abs(c[0])<9)
    for s in 'LR':d=mh.nz(wr(s)-el(s));cut(wr(s)+d*.10,d,lambda c,s=s:(c[0]>2.4 if s=='L' else c[0]<-2.4))
    cut(np.array([0,5.68,0]),mh.nz((0,1,.25)),lambda c:abs(c[0])<1.15)
    if front_open:
        bmesh.ops.delete(bm,geom=[f for f in bm.faces if abs(f.calc_center_median()[0]-.0)<.085 and f.calc_center_median()[1]<.9 and f.calc_center_median()[2]>0],context='FACES')
        for sg in(1,-1):bmesh.ops.bisect_plane(bm,geom=[g for g in bm.verts[:]+bm.edges[:]+bm.faces[:]],plane_co=(-.06,4.55,0),plane_no=mh.nz((sg,-.50,0)))
        bmesh.ops.delete(bm,geom=[f for f in bm.faces if f.calc_center_median()[2]>.25 and abs(f.calc_center_median()[0]+.06)<(f.calc_center_median()[1]-4.55)*.50],context='FACES')
    # keep the largest shell
    seen=set();best=[]
    for f in bm.faces:
        if f in seen:continue
        st=[f];seen.add(f);c=[]
        while st:
            x=st.pop();c.append(x)
            for e in x.edges:
                for y in e.link_faces:
                    if y not in seen:seen.add(y);st.append(y)
        if len(c)>len(best):best=c
    bs=set(best);bmesh.ops.delete(bm,geom=[f for f in bm.faces if f not in bs],context='FACES')
    bmesh.ops.remove_doubles(bm,verts=bm.verts[:],dist=.03)
    for _ in range(3):bmesh.ops.smooth_vert(bm,verts=[v for v in bm.verts if not v.is_boundary],factor=.5,use_axis_x=True,use_axis_y=True,use_axis_z=True)
    bm.verts.index_update();P=np.array([v.co[:] for v in bm.verts]);G=[[v.index for v in f.verts] for f in bm.faces];bdv=np.array([v.is_boundary for v in bm.verts]);bm.free();print('coat',len(P),len(G));return P,G,bdv
def plain(V):
    """the body with a flattened chest, for the coat to lie on"""
    from scipy.sparse import coo_matrix
    F=face.F[face.G=='body'];i=F.ravel();j=np.roll(F,-1,1).ravel();n=len(V);A=coo_matrix((np.ones(2*len(i)),(np.r_[i,j],np.r_[j,i])),(n,n)).tocsr();A.data[:]=1;d=np.maximum(np.asarray(A.sum(1)).ravel(),1)
    P=V.copy();f=np.clip(1.6*np.exp(-((P[:,1]-3.5)/1.0)**2)*(P[:,2]>.35)*(np.abs(P[:,0])<1.6),0,.95)[:,None]
    for _ in range(90):P=P*(1-f)+(A@P)/d[:,None]*f
    P[:,2]+=f[:,0]*.12;return P
def _rot(D,V,T):return D@T['spine02'][:3,:3].T
def drape(V,pose,frames=26,settle=20,name='x',**cut):
    S=.1;P,G,bdv=coat_rest(V,**cut);sc=bpy.context.scene;from scipy.spatial.transform import Rotation as Ro
    BF=face.F[face.G=='body'];bids=np.unique(BF);g1=mh.body_pose(V,pose);Tm=mh.solve(V,g1);par=mh.SK['bones']
    loc={b:Ro.from_matrix((Tm[par[b]['parent']][:3,:3].T if par[b]['parent'] else np.eye(3))@Tm[b][:3,:3]).as_rotvec() for b in Tm}
    names,M=bodyweights();d,i=cKDTree(V[bids]).query(P,k=8);w=1/(d+.05)**2;w/=w.sum(1,keepdims=True);W=(M[bids][i]*w[...,None]).sum(1);Ph=np.c_[P,np.ones(len(P))]
    def coat(T):
        o=0
        for k,b in enumerate(names):o=o+W[:,k:k+1]*(Ph@T[b].T)[:,:3]
        return o
    def mk(nm,vv,ff):
        me=bpy.data.meshes.new(nm);me.from_pydata((vv*S).tolist(),[],[list(map(int,f)) for f in ff]);o=bpy.data.objects.new(nm,me);sc.collection.objects.link(o);o.shape_key_add(name='B');return o
    bo=mk('b',V,BF);co=mk('c',P,G);K=8
    Vc=plain(V);wst=np.exp(-((P[:,1]-1.95)/.22)**2)*(np.abs(P[:,0])<1.6);pin=wst>.5;Ph[:,[0,2]]=(P[:,[0,2]]-[0,.12])*(1-.17*wst)[:,None]+[0,.12]
    for k in range(1,K+1):
        Tk=mh.solve(V,{},{b:Ro.from_rotvec(v*k/K).as_matrix() for b,v in loc.items()})
        for o,X in((bo,mh.skin(V,Tk)+0*Vc if False else mh.skin(V,Tk)+_rot(Vc-V,V,Tk)),(co,coat(Tk))):
            s=o.shape_key_add(name=str(k));s.data.foreach_set('co',(X*S).ravel().astype('f4'))
            for f,v in((frames*(k-1)/K+1,0),(frames*k/K+1,1),(frames*(k+1)/K+1,0 if k<K else 1)):s.value=v;s.keyframe_insert('value',frame=f)
    for o in(bo,co):
        for l in _curves(o.data.shape_keys.animation_data.action):
            for p in l.keyframe_points:p.interpolation='LINEAR'
    bo.modifiers.new('c','COLLISION');bo.collision.thickness_outer=.008;bo.collision.cloth_friction=12
    vg=co.vertex_groups.new(name='pin')
    for k in range(len(P)):
        y=P[k,1];v=.02 if y>.9 else 0.
        if bdv[k]:v=.9 if y>4.5 else (.8 if abs(P[k,0])>2.4 else 0)
        if pin[k]:v=.35
        if v:vg.add([k],v,'REPLACE')
    md=co.modifiers.new('cl','CLOTH');s=md.settings;s.vertex_group_mass='pin';s.pin_stiffness=1.;s.quality=6;s.mass=.35;s.tension_stiffness=30;s.compression_stiffness=30;s.shear_stiffness=12;s.bending_stiffness=1.6;s.bending_damping=.8;s.air_damping=1.5;s.tension_damping=12;s.compression_damping=12
    md.collision_settings.distance_min=.008;md.collision_settings.collision_quality=2;md.collision_settings.use_self_collision=False
    md.point_cache.frame_start=1;md.point_cache.frame_end=frames+settle;sc.frame_start=1;sc.frame_end=frames+settle;sc.gravity=(0,-9.8,0);t=time.time()
    for f in range(1,frames+settle+1):
        sc.frame_set(f)
        if f in(3,20):print('frame',f,time.time()-t,flush=True)
    dg=bpy.context.evaluated_depsgraph_get();e=co.evaluated_get(dg).data;Q=np.zeros(len(e.vertices)*3,'f4');e.vertices.foreach_get('co',Q);print('drape',time.time()-t,len(e.vertices))
    F=np.array([list(f)+[f[-1]]*(8-len(f)) for f in G]);np.savez(f'mh/coat_{name}.npz',P=Q.reshape(-1,3)/S,F=F,P0=P,body=mh.skin(V,Tm))
def _curves(a):
    try:return list(a.fcurves)
    except AttributeError:return [c for l in a.layers for s in l.strips for b in s.channelbags for c in b.fcurves]
def _quads(P,G,level):
    me=bpy.data.meshes.new('q');me.from_pydata(P.tolist(),[],G.tolist());ob=bpy.data.objects.new('q',me);bpy.context.collection.objects.link(ob);md=ob.modifiers.new('s','SUBSURF');md.levels=level
    dg=bpy.context.evaluated_depsgraph_get();dg.update();e=ob.evaluated_get(dg).data;v=np.zeros(len(e.vertices)*3,'f4');e.vertices.foreach_get('co',v);f=np.array([p.vertices[:] for p in e.polygons]);v=v.reshape(-1,3).copy();bpy.data.objects.remove(ob);return v,f
if __name__=='__main__':
    V=face.hero();n=sys.argv[1];drape(V,{} if n.startswith('REST') else getattr(poses,n),name=n,**{'RESTcoat':dict(),'RESTjersey':dict(hem=.55,front_open=False,off=.22),'RESTdress':dict(hem=-5.2,front_open=False,off=.26,full=1.15)}.get(n,{}))
