import * as THREE from './three.module.js';

export function createPet3D(host,{onTouch=()=>{}}={}){
  const renderer=new THREE.WebGLRenderer({alpha:true,antialias:true,powerPreference:'low-power'});
  renderer.setPixelRatio(Math.min(window.devicePixelRatio||1,1.6));
  renderer.setClearColor(0x000000,0);
  renderer.shadowMap.enabled=true;
  renderer.shadowMap.type=THREE.PCFSoftShadowMap;
  renderer.outputColorSpace=THREE.SRGBColorSpace;
  renderer.toneMapping=THREE.ACESFilmicToneMapping;
  renderer.toneMappingExposure=1.18;
  renderer.domElement.className='pet3d-canvas';
  renderer.domElement.setAttribute('aria-label','Mèo 3D đang đi quanh widget');
  host.prepend(renderer.domElement);

  const scene=new THREE.Scene();
  const camera=new THREE.OrthographicCamera(-5,5,2.5,-2.5,.1,60);
  camera.position.set(0,8.5,10);camera.lookAt(0,.15,0);
  scene.add(new THREE.HemisphereLight(0xe7f4ff,0x44394d,2.05));
  const keyLight=new THREE.DirectionalLight(0xfff5e6,3.1);keyLight.position.set(-3,8,5);keyLight.castShadow=true;keyLight.shadow.mapSize.set(1024,1024);keyLight.shadow.camera.left=-7;keyLight.shadow.camera.right=7;keyLight.shadow.camera.top=6;keyLight.shadow.camera.bottom=-6;keyLight.shadow.bias=-.0005;keyLight.shadow.radius=5;scene.add(keyLight);
  const rimLight=new THREE.PointLight(0x9ce8e2,22,14,2);rimLight.position.set(3,3,-4);scene.add(rimLight);

  const mat=(color,roughness=.78,metalness=0)=>new THREE.MeshStandardMaterial({color,roughness,metalness});
  const fur=mat(0x92939b,.92),furLight=mat(0xc9c4bb,.95),furMid=mat(0xb1aaa5,.94),furDark=mat(0x56545e,.96),innerEar=mat(0xe6a4a9,.82),eye=mat(0x17212b,.2),iris=mat(0xa9d19a,.28),nose=mat(0xc98289,.4),whisker=mat(0xe8e2dc,.8),pawMat=mat(0xd6c7c2,.9),mouth=mat(0x57454c,.7);
  const root=new THREE.Group();scene.add(root);
  const cat=new THREE.Group();root.add(cat);
  const sphere=new THREE.SphereGeometry(1,28,20);
  function ell(parent,m,p,s){const o=new THREE.Mesh(sphere,m);o.position.set(...p);o.scale.set(...s);o.castShadow=true;o.receiveShadow=true;parent.add(o);return o}
  function tube(parent,points,r,m,segments=12){const curve=new THREE.CatmullRomCurve3(points.map(p=>new THREE.Vector3(...p)));const obj=new THREE.Mesh(new THREE.TubeGeometry(curve,segments,r,6,false),m);obj.castShadow=true;parent.add(obj);return obj}
  function cone(parent,m,p,r,h,rot=0){const o=new THREE.Mesh(new THREE.ConeGeometry(r,h,20,3),m);o.position.set(...p);o.rotation.z=rot;o.castShadow=true;parent.add(o);return o}

  // A compact, softly rounded cat model: every visible part is actual shaded 3D geometry.
  const body=new THREE.Group();cat.add(body);
  const torso=ell(body,fur,[0,.63,-.05],[.52,.42,.80]);
  ell(body,furLight,[0,.45,.34],[.37,.31,.37]); // chest bib
  ell(body,furMid,[0,.69,.12],[.40,.32,.44]);
  // Subtle layered tabby markings along both flanks.
  for(const side of [-1,1])for(let i=0;i<3;i++){
    const z=-.48+i*.31;
    tube(body,[[side*.53,.91,z-.09],[side*.62,.82,z],[side*.59,.69,z+.12]],.025,furDark,8);
  }
  const headPivot=new THREE.Group();headPivot.position.set(0,.88,.48);headPivot.scale.set(1.42,1.38,1.42);cat.add(headPivot);
  ell(headPivot,fur,[0,.20,.10],[.54,.50,.47]);
  // Cheeks and muzzle.
  for(const s of [-1,1]){ell(headPivot,furLight,[s*.22,.045,.40],[.22,.16,.15]);ell(headPivot,innerEar,[s*.35,.015,.48],[.085,.045,.025])}
  ell(headPivot,furLight,[0,.09,.48],[.19,.12,.15]);
  // Big, shaded eyes with glassy highlights.
  for(const s of [-1,1]){
    ell(headPivot,furDark,[s*.205,.28,.468],[.105,.125,.065]);
    ell(headPivot,iris,[s*.205,.285,.518],[.085,.105,.035]);
    ell(headPivot,eye,[s*.205,.29,.544],[.050,.076,.024]);
    ell(headPivot,whisker,[s*.224,.325,.564],[.018,.022,.012]);
    const ear=cone(headPivot,fur,[s*.34,.58,.02],.20,.43,s*.24);ear.rotation.x=-.13;
    const earIn=cone(headPivot,innerEar,[s*.34,.59,.112],.105,.28,s*.24);earIn.rotation.x=-.13;
    // Three fine whiskers on each cheek.
    for(let j=0;j<3;j++)tube(headPivot,[[s*.30,.04,.48],[s*.52,.035-j*.07,.50],[s*.72,.08-j*.12,.44]],.009,whisker,8);
  }
  ell(headPivot,nose,[0,.09,.64],[.065,.045,.04]);
  tube(headPivot,[[0,.055,.665],[0,-.025,.66],[-.065,-.055,.63]],.012,mouth,7);
  tube(headPivot,[[0,-.025,.66],[.065,-.055,.63]],.012,mouth,7);
  // Forelegs and hind legs have separate upper/lower joints and paws.
  const legs=[];
  for(let i=0;i<4;i++){
    const front=i<2,side=i%2===0?-1:1,z=front?.38:-.47,x=side*.31;
    const hip=new THREE.Group();hip.position.set(x,.42,z);cat.add(hip);
    const upper=ell(hip,fur,[0,-.09,0],[.145,.16,.15]);
    const knee=new THREE.Group();knee.position.set(0,-.18,.025);hip.add(knee);
    ell(knee,furMid,[0,-.06,.015],[.11,.12,.12]);
    const paw=ell(knee,pawMat,[0,-.14,.07],[.145,.08,.17]);
    for(let toe=-1;toe<=1;toe++)tube(knee,[[toe*.065,-.17,.21],[toe*.065,-.19,.22]],.008,furDark,4);
    legs.push({hip,knee,front,side,z,x,upper,paw,phase:(front?(side<0?0:Math.PI):(side<0?Math.PI:0))});
  }
  // A ten-link tapered tail is animated as a flexible chain.
  const tail=[];for(let i=0;i<10;i++){const r=.115-i*.008;const mesh=new THREE.Mesh(new THREE.CylinderGeometry(Math.max(.022,r-.010),r,.14,12,1),i>7?furMid:fur);mesh.castShadow=true;cat.add(mesh);tail.push(mesh)}
  const shadowMat=new THREE.MeshBasicMaterial({color:0x07101a,transparent:true,opacity:.20,depthWrite:false});
  const shadow=new THREE.Mesh(new THREE.CircleGeometry(.92,36),shadowMat);shadow.rotation.x=-Math.PI/2;shadow.position.y=.012;shadow.scale.set(1.35,.55,1);cat.add(shadow);
  // Small light catches on the nose and eyes make the face read as a toy-like 3D character.
  const sparkleMat=new THREE.MeshBasicMaterial({color:0xffffff});
  for(const s of [-1,1])ell(headPivot,sparkleMat,[s*.224,.326,.564],[.012,.015,.008]);

  let rect={width:1,height:1},alive=true,active=false,mood=5,mode='sleep',last=performance.now(),lastFrame=0,elapsed=0,walkT=0,actionT=0,chewTarget=null,goal={x:0,z:0},nextGoal=0,gesture=0,raf=0;
  const rand=(a,b)=>a+Math.random()*(b-a);
  function limits(){const aspect=rect.width/Math.max(1,rect.height),vh=5;return {x:Math.max(1.9,aspect*vh/2-.75),z:Math.max(1.25,vh/(2*.64)-.75)}}
  function chooseGoal(urgent=false){const lim=limits();goal={x:rand(-lim.x,lim.x),z:rand(-lim.z,lim.z)};mode=urgent?'run':'walk';nextGoal=performance.now()+rand(1800,urgent?3200:5400);}
  function facePoint(dx,dz){cat.rotation.y=Math.atan2(dx,dz)}
  function setMood(value){mood=value;if(mood<5&&active&&mode!=='chew'&&chewTarget){mode='run';goal={...chewTarget};nextGoal=performance.now()+2600}}
  function chewAt(nx,ny){const lim=limits();chewTarget={x:(nx-.5)*lim.x*2,z:-(ny-.5)*lim.z*2};if(active&&mood<5){goal={...chewTarget};mode='run';nextGoal=performance.now()+2400}}
  function wake(){if(active)return;active=true;mode='emerge';actionT=0;cat.visible=true;cat.scale.setScalar(.42);cat.position.set(0,0,0);root.visible=true;cat.scale.setScalar(.25);last=performance.now();renderer.render(scene,camera);}
  function interact(kind='touch'){
    onTouch(kind);gesture++;
    if(!active){wake();return}
    if(mode==='walk'||mode==='run'){mode='greet';actionT=0;nextGoal=performance.now()+1150}
    else if(mode!=='chew'){mode='greet';actionT=0;nextGoal=performance.now()+1500}
  }
  function resize(){const r=host.getBoundingClientRect();rect={width:Math.max(1,r.width),height:Math.max(1,r.height)};const aspect=rect.width/rect.height;camera.left=-2.65*aspect;camera.right=2.65*aspect;camera.top=2.65;camera.bottom=-2.65;camera.updateProjectionMatrix();renderer.setSize(rect.width,rect.height,false);if(!active)renderer.render(scene,camera);const lim=limits();root.position.x=THREE.MathUtils.clamp(root.position.x,-lim.x,lim.x);root.position.z=THREE.MathUtils.clamp(root.position.z,-lim.z,lim.z)}
  function setSegmentBetween(mesh,a,b){const av=new THREE.Vector3(...a),bv=new THREE.Vector3(...b),d=new THREE.Vector3().subVectors(bv,av);mesh.position.copy(av.add(bv).multiplyScalar(.5));mesh.scale.y=d.length()/.14;mesh.quaternion.setFromUnitVectors(new THREE.Vector3(0,1,0),d.normalize())}
  function animate(now){if(!alive)return;raf=requestAnimationFrame(animate);if(now-lastFrame<1000/30)return;const dt=Math.min(.06,(now-last)/1000);last=now;lastFrame=now;elapsed+=dt;if(!active){renderer.render(scene,camera);return}
    walkT+=dt;actionT+=dt;
    if(mode==='emerge'&&actionT>.85){mode='walk';chooseGoal()}
    if((mode==='walk'||mode==='run')&&now>nextGoal){if(mood<=0&&chewTarget&&Math.random()<.62){mode='chew';actionT=0;root.position.x=chewTarget.x;root.position.z=chewTarget.z}else chooseGoal()}
    if(mode==='walk'||mode==='run'){
      const dx=goal.x-root.position.x,dz=goal.z-root.position.z,dist=Math.hypot(dx,dz),speed=mode==='run'?2.9:1.65;
      if(dist<.12){if(mood<5&&chewTarget&&Math.random()<.38){mode='chew';actionT=0}else{mode='idle';nextGoal=now+rand(600,2300)}}
      else{const step=Math.min(dist,speed*dt);root.position.x+=dx/dist*step;root.position.z+=dz/dist*step;facePoint(dx,dz)}
    }
    if(mode==='greet'&&actionT>1.05){mode='walk';chooseGoal()}
    if(mode==='chew'&&actionT>2.6){mode='idle';nextGoal=now+700}
    const walking=mode==='walk'||mode==='run',speed=mode==='run'?14:9,phase=walkT*speed;
    cat.position.y=(walking?Math.abs(Math.sin(phase*2))*.035:Math.sin(walkT*2.1)*.012);
    cat.rotation.z=walking?Math.sin(phase)*.035:0;
    body.rotation.x=walking?Math.sin(phase)*.045:(mode==='chew'?Math.sin(actionT*18)*.20:Math.sin(walkT*1.3)*.012);
    body.scale.y=1+(walking?Math.abs(Math.sin(phase*2))*.025:0);
    headPivot.rotation.x=mode==='chew'?Math.sin(actionT*17)*.22:mode==='greet'?-.13+Math.sin(actionT*12)*.08:Math.sin(walkT*2.4)*.025;
    headPivot.rotation.y=(mode==='walk'||mode==='run')?-cat.rotation.y*.55+Math.sin(walkT*1.1)*.12:(mode==='greet'?Math.sin(actionT*8)*.16:Math.sin(walkT*.9)*.04);
    legs.forEach(l=>{const p=phase+l.phase, stride=walking?Math.cos(p)*.25:0,lift=walking?Math.max(0,Math.sin(p))*.12:0;l.hip.rotation.x=walking?Math.sin(p)*.38:(mode==='greet'&&l.front?Math.sin(actionT*9)*.42:0);l.knee.rotation.x=walking?Math.max(0,-Math.sin(p))*.42:0;l.hip.position.z=l.z+stride*.38;l.hip.position.y=.42+lift*.22});
    for(let i=0;i<tail.length;i++){const t=i/9,baseZ=-.86-t*.17;const sway=Math.sin(walkT*3.6-t*1.45)*(.12+t*.15)+(mood<=1?.10:0);const pointA=[Math.sin(walkT*3.6-t*1.45)*t*.15,.58-t*.12,baseZ],pointB=[Math.sin(walkT*3.6-(t+.11)*1.45)*(t+.11)*.15,.58-(t+.11)*.12,baseZ-.14];setSegmentBetween(tail[i],pointA,pointB);tail[i].rotation.z=sway*.12}
    if(mode==='emerge')cat.scale.setScalar(THREE.MathUtils.damp(cat.scale.x,.5,5,dt));
    if(mode==='greet')cat.rotation.z=Math.sin(actionT*15)*.06;
    if(mode==='chew')headPivot.rotation.z=Math.sin(actionT*16)*.10;
    renderer.render(scene,camera);
  }
  const ro=new ResizeObserver(resize);ro.observe(host);cat.visible=false;resize();renderer.render(scene,camera);raf=requestAnimationFrame(animate);
  function hitTest(clientX,clientY){if(!active)return false;const r=renderer.domElement.getBoundingClientRect(),p=new THREE.Vector3(root.position.x+cat.position.x,1.0,root.position.z+cat.position.z).project(camera),x=r.left+(p.x*.5+.5)*r.width,y=r.top+(-p.y*.5+.5)*r.height;return Math.abs(clientX-x)<66&&Math.abs(clientY-y)<62}
  return {wake,interact,setMood,chewAt,hitTest,destroy(){alive=false;cancelAnimationFrame(raf);ro.disconnect();scene.traverse(o=>{o.geometry?.dispose();if(Array.isArray(o.material))o.material.forEach(m=>m.dispose());else o.material?.dispose()});renderer.dispose();host.replaceChildren()}};
}
