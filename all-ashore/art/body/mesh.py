import bpy,numpy as np
def subdiv(V,F,VT=None,FT=None,levels=1,uvsmooth='PRESERVE_BOUNDARIES'):
    me=bpy.data.meshes.new('m');me.from_pydata(V.tolist(),[],[list(map(int,f)) for f in F]);me.update()
    if VT is not None:
        uv=me.uv_layers.new(name='uv');uv.data.foreach_set('uv',np.concatenate([VT[f] for f in FT]).ravel().astype('f4'))
    ob=bpy.data.objects.new('m',me);bpy.context.collection.objects.link(ob)
    if levels: 
        md=ob.modifiers.new('s','SUBSURF');md.levels=levels;md.uv_smooth=uvsmooth;md.use_limit_surface=False
    r=tri(ob);bpy.data.objects.remove(ob);bpy.data.meshes.remove(me);return r
def tri(ob):
    """evaluated object -> dict(P verts, L loop->vert, UV per loop, T loop tris, N vert normals)"""
    dg=bpy.context.evaluated_depsgraph_get();dg.update();e=ob.evaluated_get(dg);m=e.to_mesh();m.calc_loop_triangles()
    n=len(m.vertices);P=np.zeros(n*3,'f4');m.vertices.foreach_get('co',P)
    N=np.zeros(n*3,'f4');m.vertices.foreach_get('normal',N)
    L=np.zeros(len(m.loops),'i4');m.loops.foreach_get('vertex_index',L)
    T=np.zeros(len(m.loop_triangles)*3,'i4');m.loop_triangles.foreach_get('loops',T)
    MI=np.zeros(len(m.loop_triangles),'i4');m.loop_triangles.foreach_get('material_index',MI)
    UV=np.zeros((len(L),2),'f4')
    if m.uv_layers: m.uv_layers[0].data.foreach_get('uv',UV.ravel()) if False else None
    if m.uv_layers:
        u=np.zeros(len(L)*2,'f4');m.uv_layers[0].data.foreach_get('uv',u);UV=u.reshape(-1,2)
    r=dict(P=P.reshape(-1,3),N=N.reshape(-1,3),L=L,UV=UV,T=T.reshape(-1,3),M=MI);e.to_mesh_clear();return r
def vnorm(P,TV):
    n=np.cross(P[TV[:,1]]-P[TV[:,0]],P[TV[:,2]]-P[TV[:,0]]);N=np.zeros_like(P)
    for k in range(3):np.add.at(N,TV[:,k],n)
    return N/np.maximum(np.linalg.norm(N,axis=1,keepdims=True),1e-9)
