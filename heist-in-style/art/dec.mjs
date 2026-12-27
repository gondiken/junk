import {NodeIO} from '@gltf-transform/core';import {ALL_EXTENSIONS} from '@gltf-transform/extensions';import {dequantize} from '@gltf-transform/functions';import {MeshoptDecoder} from 'meshoptimizer';import fs from 'fs';
await MeshoptDecoder.ready;
for(const k of ['male','female']){
const io=new NodeIO().registerExtensions(ALL_EXTENSIONS).registerDependencies({'meshopt.decoder':MeshoptDecoder});
const d=await io.read(`package/models/anatomy-${k}.glb`);await d.transform(dequantize());const o={};
for(const n of d.getRoot().listNodes()){const m=n.getMesh();if(!m)continue;const M=n.getWorldMatrix();let V=[],F=[];
 for(const p of m.listPrimitives()){const a=p.getAttribute('POSITION').getArray(),i=p.getIndices().getArray(),b=V.length/3;
 for(let q=0;q<a.length;q+=3){const [x,y,z]=[a[q],a[q+1],a[q+2]];V.push(M[0]*x+M[4]*y+M[8]*z+M[12],M[1]*x+M[5]*y+M[9]*z+M[13],M[2]*x+M[6]*y+M[10]*z+M[14])}for(const t of i)F.push(t+b)}
 o[n.getName()]={V:V.map(v=>+v.toFixed(5)),F}}
fs.writeFileSync(`${k}.json`,JSON.stringify(o));console.log(k,Object.keys(o).length)}
