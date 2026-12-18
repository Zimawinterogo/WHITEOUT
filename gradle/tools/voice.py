"""Offline voice compiler. External adapter reads UTF-8 stdin, writes WAV to argv[1]."""
import argparse, json, re, hashlib, subprocess, sys, tempfile, wave, time, shlex
from pathlib import Path
g=Path(__file__).resolve().parents[1]
j=g/'src/main/java/dev/whiteout/power'
r=g/'src/main/resources/assets/whiteout'
registry=g/'tools/voice.json'
def read(p):return p.read_text(encoding="utf8")
def dump(p,v):
    p.write_text(json.dumps(v,ensure_ascii=False,indent=2)+"\n",encoding="utf8")
def sha(t):return hashlib.sha256(t.encode()).hexdigest()
def collect():
    rows={}
    def add(t,c,event,key=None):
        if not re.search('[а-яА-Я]',t) or t in rows:return
        h=sha(t)
        key=key or "signal_"+h[:16]
        rows[t]=dict(id=key,text=t,character=c,emotion="тревога" if "!" in t else "сдержанно",
            cycle_or_event=event,audio_path="sounds/story/"+key+".ogg",status="missing",text_hash=h)
    lake=read(j/"LakeDialogueLines.java")
    ids=dict(re.findall(r'(\w+)="(lake_\w+)"',lake))
    for k,t in re.findall(r'new Entry\((\w+),"([^"]+)"',lake):add(t,"Я","1",ids[k])
    for s in read(j/'SignalScript.java').splitlines():
        for c,t in re.findall(r'(?:use|reach)\("[^"]+","[^"]+","([^"]+)","([^"]+)"',s):add(t,c,s.split('case ')[1].split('-')[0])
        for k,t in re.findall(r'\{"(\d+_[AB])","([^"]+)"',s):add(t,'Журнал','clue',k.lower())
    for s in read(j/'Investigation.java').splitlines():
        if 'case ' in s:cycle=s.split('case ')[1].split()[0]
        if 'new Task(' in s:add(s.split('"')[-2],'Я',cycle)
    for s in read(j/'SignalStory.java').splitlines():
        if re.search(r'\b(line|say|repeat|inspect|remember|recording)\(',s):
            literals=[x for x in re.findall(r'"([^"]+)"',s) if re.search('[А-Яа-я]',x)]
            for t in literals[1:]:
                if len(t)>5 and t not in ("Громкоговоритель","Динамик","Телевизор"):add(t,literals[0],"detour" if 'углём' in s or 'запас смены' in s else 'signal')
    for t in re.findall(r'Items?\.\w+,"([^"]+)"|PowerDevices\.\w+,"([^"]+)"',read(j/'SupplyCache.java'))[:2]:add(''.join(t),'Записка','cache')
    for i,t in enumerate(re.findall(r'pages\[\d\].*?value="([^"]+)"',read(g.parent/'docs/handoff/signal-world.py'))):add(t,"Книга","book","book_7_"+str(i+1))
    story=read(j/'SignalStory.java')
    for t in re.findall(r'->"([^"]+)"',story.split('String reminder=switch(from)')[1].split('};')[0]):add(t,"Я","reminder")
    for t in re.findall(r'new Task[(][0-9,]+"([^"]+)"',read(j/'Investigation.java')):add(t,'Я','reminder')
    for t in re.findall(r'"([^"]+[.])"',story.split('original("reply"')[1].split(';')[0]):add(t,"Напарник","reply")
    return list(rows.values())

def main():
    a=argparse.ArgumentParser()
    for name in ("id","character","category","adapter","model"):a.add_argument("--"+name)
    a.add_argument("--demo",type=Path)
    a.add_argument("--delay",type=float,default=0)
    for name in ("generate","refresh","check"):a.add_argument("--"+name,action="store_true")
    o=a.parse_args()
    old={x["id"]:x for x in json.loads(read(registry))} if registry.exists() else {}
    rows=collect() if o.refresh or not old else list(old.values())
    selected=[]
    for v in rows:
        prev=old.get(v['id'],{})
        if prev.get("text_hash")==sha(v['text']):v.update(prev)
        if sha(v["text"])!=v["text_hash"] or not (r/v["audio_path"]).exists():v["status"]="missing"
        v["text_hash"]=sha(v["text"])
        if o.demo:
            if v['id'] not in ('lake_11_thermos','lake_10_glass_finale','lake_12_tracks','book_7_1') and not v['text'].startswith('18:40.'):continue
        if o.id and v["id"]!=o.id or o.category and v["cycle_or_event"]!=o.category or o.character and v["character"]!=o.character:continue
        if v["status"]!="ready":selected.append(v)
    print(len(rows),"total",len(selected),"pending",sum(len(v["text"]) for v in selected),"characters")
    if o.refresh:dump(registry,rows)
    if o.check and selected:sys.exit(1)
    if not o.generate:return
    import imageio_ffmpeg
    if o.model:
        from piper_tts import PiperVoice
        voice=PiperVoice.load(o.model)
    elif not o.adapter:a.error("supply --model or --adapter")
    def save():
        ready=[v for v in rows if v["status"]=="ready"]
        sounds={k:v for k,v in json.loads(read(r/"sounds.json")).items() if not k.startswith("story.")}
        for v in ready:sounds["story."+v["id"]]={"sounds":["whiteout:story/"+v["id"]]}
        dump(r/"sounds.json",sounds)
        dump(r/"voice_index.json",{v["text"]:{"id":v["id"],"ticks":v["ticks"]} for v in ready})
        dump(registry,rows)
    if not o.demo:save()
    with tempfile.TemporaryDirectory() as tmp:
        wav=Path(tmp)/"line.wav"
        for v in selected:
            out=o.demo/(v["id"]+".ogg") if o.demo else r/v["audio_path"]
            out.parent.mkdir(parents=True,exist_ok=True)
            if o.demo and out.exists() and out.with_suffix(".sha").exists() and read(out.with_suffix(".sha"))==v['text_hash']:continue
            wav.unlink(missing_ok=True)
            if o.model:
                with wave.open(str(wav),"wb") as f:voice.synthesize_wav(v["text"],f)
            else:
                for attempt in range(4):
                    time.sleep(o.delay)
                    try:
                        subprocess.run([*shlex.split(o.adapter),str(wav)],input=v["text"].encode(),check=True,timeout=120)
                        break
                    except subprocess.SubprocessError:
                        if attempt==3:raise
                        time.sleep(2**attempt)
            with wave.open(str(wav)) as f:
                if not f.getnframes():raise ValueError(v["id"])
                v["ticks"]=int(20*f.getnframes()/f.getframerate())+5
            subprocess.run([imageio_ffmpeg.get_ffmpeg_exe(),"-v","error","-y","-i",str(wav),"-af","loudnorm=I=-18:TP=-2:LRA=7","-ac","1","-ar","24000","-c:a","libvorbis",str(out)],check=True)
            if o.demo:out.with_suffix(".sha").write_text(v["text_hash"])
            else:v["status"]="ready";save()
if __name__=="__main__":main()
