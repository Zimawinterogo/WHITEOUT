"""Compare matching unmodified log samples; milliseconds are measured per render."""
from pathlib import Path
import sys
import statistics

SCENES = ['Лобби','Лес','Озеро','Дорога','КПП','Диспетчерская','Дом','Щиток','Лесопилка','Двор']

def read(path, corrected):
    result={}
    for line in path.read_text(encoding='utf8', errors='replace').splitlines():
        if ']: MATCH ' not in line:
            continue
        index,frames,fps,avg,p95,distance,fog,roof = line.split(']: MATCH ')[-1].split()
        i=int(index)
        assert i not in result and int(frames)>0
        if corrected and i in (5,6):
            assert roof=='true' and float(distance)>=24 and float(fog)<=.281, line
        if corrected and i==4:
            assert roof=='false' and float(distance)<10 and float(fog)>.90, line
        result[i]=tuple(map(float,(fps,avg,p95)))
    assert set(result)==set(range(len(SCENES))),path
    return result

def table(root):
    def fmt(values):
        return ' / '.join(f'{value:.2f}' for value in values)
    samples=[read(root/label/'out.log',label.endswith('45')) for label in ('plainSame03','plain45','bsl03','bsl45')]
    print('| Точка | 03 | 04.5 | 03 BSL | 04.5 BSL |')
    print('|---|---:|---:|---:|---:|')
    for i,title in enumerate(SCENES):
        print('| '+title+' | '+' | '.join(fmt(data[i]) for data in samples)+' |')
    print('| Медиана по точкам | '+' | '.join(fmt(map(statistics.median,zip(*data.values()))) for data in samples)+' |')

if __name__=='__main__':
    table(Path(sys.argv[1]))
