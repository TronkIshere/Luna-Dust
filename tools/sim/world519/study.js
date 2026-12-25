// node study.js [--full] [1|2|3|5]
const {base,simulate,csv}=require('./simulate');
const fs=require('node:fs');
const write=(file,rows)=>fs.writeFileSync(__dirname+'/'+file+'.csv',csv(rows));
const trips=[1,2,3,5];
const unrestricted={minimum:0,crowd:1,from:0,to:24,presence:0};
const selected=+process.argv[3];
if(!selected){
 const options={players:{loadByTrips:false,inFlight:false,opening:unrestricted,separate:false},
 departures:{inFlight:false,opening:unrestricted,separate:false},
 proposed:{}, no_inside:{inFlight:false}, no_hours:{opening:{...base.opening,to:24,from:0}},
 no_presence:{opening:{...base.opening,presence:0}}};
 const rows=[];
 for(const [rule,c] of Object.entries(options)) for(const n of [0,4,8,10,20,30,100])
 for(const tripsPerDay of trips){
   if(rule!=='proposed' && (n<10||n===20||!['players','departures'].includes(rule)&&tripsPerDay!==1))continue;
   if(n<base.opening.minimum&&tripsPerDay>1)continue;
   const row=simulate(n,'normal',{...base,...c,tripsPerDay},200);
   rows.push({rule,tripsPerDay,...row});
 }
 write('summary',rows);
 const recheck=[8,10].map(n=>({key:'entry',mult:.8,...simulate(n,'normal',{...base,entry:64},200)}));
 write('boundary',recheck);
 const duration=[];
 for(const n of [10,30,100])for(const minutes of [60,90,120])
  duration.push({minutes,...simulate(n,'normal',{...base,minutes},100)});
 write('duration',duration);
 const papers=[];
 for(const rule of ['all','board','credit'])for(const n of [8,10,20,30,100])for(const tripsPerDay of trips)
  papers.push({papers:rule,tripsPerDay,...simulate(n,'normal',{...base,papers:rule,tripsPerDay},200)});
 write('papers',papers);
}
if(process.argv.includes('--full'))for(const tripsPerDay of selected?[selected]:trips){
 const results=[];
 for(const n of [8,10,30,100])for(const key of Object.keys(base).filter(k=>typeof base[k]==='number'))for(const mult of [.8,1.2]){
  const c={...base,tripsPerDay,[key]:base[key]*mult};
  if(key==='oreCap')c[key]=Math.round(c[key]);
  results.push({tripsPerDay,key,mult,...simulate(n,'normal',c,16)});
 }
 write('sensitivity-'+tripsPerDay,results);
}
