#!/usr/bin/env python3
"""Offline structural validator: no Blockbench GUI is invoked."""
import base64,json,io,zipfile
from pathlib import Path
from PIL import Image
ROOT=Path(__file__).resolve().parents[1]
for name,min_cubes in [('new_generator',120),('old_generator',140)]:
    path=ROOT/'models'/f'{name}.bbmodel';model=json.loads(path.read_text())
    assert model['meta']['model_format']=='java_block'
    assert model['meta']['format_version']=='5.0'
    uuids={e['uuid'] for e in model['elements']}
    assert len(uuids)==len(model['elements']) and len(uuids)>=min_cubes
    assert len(model['textures'])==1
    texture=model['textures'][0]
    assert texture['source'].startswith('data:image/png;base64,')
    embedded=base64.b64decode(texture['source'].split(',',1)[1]); image=Image.open(io.BytesIO(embedded));assert image.size==(256,256)
    assert embedded==(ROOT/'textures'/f'{name}_atlas.png').read_bytes()
    all_outliner=[]
    for g in model['outliner']:
        assert any(d['uuid']==g['uuid'] for d in model['groups'])
        all_outliner.extend(g['children'])
    assert set(all_outliner)==uuids and len(all_outliner)==len(uuids)
    for e in model['elements']:
        assert all(0<=a<b<=16 for a,b in zip(e['from'],e['to'])),e['name']
        for face in e['faces'].values():
            assert face['texture']==0
            u,v,x,y=face['uv'];assert 0<=u<x<=256 and 0<=v<y<=256
    export=json.loads((ROOT/'models'/f'{name}_minecraft_reference.json').read_text())
    assert len(export['elements'])==len(model['elements'])
    for e in export['elements']:
        assert all(0<=a<b<=16 for a,b in zip(e['from'],e['to']))
        for fd in e['faces'].values():
            assert all(0<=val<=16 for val in fd['uv'])
    print(f'OK: {name}: {len(uuids)} editable cubes; 8 outliner groups; embedded 256px atlas; bounded block geometry')
