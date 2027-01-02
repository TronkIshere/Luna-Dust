// Half-hour clock. No network, player data or live game writes. See README.md.
const base = typeof document==='undefined'
  ? JSON.parse(require('node:fs').readFileSync(require('node:path').resolve(__dirname,
      require('node:fs').existsSync(__dirname+'/trial.json') ? 'trial.json'
      : '../../../server/service/src/main/resources/director/trial.json'), 'utf8').replace(/^\uFEFF/,''))
  : JSON.parse(document.getElementById('defaults').textContent);
const profiles = [[0,'quiet'],[10,'normal'],[30,'normal'],[100,'normal'],[100,'focus'],[100,'rush'],[100,'farm']];
function rng(seed){
  return ()=>{seed=(seed+0x6d2b79f5)|0;let v=Math.imul(seed^seed>>>15,1|seed);
    v^=v+Math.imul(v^v>>>7,61|v);return ((v^v>>>14)>>>0)/4294967296};
}
const ticks=h=>Math.round(h*2), mean=l=>l.length?l.reduce((a,b)=>a+b,0)/l.length:NaN;
// papers: 'all' (approved 519.1 study) gives every run a hunt paper. 'board' follows QuestContracts: one rotating
// six-hour hunt plus one outbreak hunt, each paid once per party. 'credit' also counts every boss win
// settled during an outbreak, with or without a paper. Pay does not change.
// The watch turns at 01, 07, 13 and 19 h in Ho Chi Minh City (00, 06, 12 and 18 UTC).
const watchAt=t=>Math.floor((t-2)/12);
function simulate(n,mode,c,reps=60,days=90,slots=1,detail=null) {
  const papers=c.papers??'all';
  if(!['all','board','credit'].includes(papers))throw Error('Unknown paper rule');
  const runs=c.tripsPerDay??1, gate=c.opening, sparse=n<gate.crowd;
  if(!Number.isInteger(runs)||runs<1||runs>5||n%2)throw Error('Use 1–5 trips and an even population');
  const warm=48*21, end=warm+days*48, total=end+48*42;
  const win=[],loss=[],naturalWin=[],naturalLoss=[],duration=[];
  let openings=[0,0,0,0],occupied=0,overlap=0,cleared=0,unseen=0;
  for(let r=0;r<reps;r++){
    const random=rng(519+971*r+n), events=Array.from({length:48},()=>[]);
    const watchPaid=new Map();
    let next=0,serial=0,activeCount=0;
    const zones=Array.from({length:4},(_,id)=>({id,p:10+random()*55,start:-1,last:-1,ready:-1,
      result:'',cycle:0,paid:new Set(),won:false,cap:0,people:0,lastParty:-100,week:new Int32Array(7),trips:new Int32Array(7),s:1,recent:[],pending:[],window:0}));
    for(let t=0;t<total;t++){
      const k=t%48;
      if(!k){
        const day=(t/48)%7;
        for(const z of zones){
          let sum=0;for(const a of z.week)sum+=a;
          let load=0;for(const a of z.trips)load+=a;
          z.people=sum/7;z.s=Math.max(1,(c.loadByTrips!==false?load/7:z.people)/c.popBase);z.week[day]=0;z.trips[day]=0;z.day=day;
        }
        for(const e of events)e.length=0;
        for(let i=0;i<n/2;i++){
          const busy=[];
          let start=random()<.6?36+Math.floor(random()*12):Math.floor(random()*36);
          // Optional non-overlapping slots for the same party. A run lasts at most 2h.
          const reserve=at=>{
            if(c.separate===false)return at;
            for(let offset=0;offset<48;offset++){
              const u=(at+offset)%48;
              if(u<=44&&busy.every(time=>Math.abs(time-u)>=4)){busy.push(u);return u}
            }
            throw Error('No free slot');
          };
          start=reserve(start);
          events[start].push({choice:random(),pull:random(),delay:2+Math.floor(random()*3),
            veins:1+Math.floor(random()*5),type:random(),win:random()<.6,farmer:i<n/2*.3,first:true,party:i});
          // Repeated trips by the same party to the same zone.
          const one=events[start][events[start].length-1];
          for(let q=1;q<runs;q++){
            const at=random()<.6?36+Math.floor(random()*12):Math.floor(random()*36);
            events[reserve(at)].push({...one,delay:2+Math.floor(random()*3),veins:1+Math.floor(random()*5),
              type:random(),win:random()<.6,first:false});
          }
        }
      }
      for(const z of zones){
        const age=(t-z.last)/2;
        if(z.start>=0) z.p=Math.max(0,z.p-c.decay/z.cap);
        else {
          const pace=z.result==='win'&&age<c.graceHours?c.graceRate:
            z.result==='loss'&&age<c.scarHours?c.scarRate:1;
          z.p=Math.min(100,z.p+c.growth*(1-z.p/140)*pace/2);
        }
      }
      // Fixed stream across perturbations. Count participant departures separately from DAU.
      for(const a of events[k]){
        let z=zones[Math.floor(a.choice*4)];
        if(mode==='focus')z=zones[a.choice<.8?0:1+Math.floor((a.choice-.8)*15)];
        if(activeCount && (mode==='rush'&&a.pull<2/3 || mode==='farm'&&a.farmer))
          {const active=zones.filter(l=>l.start>=0);z=active[Math.floor(a.choice*active.length)];}
        z.lastParty=t;if(a.first)z.week[z.day]+=2;
        z.trips[z.day]+=2;
        const farming=mode==='farm'&&a.farmer;
        // First tick models all completed veins. Neither strikes nor team size multiply them.
        z.p=Math.min(100,z.p+c.ore*Math.min(c.oreCap,farming?5:a.veins)*(1-z.p/100)/z.s);
        // The outbreak paper first, then the rotating one if this region has it.
        const paper=z.start>=0&&!z.paid.has(a.party)?'outbreak'
          :watchAt(t)%4===z.id&&watchPaid.get(a.party)!==watchAt(t)?'watch':'';
        const counted=papers==='all'||z.start<0&&a.type<.2||paper;
        if(!farming&&a.win&&(counted||papers==='credit'))z.pending.push({party:a.party,paper,credit:!counted,watch:watchAt(t),at:t+(c.minutes?Math.round(c.minutes/30):a.delay),cycle:z.cycle,urgent:z.start>=0,
          rescue:z.start<0&&a.type<.2});
      }
      for(const z of zones){
        let hunt=0,aid=0,urgent=0;
        for(let j=z.pending.length-1;j>=0;j--){
          const a=z.pending[j];if(a.at>t)continue;
          z.pending.splice(j,1);
          if(a.paper==='watch'&&!a.rescue)watchPaid.set(a.party,a.watch);
          if(a.paper==='outbreak'&&a.cycle===z.cycle)z.paid.add(a.party);
          if(a.credit&&z.start<0)continue;
          if(a.cycle!==z.cycle)continue; // personal contract stands, no carry into another cycle
          if(a.urgent || (c.inFlight!==false && z.start>=0 && !a.rescue && a.at>=z.start))urgent++;else if(a.rescue)aid++;else hunt++;
        }
        if(aid+hunt+urgent){
          while(z.recent.length&&t-z.recent[0]>=ticks(c.recentHours))z.recent.shift();
          const s=z.start<0?z.s:z.window;
          let delta=c.rescue*aid/s;
          const count=hunt+urgent;
          // Equal share of the batch for simultaneous wins. No last-hit preference.
          for(let j=0;j<count;j++){
            delta+=(c.hunt*hunt/s+c.impact*urgent/Math.pow(s,c.exponent))/count/(1+c.repeat*z.recent.length);
            z.recent.push(t);
          }
          z.p=Math.max(0,z.p-delta*z.p/80);
          if(urgent)z.won=true;
        }
        if(z.start>=0){
          const age=t+1-z.start;
          const ok=age>=ticks(c.minHours)&&z.won&&z.p<=c.exit;
          if(ok||age>=z.cap){
            if(z.id===0&&z.start>=warm&&z.start<end){
              duration.push(age/2);if(ok)cleared++;
            }
            z.result=ok?'win':'loss';z.p=ok?c.winReset:c.lossReset;
            z.last=t+1;z.start=-1;z.ready=-1;z.cycle++;z.paid.clear();activeCount--;
            if(slots===1)next=t+1+ticks(c.globalPause);
          }
        }else if(z.p>=c.entry){if(z.ready<0)z.ready=t+1}
        else z.ready=-1;
      }
      const hour=(t+1)%48/2;
      const open=n>=gate.minimum && (sparse || (hour>=gate.from && hour<=gate.to));
      while(open&&activeCount<slots&&t+1>=next){
        let z=null;
        for(let i=0;i<4;i++){
          const a=zones[(i+r+serial)%4];
          if(sparse && gate.presence && t-a.lastParty>=ticks(gate.presence))continue;
          if(a.ready>=0&&a.start<0&&(!z||a.ready<z.ready))z=a;
        }
        if(!z)break;
        if(z.id===0&&z.last>=warm&&z.last<end){
          const gap=(t+1-z.last)/2,free=(z.ready-z.last)/2;
          (z.result==='win'?win:loss).push(gap);
          (z.result==='win'?naturalWin:naturalLoss).push(free);
          if(detail)detail.push([n,mode,r,z.cycle,z.result,z.last/2,z.ready/2,(t+1)/2,free,gap-free,gap]);
        }
        if(t+1>=warm && t+1<end)openings[z.id]++;
        z.start=t+1;z.ready=-1;z.won=false;z.window=z.s;
        z.cap=ticks(z.people<c.lowDAU?c.lowHours:c.maxHours);
        serial++;activeCount++;
      }
      if(t+1>=warm&&t+1<end){if(activeCount)occupied++;if(activeCount>1)overlap++}
      
    }
    const well=zones[0];if(well.start<0&&well.last>=warm&&well.last<end)unseen++;
  }
  const m=mean(win),l=mean(loss);
  return {n,mode,slots,reps,win_n:win.length,loss_n:loss.length,win_h:m,loss_h:l,ratio:m/l,
   ready_win_h:mean(naturalWin),ready_loss_h:mean(naturalLoss),ready_ratio:mean(naturalWin)/mean(naturalLoss),
   closed:duration.length,cleared,clear_pct:100*cleared/duration.length,mean_duration_h:mean(duration),
   any_region_pct:100*occupied/(days*48*reps),overlap_pct:100*overlap/(days*48*reps),unpaired:unseen,well:openings[0],temple:openings[1],cave:openings[2],grotto:openings[3]};
}
function csv(rows){
 return [Object.keys(rows[0]).join(','),...rows.map(a=>Object.values(a).map(x=>typeof x==='number'?!Number.isFinite(x)?'':+x.toFixed(4):x).join(','))].join('\n')+'\n';
}
if(typeof module!=='undefined')module.exports={simulate,base,csv};

if(typeof module!=='undefined' && require.main===module)require('./study.js');
