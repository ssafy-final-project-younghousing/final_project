(function(){
  /* 목차: 현재 위치의 묶음(A~D)을 강조하고, 전체 목차를 닫는다 */
  var tabs=[].slice.call(document.querySelectorAll('#navlist a[data-part]'));
  var parts=['a','b','c','d'].map(function(k){return document.getElementById('part-'+k)}).filter(Boolean);
  function mark(){
    var y=window.scrollY+140, cur=null;
    parts.forEach(function(p){ if(p.offsetTop<=y) cur=p.id.replace('part-',''); });
    tabs.forEach(function(a){ a.classList.toggle('on', a.getAttribute('data-part')===cur); });
  }
  window.addEventListener('scroll',mark,{passive:true}); mark();
  var toc=document.querySelector('details.toc');
  if(toc){
    toc.addEventListener('click',function(e){ if(e.target.tagName==='A') toc.removeAttribute('open'); });
    document.addEventListener('keydown',function(e){ if(e.key==='Escape') toc.removeAttribute('open'); });
    document.addEventListener('click',function(e){ if(toc.hasAttribute('open') && !toc.contains(e.target)) toc.removeAttribute('open'); });
  }
  /* 다이어그램 테마 */
  try{
    var dark=window.matchMedia&&window.matchMedia('(prefers-color-scheme: dark)').matches;
    var forced=document.documentElement.getAttribute('data-theme');
    if(forced) dark=(forced==='dark');
    var v=dark?{
      background:'#1c1c1e',primaryColor:'#0b2a4a',primaryTextColor:'#f5f5f7',primaryBorderColor:'#2997ff',
      lineColor:'#a1a1a6',secondaryColor:'#2c2c2e',tertiaryColor:'#111113',clusterBkg:'#111113',clusterBorder:'#3a3a3c',
      noteBkgColor:'#33260a',noteTextColor:'#f5f5f7',actorBkg:'#0b2a4a',actorBorder:'#2997ff',actorTextColor:'#f5f5f7',
      signalColor:'#a1a1a6',signalTextColor:'#f5f5f7',labelBoxBkgColor:'#2c2c2e',labelTextColor:'#f5f5f7',
      attributeBackgroundColorOdd:'#1c1c1e',attributeBackgroundColorEven:'#242426',edgeLabelBackground:'#1c1c1e'
    }:{
      background:'#ffffff',primaryColor:'#e8f2ff',primaryTextColor:'#1d1d1f',primaryBorderColor:'#0071e3',
      lineColor:'#6e6e73',secondaryColor:'#f5f5f7',tertiaryColor:'#fbfbfd',clusterBkg:'#f5f5f7',clusterBorder:'#d2d2d7',
      noteBkgColor:'#fff2dc',noteTextColor:'#1d1d1f',actorBkg:'#e8f2ff',actorBorder:'#0071e3',actorTextColor:'#1d1d1f',
      signalColor:'#6e6e73',signalTextColor:'#1d1d1f',labelBoxBkgColor:'#f5f5f7',labelTextColor:'#1d1d1f',
      attributeBackgroundColorOdd:'#ffffff',attributeBackgroundColorEven:'#f5f5f7',edgeLabelBackground:'#ffffff'
    };
    v.fontFamily='"Noto Sans KR",-apple-system,"Apple SD Gothic Neo",sans-serif';
    v.fontSize='14px';
    mermaid.initialize({startOnLoad:true,theme:'base',themeVariables:v,securityLevel:'loose',
      flowchart:{htmlLabels:true,curve:'basis'},sequence:{mirrorActors:false,wrap:true},er:{fontSize:14}});
  }catch(e){ /* mermaid 로드 실패 시 코드 블록이 그대로 보임 */ }
})();
