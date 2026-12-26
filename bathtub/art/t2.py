import sys
from people import *
s=Sheet(1150,560,1.6,3)
for i,w in enumerate(WHO):
    x=70+i*125
    person(s,w,Pose(),x,250)
    person(s,w,Pose(phase=.12+i*.1),x,520)
s.pen([(10,250),(1140,250)],1.5); s.pen([(10,520),(1140,520)],1.5)
s.image().save('/tmp/w/t2.png')
