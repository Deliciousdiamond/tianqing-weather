#!/usr/bin/env python3
from PIL import Image, ImageDraw, ImageFilter
import math

def vgrad(size, top, bottom):
    w,h=size; img=Image.new('RGB',(w,h)); px=img.load()
    for y in range(h):
        t=y/(h-1); c=tuple(int(round(top[i]+(bottom[i]-top[i])*t)) for i in range(3))
        for x in range(w): px[x,y]=c
    return img

def background(S, circular=False):
    bg=vgrad((S,S),(20,43,90),(33,103,156)).convert('RGBA')
    glow=Image.new('RGBA',(S,S),(0,0,0,0)); gp=glow.load()
    for y in range(S):
        for x in range(0,S,2):
            d=math.hypot((x-S*0.76)/S,(y-S*0.22)/S)
            a=int(max(0,(0.42-d)*440))
            if a>0:
                for xx in (x,min(x+1,S-1)): gp[xx,y]=(255,255,255,a)
    bg=Image.alpha_composite(bg,glow.filter(ImageFilter.GaussianBlur(S*0.07)))
    teal=Image.new('RGBA',(S,S),(0,0,0,0)); tp=teal.load()
    for y in range(S):
        t=max(0,(y-S*0.58)/(S*0.42)); a=int(95*t*t)
        for x in range(S): tp[x,y]=(42,188,210,a)
    bg=Image.alpha_composite(bg,teal)
    if circular:
        mask=Image.new('L',(S,S),0); ImageDraw.Draw(mask).ellipse([0,0,S-1,S-1],fill=255); bg.putalpha(mask)
    return bg

def foreground(S, silhouette=False, scale=1.0):
    layer=Image.new('RGBA',(S,S),(0,0,0,0)); d=ImageDraw.Draw(layer)
    # transform helper: centered scaling about canvas center
    def X(x): return S*(0.5+(x-0.5)*scale)
    def Y(y): return S*(0.5+(y-0.5)*scale)
    def L(v): return v*S*scale
    sun = (255,255,255,255) if silhouette else (255,214,106,255)
    ray = (255,255,255,255) if silhouette else (255,220,126,255)
    cloud = (255,255,255,255) if silhouette else (248,252,255,255)
    shadow = (255,255,255,0) if silhouette else (7,33,72,105)
    # sun glow
    cx,cy = X(0.638), Y(0.356)
    if not silhouette:
        for i in range(10,0,-1):
            rr=L(0.086+i*0.016); a=int(17*(11-i)/10)
            d.ellipse([cx-rr,cy-rr,cx+rr,cy+rr], fill=(255,226,150,a))
    # sun rays
    for k in range(8):
        ang=k*math.pi/4+math.pi/8
        r1=L(0.108); r2=L(0.139); w=max(2,int(L(0.027)))
        x1,y1=cx+math.cos(ang)*r1, cy+math.sin(ang)*r1
        x2,y2=cx+math.cos(ang)*r2, cy+math.sin(ang)*r2
        d.line([x1,y1,x2,y2], fill=ray, width=w)
        r=w/2
        d.ellipse([x1-r,y1-r,x1+r,y1+r],fill=ray); d.ellipse([x2-r,y2-r,x2+r,y2+r],fill=ray)
    rs=L(0.083)
    d.ellipse([cx-rs,cy-rs,cx+rs,cy+rs],fill=sun)
    # cloud group
    def cloud_at(ox, oy, color):
        cx0, cy0 = X(ox), Y(oy)
        def ell(rx, ry, r): d.ellipse([cx0+L(rx)-L(r), cy0+L(ry)-L(r), cx0+L(rx)+L(r), cy0+L(ry)+L(r)], fill=color)
        # base
        d.rounded_rectangle([cx0+L(-0.185), cy0+L(0.010), cx0+L(0.205), cy0+L(0.135)], radius=L(0.062), fill=color)
        ell(-0.120, -0.005, 0.092)
        ell(0.000, -0.070, 0.112)
        ell(0.155, 0.020, 0.086)
    cloud_at(0.478, 0.600, shadow)
    cloud_at(0.466, 0.582, cloud)
    return layer

def icon(S, silhouette=False, scale=1.0, circular=False):
    img=background(S, circular=False) if not silhouette else Image.new('RGBA',(S,S),(0,0,0,0))
    img=Image.alpha_composite(img, foreground(S, silhouette, scale))
    if circular:
        mask=Image.new('L',(S,S),0); ImageDraw.Draw(mask).ellipse([0,0,S-1,S-1],fill=255); img.putalpha(mask)
    return img

# preview full icon at legacy scale
full=icon(1080,False,1.08,False)
full.save('docs/icon-preview.png')
full.resize((512,512),Image.LANCZOS).save('docs/icon-512.png')
# adaptive foreground: safe-zone composition
foreground(1080,False,1.0).resize((432,432),Image.LANCZOS).save('app/res/mipmap-xxxhdpi/ic_launcher_foreground.png')
background(1080).resize((432,432),Image.LANCZOS).save('app/res/mipmap-xxxhdpi/ic_launcher_bg.png')
# legacy launcher icons
for name,px in [('mdpi',48),('hdpi',72),('xhdpi',96),('xxhdpi',144),('xxxhdpi',192)]:
    full.resize((px,px),Image.LANCZOS).save(f'app/res/mipmap-{name}/ic_launcher.png')
    circ=icon(px,False,1.05,True); circ.save(f'app/res/mipmap-{name}/ic_launcher_round.png')
# notification silhouette (white)
notif=icon(384,True,0.95,False).resize((96,96),Image.LANCZOS)
notif.save('app/res/drawable-xxhdpi/ic_stat_weather.png')
print('icons done')
