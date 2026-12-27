"""Makes the app's icons from the picture that heist.desktop.Icon draws: icon.py picture.png"""
import sys,os
from PIL import Image,ImageDraw
R=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../android/res'); full=Image.open(sys.argv[1]).convert('RGB'); n=full.width
c=int(n*.20); near=full.crop((c,c,n-c,n-c)).resize((768,768),Image.LANCZOS)
# older phones show the icon as it is: a piece of film with a dark border and round corners
old=Image.new('RGBA',(768,768)); m=Image.new('L',(768,768)); d=ImageDraw.Draw(m); d.rounded_rectangle((12,12,756,756),150,fill=255); old.paste(near,(0,0),m)
for k,f in (('mdpi',1),('hdpi',1.5),('xhdpi',2),('xxhdpi',3),('xxxhdpi',4)):
    q=f'{R}/mipmap-{k}'; os.makedirs(q,exist_ok=True); full.resize((int(108*f),)*2,Image.LANCZOS).save(q+'/icon_back.png'); old.resize((int(48*f),)*2,Image.LANCZOS).save(q+'/icon.png')
