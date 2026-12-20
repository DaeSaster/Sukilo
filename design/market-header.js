const letters='<span class="word">sukilo</span>';
const seal=`<svg class="seal" viewBox="0 0 100 100" aria-label="Fresh daily, Sukilo" fill="currentColor">
 <defs><path id="roundtext" d="M50 50m-37 0a37 37 0 1 1 74 0a37 37 0 1 1 -74 0"/></defs>
 <g stroke="currentColor" fill="none"><circle cx="50" cy="50" r="48" stroke-width="1.8"/><circle cx="50" cy="50" r="33" stroke-width="1.2"/></g>
 <text font-family="Tag,monospace" font-size="10.1" letter-spacing="1.2"><textPath href="#roundtext" textLength="232">FRESH DAILY ✦ SUKILO ✦ FRESH DAILY ✦ </textPath></text>
 <g stroke="currentColor" stroke-linecap="round" stroke-linejoin="round" stroke-width="2.7" fill="none">
 <path d="M34 44Q26 42 26 31Q38 31 41 37Q50 34 59 37Q65 30 75 31Q74 42 67 44Q79 69 50 70Q21 69 34 44Z"/>
 <ellipse cx="50" cy="57" rx="11.6" ry="7.7"/><path d="M46 56v2m8-2v2M41 45v1m18-1v1"/></g></svg>`;
const status=`<div class="devicebar" aria-hidden="true"><b>9:41</b><i></i><svg viewBox="0 0 68 16" width="63" height="16" fill="currentColor"><path d="M1 14V11H4V14ZM6 14V8H9V14ZM11 14V5H14V14ZM16 14V2H19V14ZM23 5Q32-2 41 5L32 15Z"/><rect x="46" y="3" width="19" height="10" fill="none" rx="2" stroke="currentColor"/><rect x="48" y="5" width="14" height="6" rx="1"/><path d="M66 6h2v4h-2z"/></svg></div>`;
function horizon(){
 let seed=77,rand=()=>((seed=(seed*1664525+1013904223)>>>0)/4294967296),a='';
 function ridge(x,y,w,h,dir,n){
  const low=y+h,mid=x+dir*w;
  let d=`M${x} ${y}`;
  for(let i=1;i<=25;i++)d+=`L${x+(mid-x)*i/25} ${y+h*i/25+rand()*2-1}`;
  d+=`L${x+dir*w*.04} ${low}L${x-dir*w*.035} ${y+h*.38}Z`;
  a+=`<path d="${d}" fill="#f3e9d4" stroke-width="1.1"/>`;
  for(let i=0;i<n;i++){
   const t=rand(),len=(1-t)*rand()*.86;
   let xx=x+(mid-x)*t,yy=y+t*h+rand()*2;
   a+=`<path d="M${xx.toFixed(1)} ${yy.toFixed(1)}l${(dir*w*len*(.51+rand()*.17)+rand()*1.8).toFixed(1)} ${(h*len).toFixed(1)}" stroke-width="${(.3+rand()*.6).toFixed(1)}" opacity="${(.4+rand()*.6).toFixed(1)}"/>`;
  }
 }
 for(const [x,y,w,h] of [[174,62,87,64],[315,23,125,105],[237,42,101,91],[372,74,109,60]]){
  a+=`<path d="M${x-w} ${y+h}L${x} ${y}L${x+w} ${y+h}" fill="#f2e9d5"/>`;
  ridge(x,y,w,h,-1,100);ridge(x,y,w,h,1,345);
 }
 let land='';
 for(let i=0;i<24;i++){
  let yy=(108+i*1.1).toFixed(1);
  land+=`<path d="M0 ${yy}q62 -${24-i*.35} 154 -${5-i*.35}T400 ${+yy-25}" stroke-width="${.3+rand()*.8}"/>`;
 }
 function palm(x,y,k,r){
  let leaves='';
  for(const [dx,dy] of [[-28,9],[-34,-5],[-27,-17],[-2,-23],[26,-19],[34,-2],[22,13],[-12,18]]){
   const cx=dx*.61,cy=dy*.6-11;
   leaves+=`<path d="M0 0Q${cx} ${cy} ${dx} ${dy}" stroke-width="1.5"/>`;
   for(let j=0;j<26;j++){
    const t=j/26,p=2*t*(1-t);
    leaves+=`<path d="M${(p*cx+t*t*dx).toFixed(1)} ${(p*cy+t*t*dy).toFixed(1)}l${(dx*.12).toFixed(1)} ${((1-t)*rand()*10+1).toFixed(1)}" stroke-width=".95"/>`;
   }
  }
  return `<g transform="translate(${x} ${y}) scale(${k}) rotate(${r})"><path fill="currentColor" d="M-3 73Q6 26 0 0Q9 34 2 73Z"/>${leaves}</g>`;
 }
 return `<svg class="vista" viewBox="0 0 400 130" fill="none" stroke="currentColor" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="195" cy="27" r="21" fill="var(--pink)" stroke="none"/>${a}<path fill="#f5edda" d="M0 108Q62 84 154 103T400 83V140H0Z"/>${land}
 <path d="M130 46q6 -2 11 3q2-6 8-7m-37 13q5 -1 8 3q2-5 6-5m30-33q5 0 7 3q1-4 6-5" stroke-width="1.6"/>
 ${palm(81,56,.8,8)}${palm(39,75,.54,-9)}${palm(371,47,.97,-12)}</svg>`;
}
const vista=horizon();
const swash=`<svg width="104" height="10" viewBox="0 0 104 10" fill="none" stroke="var(--pink)" stroke-width="2.5" stroke-linecap="round" aria-hidden="true"><path d="M3 7Q32 1 99 3Q59 3 34 8"/></svg>`;
const header=(name,action='')=>{
 const full=(s.page===0&&edit===null)||s.page===3;
 const caption=s.page===0?'Presyong suki!':'Salamat, suki!';
 const today=format(Date.now(),{month:'short',day:'numeric',year:'numeric'});
 const tabs='<div class="folder">'+btn('page-0','Price list','','aria-pressed="'+(s.page===0)+'"')+btn('page-3','Sales log','','aria-pressed="'+(s.page===3)+'"')+'</div>';
 const banner=full?`<div class="banner"><div>${letters}<div class="tagline">MARKET DAYBOOK</div></div>${seal}</div><div class="landscape">${vista}<div class="script">${caption}${swash}</div>${tabs}</div>`:`<div class="mini">${letters}<span>${today}</span></div>`;
 return status+`<div class="head ${full?'full':''}">${banner}<div class="title between"><h2>${name}</h2>${action}</div></div>`;
};
