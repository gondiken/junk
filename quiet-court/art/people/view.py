import bpy,sys,numpy as np,math
def scene(res=(700,900),samples=24):
    bpy.ops.wm.read_factory_settings(use_empty=True)
    s=bpy.context.scene; s.render.engine='CYCLES'; s.cycles.samples=samples; s.cycles.use_denoising=False
    s.render.resolution_x,s.render.resolution_y=res
    w=bpy.data.worlds.new('w'); s.world=w; w.use_nodes=True; w.node_tree.nodes['Background'].inputs[0].default_value=(.5,.6,.75,1); w.node_tree.nodes['Background'].inputs[1].default_value=.6
    l=bpy.data.lights.new('s','SUN'); l.energy=4.5; l.angle=.1; o=bpy.data.objects.new('s',l); o.rotation_euler=(.8,.3,.6); s.collection.objects.link(o)
    return s
def add(name,V,F,cols=None,smooth=True,color=(.8,.6,.5)):
    # game space (y up, faces -z) to blender (z up)
    V=np.asarray(V); P=np.stack([V[:,0],-V[:,2],V[:,1]],1)
    m=bpy.data.meshes.new(name); m.from_pydata(P.tolist(),[],[list(map(int,f)) for f in F]); m.update()
    if smooth: m.polygons.foreach_set('use_smooth',[True]*len(m.polygons))
    o=bpy.data.objects.new(name,m); bpy.context.scene.collection.objects.link(o)
    mat=bpy.data.materials.new(name); mat.use_nodes=True; b=mat.node_tree.nodes['Principled BSDF']; b.inputs['Roughness'].default_value=.55
    if cols is not None:
        a=m.color_attributes.new('c','FLOAT_COLOR','POINT'); a.data.foreach_set('color',np.concatenate([cols,np.ones((len(cols),1))],1).ravel())
        n=mat.node_tree.nodes.new('ShaderNodeVertexColor'); n.layer_name='c'; mat.node_tree.links.new(n.outputs[0],b.inputs[0])
    else: b.inputs[0].default_value=(*color,1)
    m.materials.append(mat); return o
def cam(pos,look,lens=60):
    from mathutils import Vector
    p=Vector((pos[0],-pos[2],pos[1]));q=Vector((look[0],-look[2],look[1]))
    c=bpy.data.cameras.new('c');c.lens=lens;o=bpy.data.objects.new('c',c);o.location=p;o.rotation_euler=(q-p).to_track_quat('-Z','Y').to_euler();bpy.context.scene.collection.objects.link(o);bpy.context.scene.camera=o
def shoot(f): bpy.context.scene.render.filepath=f; bpy.ops.render.render(write_still=True)
