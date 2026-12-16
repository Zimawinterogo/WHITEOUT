#!/usr/bin/env python3
"""Offline CPU viewport illustration based on actual cuboids and atlas (not AI artwork)."""
import json, math
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
import cv2
import numpy as np
ROOT=Path(__file__).resolve().parents[1]
FONTS=['/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf','/usr/share/fonts/truetype/liberation2/LiberationSans-Bold.ttf']
FONT=next((p for p in FONTS if Path(p).exists()),None)

def unit(a):return a/np.linalg.norm(a)

def render(name,view=(.8,.61,-.91), width=1350,height=1100, scale=45):
    data=json.loads((ROOT/'models'/f'{name}.bbmodel').read_text())
    atlas=np.array(Image.open(ROOT/'textures'/f'{name}_atlas.png').convert('RGB'))
    # light neutral background, subtle floor wash
    yy=np.arange(height,dtype=np.float32)[:,None,None]
    top=np.array([247,247,244],dtype=np.float32)[None,None,:]
    bottom=np.array([220,225,227],dtype=np.float32)[None,None,:]
    bg=np.broadcast_to(top*(1-yy/height)+bottom*(yy/height),(height,width,3)).copy().astype(np.uint8)
    cam=unit(np.array(view,dtype=float))
    right=unit(np.cross(cam,[0.,1.,0.])); up=unit(np.cross(right,cam)); focus=np.array([8.,7.75,8.]);
    # Fit bounding box with fixed coordinates relative to focus
    def proj(p):
        d=np.array(p,dtype=float)-focus
        return [width*.50+np.dot(d,right)*scale, height*.535-np.dot(d,up)*scale]
    # slight fake shadow ellipse on ground
    ellim=np.zeros((height,width),dtype=np.uint8)
    p=proj((8,0.0,8));
    cv2.ellipse(ellim,(int(p[0]),int(p[1]+15)),(300,75),0,0,360,90,-1)
    from scipy.ndimage import gaussian_filter
    alpha=gaussian_filter(ellim.astype(float)/255.,24)[:,:,None]
    bg=(bg.astype(float)*(1-.43*alpha)).astype(np.uint8)
    FACE_CORNERS={
      'north':lambda a,b:[(a[0],b[1],a[2]),(b[0],b[1],a[2]),(b[0],a[1],a[2]),(a[0],a[1],a[2])],
      'south':lambda a,b:[(b[0],b[1],b[2]),(a[0],b[1],b[2]),(a[0],a[1],b[2]),(b[0],a[1],b[2])],
      'east':lambda a,b:[(b[0],b[1],a[2]),(b[0],b[1],b[2]),(b[0],a[1],b[2]),(b[0],a[1],a[2])],
      'west':lambda a,b:[(a[0],b[1],b[2]),(a[0],b[1],a[2]),(a[0],a[1],a[2]),(a[0],a[1],b[2])],
      'up':lambda a,b:[(a[0],b[1],b[2]),(b[0],b[1],b[2]),(b[0],b[1],a[2]),(a[0],b[1],a[2])],
      'down':lambda a,b:[(a[0],a[1],a[2]),(b[0],a[1],a[2]),(b[0],a[1],b[2]),(a[0],a[1],b[2])]
    }
    NORMAL={'north':(0,0,-1),'south':(0,0,1),'east':(1,0,0),'west':(-1,0,0),'up':(0,1,0),'down':(0,-1,0)}
    faces=[]
    for e in data['elements']:
      a=e['from'];b=e['to'];
      for f,fdata in e['faces'].items():
        if np.dot(cam,NORMAL[f]) < .015:continue
        pts=FACE_CORNERS[f](a,b)
        centroid=np.mean(np.array(pts),axis=0)
        depth=np.dot(centroid,cam)
        uv=fdata['uv'];tx0,ty0,tx1,ty1=map(int,uv)
        tex=atlas[ty0:ty1,tx0:tx1,:]
        faces.append((depth,f,pts,tex,e['name']))
    faces.sort(key=lambda x:x[0]);
    # image painter with per-face perspective warp into local region
    for depth,f,verts,tex,label in faces:
       dest=np.float32([proj(p) for p in verts]);
       xmin=max(0,int(np.floor(dest[:,0].min()))-2);xmax=min(width,int(np.ceil(dest[:,0].max()))+3)
       ymin=max(0,int(np.floor(dest[:,1].min()))-2);ymax=min(height,int(np.ceil(dest[:,1].max()))+3)
       if xmax<=xmin or ymax<=ymin:continue
       w=xmax-xmin;h=ymax-ymin
       dest2=np.float32(dest-np.array([xmin,ymin],dtype=np.float32));hh,ww=tex.shape[:2]
       src=np.float32([[0,0],[ww-1,0],[ww-1,hh-1],[0,hh-1]])
       hmat=cv2.getPerspectiveTransform(src,dest2)
       warped=cv2.warpPerspective(tex,hmat,(w,h),flags=cv2.INTER_NEAREST,borderMode=cv2.BORDER_REPLICATE)
       mask=np.zeros((h,w),dtype=np.uint8);cv2.fillConvexPoly(mask,dest2.astype(np.int32),255,lineType=cv2.LINE_AA)
       # per face lighting from neutral studio, AO darkens lower faces
       lighting={'up':1.13,'north':.91,'south':.73,'east':.77,'west':.87,'down':.6}[f]
       warped=np.clip(warped.astype(np.float32)*lighting,0,255).astype(np.uint8)
       # alpha blend
       aa=mask[:,:,None].astype(np.float32)/255
       bg[ymin:ymax,xmin:xmax]=np.uint8(warped*aa+bg[ymin:ymax,xmin:xmax]*(1-aa))
       # outline cube edges dark translucent for voxel look
       cv2.polylines(bg,[dest.astype(np.int32)],True,(52,56,58),1,lineType=cv2.LINE_AA)
    return Image.fromarray(bg)

def compose(model):
    name='old_generator' if model=='old' else 'new_generator'
    canvas=Image.new('RGB',(1670,1060),'#eceeed');draw=ImageDraw.Draw(canvas)
    hero=render(name,(.86,.65,-1.02),1000,880,40)
    front=render(name,(0,.18,-1),610,490,24)
    side=render(name,(1,.20,0),610,490,24)
    canvas.paste(hero,(-10,92));canvas.paste(front,(1030,50));canvas.paste(side,(1030,565))
    draw=ImageDraw.Draw(canvas)
    draw.rectangle((1030,0,1035,1060),fill='#c3c9cc')
    fn=ImageFont.truetype(FONT,46) if FONT else ImageFont.load_default()
    f2=ImageFont.truetype(FONT,25) if FONT else ImageFont.load_default()
    draw.text((48,38),'OLD / AGED GENERATOR' if model=='old' else 'NEW / RED GENERATOR',fill='#24303b',font=fn)
    draw.text((1054,64),'FRONT VIEW',font=f2,fill='#24303b')
    draw.text((1054,580),'SIDE VIEW',font=f2,fill='#24303b')
    draw.text((55,1005),'ACTUAL BLOCKBENCH GEOMETRY + PIXEL ATLAS    •    16 × 16 × 16',font=f2,fill='#536069')
    p=ROOT/'previews'/f'{name}_actual_model.png';canvas.save(p,optimize=True)
    print('preview',p)
    return canvas

if __name__=='__main__':
 for m in ('new','old'): compose(m)
