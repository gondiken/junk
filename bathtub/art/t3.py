from things import *
s=Sheet(1150,1150,1.5,4)
for i,(n,f) in enumerate(CLUES.items()):
    for o in (0,1):
        y=20 if n in('lamp','picture','bird','lantern') else 145
        s.push(65+i*122,y+o*165+10); f(s,o); s.pop()
for i,sh in enumerate(('big','long','heel','small','bare')):
    s.push(110+i*215,370); prints(s,sh,6,'soot' if i%2 else 'wet'); s.pop()
for i,(n,f) in enumerate(THINGS.items()):
    s.push(65+(i%9)*125,510+(i//9)*138); f(s); s.pop()
s.image().save('/tmp/w/t3.png')
