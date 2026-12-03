const E=[["Алматы","Шу",340],["Шу","Тараз",160],["Тараз","Шымкент",160],["Шымкент","Түркістан",160],["Түркістан","Қызылорда",480],["Шу","Қарағанды",760],["Қарағанды","Астана",230],["Астана","Көкшетау",290],["Қызылорда","Астана",1000]];
const N=16,G={};
E.forEach(([a,b,d])=>{(G[a]=G[a]||[]).push([b,d]);(G[b]=G[b]||[]).push([a,d])});
const S=Object.keys(G),key=(a,b)=>[a,b].sort().join("-"),$=id=>document.getElementById(id);
const ld=(k,d)=>{try{return JSON.parse(localStorage.getItem(k))||d}catch(e){return d}};
const sv=(k,v)=>{try{localStorage.setItem(k,JSON.stringify(v))}catch(e){}};
let sold=ld("ktzh_sold",null);
if(!sold){sold=Array.from({length:N+1},()=>[]);E.forEach(([a,b])=>{for(let i=0;i<5;i++)if(Math.random()<.35)sold[1+Math.floor(Math.random()*N)].push(key(a,b))});sv("ktzh_sold",sold)}
let tickets=ld("ktzh_tk",[]);
const price=km=>Math.round(km*8),segs=r=>r.slice(1).map((s,i)=>key(r[i],s));
function dijkstra(a,b){const d={},p={},v=new Set();S.forEach(s=>d[s]=Infinity);d[a]=0;
while(true){let u=null;S.forEach(s=>{if(!v.has(s)&&(u===null||d[s]<d[u]))u=s});
if(u===null||d[u]===Infinity)break;v.add(u);if(u===b)break;
G[u].forEach(([n,w])=>{if(d[u]+w<d[n]){d[n]=d[u]+w;p[n]=u}})}
if(d[b]===Infinity)return null;const r=[b];while(r[0]!==a)r.unshift(p[r[0]]);return{r,km:d[b]}}
function fill(id,val){const s=$(id);if(!s)return;S.forEach(x=>s.add(new Option(x,x)));s.value=val}
const P=[["index.html","Басты бет"],["route.html","Маршрут"],["schedule.html","Кесте"],["tickets.html","Билеттер"]];
const here=location.pathname.split("/").pop()||"index.html";
$("nav").innerHTML='<a class="logo" href="index.html">trainy<i></i>kz</a>'+P.slice(1).map(([h,t])=>`<a href="${h}"${h===here?' class="on"':""}>${t}</a>`).join("")+'<a class="btn" href="tickets.html">Кіру</a>';
$("foot").textContent="ҚТЖ · Бекзат, Еркебулан";
