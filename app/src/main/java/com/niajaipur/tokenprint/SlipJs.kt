package com.niajaipur.tokenprint

object SlipJs {
    val HOOK: String = """(function(){
if(window.__niaHook2)return;window.__niaHook2=true;
var origPrint=window.print;
var FONT='"Noto Sans Devanagari","Noto Sans",Roboto,Arial,sans-serif';
function T(id){var e=document.getElementById(id);return e?(e.textContent||'').trim():'';}
function loadImg(src){return new Promise(function(res){if(!src)return res(null);var i=new Image();i.onload=function(){res(i);};i.onerror=function(){res(null);};i.src=src;});}
function wrap(ctx,t,maxW){
 var out=[],words=String(t).split(/\s+/),line='';
 words.forEach(function(w){
  var test=line?line+' '+w:w;
  if(ctx.measureText(test).width<=maxW){line=test;}
  else{
   if(line)out.push(line);
   line=w;
   while(ctx.measureText(line).width>maxW&&line.length>1){
    var k=line.length-1;
    while(k>1&&ctx.measureText(line.substring(0,k)).width>maxW)k--;
    out.push(line.substring(0,k));line=line.substring(k);
   }
  }
 });
 if(line)out.push(line);
 return out;
}
async function build(){
 try{if(document.fonts&&document.fonts.ready)await document.fonts.ready;}catch(e){}
 var W=576,P=10;
 var c=document.createElement('canvas');c.width=W;c.height=2600;
 var ctx=c.getContext('2d');
 ctx.fillStyle='#fff';ctx.fillRect(0,0,W,c.height);
 ctx.fillStyle='#000';ctx.strokeStyle='#000';ctx.textBaseline='top';
 var y=P;
 function font(sz){ctx.font='700 '+sz+'px '+FONT;}
 function center(t,sz,gap){
  if(!t)return;font(sz);ctx.textAlign='center';
  wrap(ctx,t,W-2*P).forEach(function(l){ctx.fillText(l,W/2,y);y+=Math.round(sz*1.3);});
  y+=gap||0;
 }
 function hline(dash){ctx.save();ctx.lineWidth=2;ctx.setLineDash(dash||[6,4]);ctx.beginPath();ctx.moveTo(P,y);ctx.lineTo(W-P,y);ctx.stroke();ctx.restore();}
 var logoEl=document.querySelector('#slip img.print-logo');
 var logo=await loadImg(logoEl?logoEl.src:'');
 var hosp=T('slip')?(document.querySelector('#slip .hosp')||{}).textContent||'':'';
 var hospHi=(document.querySelector('#slip .hosp-hi')||{}).textContent||'';
 var lw=logo?96:0,lh=logo?Math.round(lw*logo.naturalHeight/logo.naturalWidth):0;
 var tx0=P+(logo?lw+14:0),tmax=W-P-tx0;
 font(28);var l1=wrap(ctx,hosp.trim(),tmax);
 font(22);var l2=wrap(ctx,hospHi.trim(),tmax);
 var th=l1.length*36+l2.length*29,hh=Math.max(lh,th);
 if(logo)ctx.drawImage(logo,P,y+Math.round((hh-lh)/2),lw,lh);
 var ty=y+Math.round((hh-th)/2),cx=tx0+tmax/2;
 ctx.textAlign='center';
 font(28);l1.forEach(function(l){ctx.fillText(l,cx,ty);ty+=36;});
 font(22);l2.forEach(function(l){ctx.fillText(l,cx,ty);ty+=29;});
 y+=hh+8;hline();y+=10;
 var rep=T('rReprint');
 if(rep){font(26);var rw=Math.min(W-2*P,ctx.measureText(rep).width+30);ctx.lineWidth=3;ctx.strokeRect((W-rw)/2,y,rw,40);ctx.textAlign='center';ctx.fillText(rep,W/2,y+6);y+=52;}
 center('ONLINE REGISTRATION / \u0911\u0928\u0932\u093E\u0907\u0928 \u092A\u0902\u091C\u0940\u0915\u0930\u0923',22,8);
 var y0=y;y+=8;
 center(T('slip')?((document.querySelector('#slip .reg-box .lbl')||{}).textContent||'').trim():'',22,0);
 var tok=T('rToken'),sz=100;font(sz);
 while(sz>30&&ctx.measureText(tok).width>W-2*P-30){sz-=6;font(sz);}
 ctx.textAlign='center';ctx.fillText(tok,W/2,y);y+=Math.round(sz*1.15);
 center(T('rTime'),22,6);
 ctx.lineWidth=3;ctx.strokeRect(P,y0,W-2*P,y-y0);y+=12;
 var prioEl=document.getElementById('rPrioImg'),wrapEl=document.getElementById('infoWrap');
 var prio=(wrapEl&&wrapEl.classList.contains('has-prio')&&prioEl&&prioEl.src)?await loadImg(prioEl.src):null;
 var PS=prio?124:0,LW=185,vx=P+LW+8,vmax=W-P-PS-(prio?8:0)-vx;
 var ts=y;
 var rows=document.querySelectorAll('#slip .slip-table tr');
 for(var i=0;i<rows.length;i++){
  var r=rows[i];if(r.style.display==='none'||r.classList.contains('empty-row'))continue;
  var th_=r.querySelector('th'),td_=r.querySelector('td');
  var val=td_?(td_.textContent||'').trim():'';if(!val)continue;
  var lab=th_?(th_.textContent||'').trim():'';
  font(26);var vl=wrap(ctx,val,vmax);
  font(22);var ll=wrap(ctx,lab,LW);
  var n=Math.max(vl.length,ll.length),rh=n*34+10,yy=y+4;
  ctx.textAlign='left';
  font(22);ll.forEach(function(l,k){ctx.fillText(l,P,yy+k*29+3);});
  font(26);vl.forEach(function(l,k){ctx.fillText(l,vx,yy+k*34);});
  y+=rh;
  ctx.save();ctx.lineWidth=2;ctx.setLineDash([2,3]);ctx.beginPath();ctx.moveTo(P,y);ctx.lineTo(W-P-PS-(prio?8:0),y);ctx.stroke();ctx.restore();
 }
 if(prio){ctx.drawImage(prio,W-P-PS,ts+2,PS,PS);y=Math.max(y,ts+PS+6);}
 y+=10;
 var ns=((document.querySelector('#slip .next-step .short')||{}).textContent||'').trim();
 if(ns){
  font(22);ctx.textAlign='left';
  var nl=wrap(ctx,ns,W-2*P-20),nh=nl.length*29+16;
  ctx.save();ctx.lineWidth=2;ctx.setLineDash([6,4]);ctx.strokeRect(P,y,W-2*P,nh);ctx.restore();
  nl.forEach(function(l,k){ctx.fillText(l,P+10,y+8+k*29);});
  y+=nh+8;
 }
 var ft=((document.querySelector('#slip .print-foot')||{}).textContent||'').trim();
 if(ft){hline();y+=6;center(ft,20,0);}
 y+=P;
 var o=document.createElement('canvas');o.width=W;o.height=Math.min(y,c.height);
 var oc=o.getContext('2d');oc.fillStyle='#fff';oc.fillRect(0,0,W,o.height);oc.drawImage(c,0,0);
 return o.toDataURL('image/png');
}
window.print=function(){
 var pi=document.getElementById('printImg');
 if(window.Android&&Android.printImage){
  if(pi&&pi.src&&pi.src.indexOf('data:')===0){Android.printImage(pi.src);return;}
  if(document.getElementById('slip')){
   build().then(function(u){Android.printImage(u);}).catch(function(e){try{Android.printImage('');}catch(x){}});
   return;
  }
 }
 origPrint.call(window);
};
})();"""
}
