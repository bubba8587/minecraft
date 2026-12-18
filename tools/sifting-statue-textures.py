#!/usr/bin/env python3
# dte:B16,C6
"""Totem of Sifting statue atlases (16x and 32x): the Totem of Growth statue atlases recoloured into the Sift's palette
(Minecraft Dungeons II): amber to red sculk, leaves to teal growth, blossom and gem eyes to soul blue. Agent-made,
listed in docs/art-todo.md.

  python3 tools/sifting-statue-textures.py
"""
import colorsys
from PIL import Image
R=str(__import__('pathlib').Path(__file__).resolve().parent.parent/'mods/bubbas_totems_artifacts/src/main/resources')+'/'
P16=R+'assets/bubbas_totems_artifacts/textures/block/'
P32=R+'resourcepacks/bubbas_totems_artifacts_32x/assets/bubbas_totems_artifacts/textures/block/'
SCULK=[(62,26,40),(120,52,72),(158,74,94),(190,100,118),(214,130,144),(234,164,170),(248,204,204)]
TEAL=[(22,58,62),(36,92,94),(56,132,130),(92,176,170),(146,212,204),(204,240,232)]
SOUL=[(58,104,146),(104,164,204),(164,212,236),(224,246,252)]
def cls(px):
    h,l,s=colorsys.rgb_to_hls(*[v/255 for v in px[:3]]); h*=360
    if 60<=h<170 and not (130<=h<170 and l>0.5): return 'teal'
    if 130<=h<170: return 'soul'
    if h>=280: return 'soul'
    return 'sculk'
def lum(px): return 0.299*px[0]+0.587*px[1]+0.114*px[2]
def ramp(r,t):
    t=min(max(t,0),1)*(len(r)-1); i=int(t); f=t-i
    if i>=len(r)-1: return r[-1]
    a,b=r[i],r[i+1]; return tuple(round(a[k]+(b[k]-a[k])*f) for k in range(3))
def snap(r,t):
    t=min(max(t,0),1); return r[min(len(r)-1,round(t*(len(r)-1)))]
RAMPS={'sculk':SCULK,'teal':TEAL,'soul':SOUL}
def convert(src,dst,smooth):
    im=Image.open(src).convert('RGBA'); px=im.load(); W,H=im.size
    rng={}
    for y in range(H):
        for x in range(W):
            p=px[x,y]
            if p[3]==0: continue
            c=cls(p); L=lum(p); lo,hi=rng.get(c,(999,-1)); rng[c]=(min(lo,L),max(hi,L))
    for y in range(H):
        for x in range(W):
            p=px[x,y]
            if p[3]==0: continue
            c=cls(p); lo,hi=rng[c]; t=(lum(p)-lo)/max(1,hi-lo)
            px[x,y]=ramp(RAMPS[c],t)+(p[3],)
    im.save(dst); return im
a=convert(P16+'totem_statue_growth.png',P16+'totem_statue_sifting.png',False)
b=convert(P32+'totem_statue_growth.png',P32+'totem_statue_sifting.png',False)
