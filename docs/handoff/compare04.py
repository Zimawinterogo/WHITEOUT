"""Local comparison viewer. Copy game screenshots unmodified and keep paired cameras only."""
from pathlib import Path
import sys,shutil,json
root=Path(sys.argv[1]);shots=root/'shots';shots.mkdir(exist_ok=True)
titles=['Дорога к посту','КПП','Диспетчерская','Замёрзшее озеро','Антенная площадка','Дом рыбака','Еловый лес','Стартовый дом','Лесопилка','Барак','Вид с высоты','Мансарда','Радиовышка','Двор','Ступень перед КПП']
cameras=["8320 75 8398 0 11","8319 74 8422 -8 8","8237 73.4 8388 42 6","8327 83 8330 -71 19","8256 80 8262 143 -10","8401 75 8376 -22 7","8297 96 8363 134 28","8312 76 8325 175 8","8386 75 8411 37 7","8235 74 8396 175 8","8314 86 8395 -50 21","7833 68 8272 -10 -6","8380 82 8275 177 -40","8243 74 8392 119 1","8319 73 8415 -4 4"]
data=[]
for mode,old,new,count in [('BSL','shaderBefore04','finalBsl04',15),('Без шейдеров','before04','finalPlain04',11)]:
 for i in range(count):
  if i in (0,3,8,10,12):continue
  paths=[Path('gradle/build')/d/'screenshots'/('view%d.png'%i) for d in [old,new]]
  if not all(p.exists() for p in paths):continue
  names=[]
  for f in paths:
   dest=shots/(f.parents[1].name+'-'+f.name);shutil.copyfile(f,dest);names.append('shots/'+dest.name)
  data.append([mode,titles[i],cameras[i],*names])
for i,(title,camera) in enumerate(zip(['Озеро','Кроны','Радиовышка','Фонари','Мансарда','Пост вблизи','Стол смены','Панорама','Лесопилка · двор'],["8361 79 8344 -86 16","8280 119 8345 135 31","8379 101 8293 180 -9","8320 73 8416 175 3","7833 68 8272 -10 -6","8320 74 8422 -6 6","8237 73.4 8388 42 6","8320 115 8390 -34 38","8387 75 8418 80 6"])):
 paths=[Path('gradle/build')/d/'screenshots'/('view%d.png'%v) for d,v in [('benchOld04',i),('finalPlain04',15+i)]]
 if not all(p.exists() for p in paths):continue
 names=[]
 for f in paths:
  dest=shots/(f.parents[1].name+'-'+f.name);shutil.copyfile(f,dest);names.append('shots/'+dest.name)
 data.append(['Без шейдеров',title,camera,*names])
html="""<!doctype html><html lang="ru"><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>WHITEOUT · 04</title>
<style>*{box-sizing:border-box}body{margin:3vw auto;max-width:1280px;padding:0 16px;background:#10191f;color:#dae4e8;font:16px system-ui}header,nav,footer{display:flex;gap:10px;align-items:center;flex-wrap:wrap}header{justify-content:space-between}small,footer{color:#9db1bf}h1{font-weight:400;margin:.4em 0}button,a{font:inherit;background:#24333c;border:0;color:inherit;text-decoration:none;padding:8px 12px;border-radius:3px;cursor:pointer}button.on{background:#e0c397;color:#131a20}section{position:relative;aspect-ratio:16/9;margin:18px 0;overflow:hidden;background:#222}img{display:block;width:100%;position:absolute;inset:0}#bar{position:absolute;top:0;bottom:0;width:2px;background:white;left:50%}input{position:absolute;inset:0;width:100%;height:100%;opacity:0;cursor:ew-resize;margin:0}b{position:absolute;background:#11222ad9;top:12px;padding:6px 10px;font-size:14px}footer{margin-top:20px}</style>
<header><small>WHITEOUT　 /　 SOLO　 /　 04</small><nav id="modes"></nav></header><h1 id="title"></h1><small id="cam"></small>
<section><img id="after"><img id="before"><div id="bar"></div><b style="left:10px">До</b><b style="right:10px">После</b><input id="split" aria-label="Граница сравнения" type="range" value="50"></section>
<nav id="places"></nav><footer><a href="materials04.png">Материалы</a><a href="models04.png">Модели</a><a href="lobby04.png">Досье</a><a id="original">Открыть новый кадр</a>Погодные зоны отключены на обеих копиях. Перетащи границу на кадре. Снимки Minecraft, 1280 × 720.</footer>
<script>const data=DATA;let mode=data[0][0],place="КПП";const $=id=>document.getElementById(id)
function buttons(id,values,active,click){$(id).replaceChildren(...values.map(v=>{const b=document.createElement('button');b.textContent=v;b.className=v===active?'on':'';b.onclick=()=>{click(v);render()};return b}))}
function render(){let set=data.filter(r=>r[0]===mode),row=set.find(r=>r[1]===place)||set[0];place=row[1];buttons('modes',[...new Set(data.map(r=>r[0]))],mode,v=>mode=v);buttons('places',set.map(r=>r[1]),place,v=>place=v);$('title').textContent=place;$('cam').textContent='Камера　'+row[2];$('before').src=row[3];$('after').src=$('original').href=row[4]}
$('split').oninput=()=>{const x=$('split').value;$('bar').style.left=x+'%';$('before').style.clipPath='inset(0 '+(100-x)+'% 0 0)'};render();$('split').oninput()</script></html>"""
assert data
assert len({d[0] for d in data})==2
(root/'compare.html').write_text(html.replace('DATA',json.dumps(data,ensure_ascii=False)),encoding='utf8')
print(len(data),'pairs')
