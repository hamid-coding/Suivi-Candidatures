const fs=require("fs"),vm=require("vm"),assert=require("assert");
const html=fs.readFileSync(__dirname+"/../android/assets/index.html","utf8"),code=html.match(/<script>([\s\S]*?)<\/script>/)[1],seed=fs.readFileSync(__dirname+"/../android/assets/seed.json","utf8");
class Element{
 constructor(tag="div"){this.tag=tag;this.children=[];this.style={};this.dataset={};this.textContent="";this.className="";this.attributes={};this.value="";this.classList={toggle:(c,v)=>{let a=new Set(this.className.split(" "));if(v)a.add(c);else a.delete(c);this.className=[...a].join(" ");},add:c=>this.classList.toggle(c,true),remove:c=>this.classList.toggle(c,false)};}
 append(...c){this.children.push(...c);} replaceChildren(...c){this.children=c;} setAttribute(k,v){this.attributes[k]=v;}
}
const ids={};for(const name of ["main","dataButton","overlay","formCategory","formTitle","formFields","closeForm","deleteRecord","cancelForm","saveRecord","notice"])ids[name]=new Element();
const nav=["dashboard","categories","data"].map(t=>{let b=new Element("button");b.dataset.tab=t;return b;});
function search(el,id){if(el?.id===id)return el;for(const child of el.children||[]){let k=search(child,id);if(k)return k;}return null;}
function getElementById(id){return ids[id]||Object.values(ids).map(x=>search(x,id)).find(Boolean);}
const calls=[];let stored=seed;
const context={Date,Intl,console,setTimeout:()=>1,clearTimeout:()=>{},window:{scrollTo(){},confirm(){return true;},prompt(){return "Stage renommé";},CandidaturesAndroid:{loadRecords:()=>stored,storeRecords:s=>{stored=s;calls.push("saved");return true;},exportFile:(...args)=>calls.push(args),selectBackup:()=>calls.push("restore"),openLink:u=>calls.push(u)}},document:{createElement:t=>new Element(t),getElementById,querySelectorAll:()=>nav}};
vm.createContext(context);vm.runInContext(code,context);
function run(s){return vm.runInContext(s,context);}
assert.equal(run("allRecords().length"),0);
assert.equal(run("CATS.length"),1);assert.equal(run("CATEGORY.General.title"),"Général");
run("addApplication()");assert.equal(run("editing.cat"),"General");assert(getElementById("f_poste"));run("closeEdit()");
assert(run("createCategory('Stage','General')"));const stageId=run("tab");
context.stageId=stageId;run("setTab('categories');renameCategory(stageId)");assert.equal(run('CATEGORY[stageId].title'),"Stage renommé");
run("removeEmptyCategory(stageId)");assert.equal(run("CATS.length"),1);
run("addInterview()");
assert.equal(run("CATS.length"),1);assert.equal(run("editing.pendingCategory.template"),"Entretien");
run("closeEdit()");assert.equal(run("CATS.length"),1);
assert(run("createCategory('École','Ecole')"));
assert.equal(run("CATS.length"),2);assert.equal(run("CATEGORY[tab].title"),"École");
assert(!run("createCategory('école','General')"));
run("setTab('dashboard');addInterview()");
const cat=run("editing.cat");
getElementById("f_entreprise").value="Entreprise fictive";
getElementById("f_date").value="2026-12-28";getElementById("f_mail").value="test@example.invalid";
getElementById("f_date_entretien").value="2027-01-05";
getElementById("notes").value="Test temporaire";ids.saveRecord.onclick();
assert.equal(run("allRecords().length"),1);
assert.equal(JSON.parse(stored).categories.length,3);
run("setTab(model.categories.find(c=>c.template==='Entretien').id);openEdit(tab,model.records[tab][0].id)");
getElementById("f_entreprise").value="Entreprise modifiée";ids.saveRecord.onclick();
run("load();render()");
assert.equal(run("model.records[tab][0].fields.entreprise"),"Entreprise modifiée");
assert.equal(run("model.records[tab][0].notes"),"Test temporaire");
assert.equal(run("model.records[tab][0].fields.date"),"2026-12-28");assert.equal(run("model.records[tab][0].fields.mail"),"test@example.invalid");assert.equal(run("model.records[tab][0].fields.date_entretien"),"2027-01-05");
assert(run("upcoming(model,'2026-12-28').length===1"));
const backup=stored;
run("openEdit(tab,model.records[tab][0].id)");ids.deleteRecord.onclick();
assert.equal(run("allRecords().length"),0);
context.window.restoreNative(backup);assert.equal(run("allRecords().length"),1);
assert.equal(run("CATS.length"),3);
run("setTab('data')");assert.equal(run("tab"),"data");
const legacy={version:1,records:{Etat:[],Prive:[],Ecole:[],Entretien:[{id:'old-interview',fields:{entreprise:'Test legacy',premier_appel:'2026-12-20',premier_entretien:'2027-01-05'},links:{},notes:'ancienne note',manualStatus:''}]}};
context.window.restoreNative(JSON.stringify(legacy));assert.equal(run("CATS.length"),4);assert.equal(run("model.records.Entretien[0].fields.date_entretien"),"2027-01-05");assert(run("model.records.Entretien[0].notes.includes('1er appel : 2026-12-20')"));
const bad={version:1,categories:[{id:'__proto__',title:'Danger',template:'General'}],records:{fake:[]}};
context.window.restoreNative(JSON.stringify(bad));assert.equal(run("CATS.length"),4);
const manifest=fs.readFileSync(__dirname+"/../android/AndroidManifest.xml","utf8");
const java=fs.readFileSync(__dirname+"/../android/src/com/hamid/suivicandidatures/MainActivity.java","utf8");
assert(!manifest.includes("uses-permission"));assert(manifest.includes('allowBackup="false"'));
assert(java.includes("setBlockNetworkLoads(true)"));assert(java.includes('getSharedPreferences("suivi_candidatures",MODE_PRIVATE)'));
assert(!/xlsx|excel|BackupManager/i.test(java));assert(!/xlsx|excel/i.test(html));
console.log("PASS: user-defined categories, default only General, duplicate guard, local add/edit/reload/delete, legacy recovery, no network.");
