"""Cuts the filmed takes into the clips: python3 edit.py TAKES BEDS FONTS OUT [name ...]. Needs ffmpeg, Pillow, fonttools with brotli."""
import json, os, subprocess, sys
from PIL import Image, ImageDraw, ImageFont, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
W, H, FPS = 1080, 1920, 60


def font(folder, name, size):
    src = f'{folder}/{name}/package/files/{name}-latin-400-normal.woff2'
    ttf = f'{folder}/{name}.ttf'
    if not os.path.exists(ttf):
        from fontTools.ttLib import TTFont
        f = TTFont(src); f.flavor = None; f.save(ttf)
    return ImageFont.truetype(ttf, size)


def caption(fonts, style, text, file, wide=0):
    """One line or two, in the lettering of the game, on a clear picture as wide as the clip. A label is at least "wide", other words at most."""
    size, lines = style['size'], text.split('\n')
    f = ImageFont.truetype(style['file'], size) if 'file' in style else font(fonts, style['font'], size)
    most = max(f.getlength(s) for s in lines)
    if wide and 'label' not in style and most > wide:
        size = int(size * wide / most)
        f = f.font_variant(size=size)
    gap = int(size * 1.08)
    h = gap * len(lines) + 120
    im = Image.new('RGBA', (W, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    at = [((W - d.textlength(s, font=f)) / 2, 50 + i * gap) for i, s in enumerate(lines)]
    if 'label' in style:
        # A printed label with a double rule.
        w = max(max(d.textlength(s, font=f) for s in lines) / 2 + 54, wide / 2)
        d.rectangle([W / 2 - w, 22, W / 2 + w, h - 22], fill=style['label'])
        d.rectangle([W / 2 - w + 10, 32, W / 2 + w - 10, h - 32], outline=style['ink'], width=4)
        d.rectangle([W / 2 - w + 18, 40, W / 2 + w - 18, h - 40], outline=style['ink'], width=1)
    else:
        a = Image.new('L', im.size, 0)
        b = ImageDraw.Draw(a)
        for (x, y), s in zip(at, lines):
            b.text((x, y + 4), s, font=f, fill=255, stroke_width=style.get('spread', 10))
        im.paste(Image.new('RGBA', im.size, style['edge']), (0, 0), a.filter(ImageFilter.GaussianBlur(style.get('blur', 7))).point(lambda v: min(255, int(v * 1.5))))
        d = ImageDraw.Draw(im)
    for (x, y), s in zip(at, lines):
        d.text((x, y), s, font=f, fill=style['ink'], stroke_width=style.get('bold', 0), stroke_fill=style['ink'])
    im.save(file)
    return h


def make(name, clip, takes, beds, fonts, out):
    args, chains, cuts, n = [], [], [], 0
    total = 0
    for s in clip['shots']:
        take, start, secs = s[0], s[1], s[2]
        speed = s[3] if len(s) > 3 else 1
        args += ['-ss', str(start), '-t', str(secs * speed), '-i', f'{takes}/{take}.mp4', '-ss', str(start), '-t', str(secs * speed), '-i', f'{takes}/{take}.wav']
        chains.append(f'[{n}:v]setpts=(PTS-STARTPTS)/{speed},fps={FPS},setsar=1,format=yuv420p[v{n // 2}]')
        # Short fades at the joins, so that no cut clicks.
        chains.append(f'[{n + 1}:a]aresample=48000,atempo={speed},apad,atrim=0:{secs},afade=t=in:d=0.02,afade=t=out:st={secs - 0.06}:d=0.06,asetpts=PTS-STARTPTS[a{n // 2}]')
        n += 2
        total += secs
        cuts.append(total)
    k = n // 2
    chains.append(''.join(f'[v{i}][a{i}]' for i in range(k)) + f'concat=n={k}:v=1:a=1[pic][fx]')
    last = 'pic'
    for i, (text, y, begin, end, *wide) in enumerate(clip['words']):
        png = f'{out}/.{name}{i}.png'
        caption(fonts, clip['style'], text, png, *wide)
        args += ['-loop', '1', '-framerate', str(FPS), '-t', str(end), '-i', png]
        # Words that last until a cut go with it; others fade.
        away = '' if any(abs(end - c) < 0.02 for c in cuts) else f',fade=t=out:st={end - 0.2}:d=0.2:alpha=1'
        chains.append(f"[{n}:v]format=rgba,fade=t=in:st={begin}:d=0.16:alpha=1{away}[w{i}]")
        chains.append(f"[{last}][w{i}]overlay=0:'{y}+26*pow(max(0,1-(t-{begin})/0.25),3)':enable='between(t,{begin},{end})':eof_action=pass[o{i}]")
        last = f'o{i}'
        n += 1
    m = clip['music']
    args += ['-ss', str(m['from']), '-t', str(total), '-i', f'{beds}/bed-{m["bed"]}.wav']
    chains.append(f'[{n}:a]aresample=48000,volume={m["gain"]}dB,afade=t=in:d=0.08,afade=t=out:st={total - 0.9}:d=0.9[bed]')
    chains.append(f'[fx]volume={clip.get("effects", 0)}dB[fx2];[fx2][bed]amix=inputs=2:normalize=0:duration=longest,atrim=0:{total},loudnorm=I=-15:TP=-1.5:LRA=11,aresample=48000[snd]')
    file = f'{out}/{name}.mp4'
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', *args, '-filter_complex', ';'.join(chains), '-map', f'[{last}]', '-map', '[snd]', '-t', str(total),
        '-c:v', 'libx264', '-preset', 'medium', '-crf', str(clip.get('crf', 19)), '-maxrate', '16M', '-bufsize', '24M', '-pix_fmt', 'yuv420p', '-colorspace', 'bt709', '-color_primaries', 'bt709', '-color_trc', 'bt709',
        '-c:a', 'aac', '-b:a', '192k', '-movflags', '+faststart', '-map_metadata', '-1', file], check=True)
    for i in range(len(clip['words'])):
        os.remove(f'{out}/.{name}{i}.png')
    print(f'{name}: {total:.1f} s, {os.path.getsize(file) / 1e6:.1f} MB')


if __name__ == '__main__':
    takes, beds, fonts, out = sys.argv[1:5]
    clips = json.load(open(f'{HERE}/clips.json'))
    for c in clips.values():
        if 'file' in c['style']:
            c['style']['file'] = os.path.expandvars(c['style']['file'])
    for name in sys.argv[5:] or clips:
        make(name, clips[name], takes, beds, fonts, out)
