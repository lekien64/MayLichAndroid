(()=>{
 const dataFiles=new Map(),listeners={},backs=[];let seq=0,backupResolve=null;
 const bridge=window.AndroidBridge;
 const storage={get(key,fallback=null){try{const v=localStorage.getItem(key);return v===null?fallback:JSON.parse(v)}catch(_){return fallback}},set(key,value){const raw=JSON.stringify(value);localStorage.setItem(key,raw);try{bridge?.storeValue(key,raw)}catch(_){}return value},remove(key){localStorage.removeItem(key);try{bridge?.removeValue(key)}catch(_){}}};
 try {
  const nativePet=bridge?.getStoredValue?.("petState");
  if(nativePet) {
   const incoming=JSON.parse(nativePet),local=JSON.parse(localStorage.getItem("petState")||"null");
   if(!local||Number(incoming.lastInteraction||0)>Number(local.lastInteraction||0)) localStorage.setItem("petState",nativePet);
  }
 } catch(_) {}
 const AG={sdk:1,app:{id:'vn.maylich.calendar',name:'Mây Lịch'},storage,permissions:{async query(name){return name==='network'?'granted':'denied'},async request(name){return name==='network'}},device:{haptic(kind){try{bridge?.haptic(kind||'light')}catch(_){}}},fs:{
  pick({accept='*/*',multiple=false}={}){return new Promise(resolve=>{const input=document.createElement('input');input.type='file';input.accept=accept;input.multiple=multiple;input.style.display='none';document.body.appendChild(input);window.__nativeFilePickerActive=true;input.onchange=async()=>{window.__nativeFilePickerActive=false;const files=[...input.files].map((file)=>({file,path:'picked-'+(++seq),name:file.name}));for(const x of files)dataFiles.set(x.path,await x.file.text());input.remove();resolve(files.map(({path,name})=>({path,name}))) };input.click()})},
  async read(path){if(!dataFiles.has(path))throw new Error('Không tìm thấy tệp đã chọn');return dataFiles.get(path)},
  async pickFolder(){return {path:'MayLichBackups'}},
  write(path,content){return new Promise((resolve,reject)=>{if(!bridge?.saveBackup){reject(new Error('Không thể lưu tệp trên thiết bị này'));return}backupResolve={resolve,reject};bridge.saveBackup(String(path).split('/').pop(),String(content))})}
 },on(name,fn){(listeners[name]??=[]).push(fn)},onBack(fn){backs.push(fn)},_handleBack(){for(let i=backs.length-1;i>=0;i--)try{if(backs[i]())return true}catch(_){}return false},_pause(){for(const f of listeners.pause||[])try{f()}catch(_){}},_resume(){window.__nativeFilePickerActive=false;for(const f of listeners.resume||[])try{f()}catch(_){}}};
 window.AntiGem=AG;window.NativeFiles={backupResult(ok,message){if(!backupResolve)return;const p=backupResolve;backupResolve=null;ok?p.resolve():p.reject(new Error(message||'Không lưu được tệp'))}};
 window.addEventListener('visibilitychange',()=>document.hidden?AG._pause():AG._resume());
 window.addEventListener('keydown',e=>{if(e.key==='Escape'||e.key==='Backspace'){for(let i=backs.length-1;i>=0;i--)if(backs[i]())break}});
})();
