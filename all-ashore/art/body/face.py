# the hero's face: public-domain anatomy, our own proportions
import numpy as np,mh
A='macrodetails/'
HERO={A+'caucasian-female-young':.42,A+'african-female-young':.58,
 A+'universal-female-young-averagemuscle-averageweight':.7,A+'universal-female-young-maxmuscle-averageweight':.3,
 'eyes/@-eye-scale-incr':1.25,'eyes/@-eye-height2-incr':.35,'eyes/@-eye-height1-incr':.2,'eyes/@-eye-corner1-up':.25,
 'head/head-diamond':.25,'head/head-angle-in':.0,'head/head-scale-vert-incr':.1,
 'cheek/@-cheek-bones-incr':.12,'cheek/@-cheek-volume-decr':.20,
 'chin/chin-bones-decr':.1,'chin/chin-width-decr':.45,'head/head-invertedtriangular':.45,'chin/chin-height-decr':.25,'head/head-age-decr':.2,'chin/chin-prominent-incr':.25,
 'nose/nose-hump-incr':.45,'armslegs/@-hand-fingers-length-incr':.35,'armslegs/@-hand-scale-decr':.25,'armslegs/@-hand-fingers-diameter-decr':.2,'nose/nose-width1-decr':.35,'nose/nose-width3-decr':.35,'nose/nose-volume-decr':.25,'nose/nose-point-up':.15,'nose/nose-scale-vert-incr':.1,'nose/nose-width2-incr':.05,
 'mouth/mouth-upperlip-volume-incr':.05,'mouth/mouth-lowerlip-volume-incr':.05,'mouth/mouth-cupidsbow-incr':.4,'mouth/mouth-scale-horiz-incr':.15,'mouth/mouth-scale-vert-decr':.25,
 'eyebrows/eyebrows-angle-up':.15,'eyebrows/eyebrows-trans-down':.25,'neck/neck-scale-horiz-decr':.35}
V0,VT,F,FT,G=mh.load()
def hero(expr=None,spec=None,extra=None):
    V=mh.morph(V0,spec or HERO)
    if extra:V=mh.morph(V,extra)
    if expr: V,T=mh.pose(V,mh.unit_rots(expr))
    return V
