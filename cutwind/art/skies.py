"""The six skies: pale, quiet sheets that the wind draws along. Usage: skies.py <assets folder>"""
import sys
from marble import *

T = 2.0


def sky(base, cols, seed, kind, veins=None):
    s = Sheet(base, seed, T)
    s.rain(34, cols, .035, .075)
    if veins: s.rain(60, veins, .006, .012)
    if kind == 'draw': s.tines('h', 1 / 7, .20, .05, both=True).sway('v', .035, 2)
    if kind == 'wave': s.tines('h', 1 / 6, .22, .045, both=True).sway('v', .05, 3).tines('h', 1 / 6, .10, .03, .08)
    if kind == 'long': s.tines('h', 1 / 9, .30, .05, both=True).sway('v', .06, 1).sway('v', .02, 3, 1.)
    if kind == 'swirl':
        s.tines('h', 1 / 5, .22, .06, both=True)
        for i, (x, y) in enumerate([(.2, .25), (.72, .6), (.25, 1.05), (.75, 1.4), (.3, 1.8)]): s.whirl(x, y, 3.2 * (-1) ** i, .17)
        s.sway('v', .03, 2)
    if kind == 'fan':
        s.tines('v', 1 / 6, .20, .045, both=True).tines('h', 1 / 5, .22, .05, both=True).sway('v', .03, 2)
    return s


SKIES = [
    sky('#f3ead8', ['#e9dcc4', '#c9d8dc', '#f1e4d3', '#e8c9bb', '#dbe4e2', '#f5eedf'], 3, 'draw', ['#a9bfc6']),
    sky('#e6efe6', ['#c4dcd4', '#e9eedd', '#b0cfcb', '#dbe8df', '#f0eddb', '#cfe2dc'], 5, 'wave', ['#8fb8b4']),
    sky('#f4eccf', ['#ecdca4', '#f5efd9', '#d5dbb0', '#f0e2b8', '#e9cf97', '#f6f0dc'], 8, 'long', ['#bdc28c']),
    sky('#ebe6ea', ['#d3cddb', '#eee9e6', '#c0c5d6', '#e4d9de', '#f0ecea', '#d0d5de'], 11, 'swirl', ['#a29fba']),
    sky('#f8e3cf', ['#f3cba9', '#f9ead9', '#efb99d', '#f6d9bd', '#e9c7c0', '#faeedd'], 14, 'fan', ['#d99a80']),
    sky('#26324f', ['#1f2944', '#33456a', '#2a3a5c', '#3f5579', '#222d4a', '#2d3f66'], 17, 'swirl', ['#8fa3bd']),
]

if __name__ == '__main__':
    for i, s in enumerate(SKIES): save(s.paint(1024), '%s/sky%d.jpg' % (sys.argv[1], i), 88)
