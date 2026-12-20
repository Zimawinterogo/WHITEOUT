"""Extract sampled Minecraft FPS, never infer frame time from the capture interval."""
from pathlib import Path
from statistics import median
import re,sys
def read(tag):
 log=(Path('gradle/build')/tag/'out.log').read_text(encoding='utf8',errors='replace')
 return {int(i):int(f) for i,f in re.findall(r'C1FPS (\d+) (\d+)',log)}
base,preview,shader=map(read,['benchOld04','finalPlain04','finalBsl04'])
labels=['Озеро','Кроны','Радиовышка','Фонари','Лобби','КПП','Диспетчерская','Панорама','Лесопилка']
out=['# Контрольные замеры WHITEOUT 04','',
 'Minecraft 1.21.1 Fabric, 1280 × 720, графика без шейдеров, настройки погодных зон из авторского мира. В каждой точке считано одно значение счётчика Minecraft через 65 тиков после установки камеры. На исходной карте эти девять точек снимались с начала сеанса, на эталоне после первых пятнадцати видов. Порядок девяти точек одинаков, прогрев разный.','',
 '| Вид | 3.30.0, FPS | 3.31.0 preview, FPS |','|---|---:|---:|']
for i,label in enumerate(labels):out.append(f'| {label} | {base[i]} | {preview[i+15]} |')
out+=['',f'Медианы {median(base.values())} и {median(preview[i+15] for i in range(9))} FPS. Часто наблюдалось 75 FPS. Нельзя оценить запас производительности, редкие просадки и стоимость эффекта при обычном прохождении по таким коротким измерениям.','']
if shader:
 out+=[f'С BSL v10.1.3 на эталоне снято {len(shader)} показаний, минимум {min(shader.values())}, медиана {median(shader.values())}, максимум {max(shader.values())} FPS. Сопоставимого ряда BSL до изменений нет. Сырые значения в порядке съёмки — '+', '.join(map(str,shader.values()))+'.']
Path(sys.argv[1]).write_text('\n'.join(out)+'\n',encoding='utf8')
