"""Builds the intro frames from tools/intro.mp4 (run by GitHub Actions before the Gradle build).
- Real-ESRGAN (realesr-general-x4v3) upscaling, 828x456 -> 1656x912
- the MINECRAFT logo frames are redrawn crisp from intro_logo.png
- the credits under the Java logo are replaced with our own text
- identical frames are stored once; intro_seq.txt maps every frame to its picture
"""
import os, sys, hashlib
from multiprocessing import Pool
import cv2, numpy as np, imagequant
from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.join(HERE, '..', 'build', 'generated-intro', 'assets', 'hlmenu')
OUT = os.path.join(ROOT, 'textures', 'intro')
FIRST, COUNT = 15, 285            # video frames 15..299 (0.5 s .. 10.0 s at 30 fps)
LOGO = range(171, 205)            # intro frames showing the MINECRAFT logo
JAVA = range(224, 283)            # intro frames showing "powered by Java" + credits
W, H = 1656, 912
META = '{"texture":{"blur":true,"clamp":true}}\n'
CREDITS = [
    "Inspired by the 2012 Valve intro. Valve and the Valve logo are trademarks of Valve Corporation.",
    "Minecraft is a trademark of Mojang Studios / Microsoft. Java is a trademark of Oracle. Fan-made, not affiliated or endorsed.",
    "Created by: m1rnox",
]

_model = None
def model():
    global _model
    if _model is None:
        sys.path.insert(0, HERE)
        import esrgan
        _model = esrgan.ESRGAN(os.path.join(HERE, 'realesr-general-x4v3.pth'), threads=1)
    return _model

def soft_black(img):
    m = img.max(2).astype(np.float32)
    k = np.clip((m - 2.0) / 9.0, 0, 1)[:, :, None]
    return (img.astype(np.float32) * k).astype(np.uint8)

def logo_frame():
    img = Image.new('RGB', (W, H), 'black')
    lg = Image.open(os.path.join(HERE, 'intro_logo.png')).convert('RGBA')
    s = 1.413 * 2                                  # size of the logo in the video, x2
    lw, lh = round(lg.width / 4 * s), round(lg.height / 4 * s)
    lg = lg.resize((lw, lh), Image.LANCZOS)
    x = round((142 - 6 * 1.413) * 2) - 10
    y = round((218 - 4 * 1.413) * 2)
    img.paste(lg, (x, y), lg)
    return cv2.cvtColor(np.array(img), cv2.COLOR_RGB2BGR)

def draw_credits(bgr, level):
    """Erase the original credits and draw ours. level = brightness 0..1 (follows the fade)."""
    bgr[808:912, 250:1450] = 0
    if level <= 0.01:
        return bgr
    im = Image.fromarray(cv2.cvtColor(bgr, cv2.COLOR_BGR2RGB))
    d = ImageDraw.Draw(im)
    font_path = os.path.join(HERE, 'LiberationSans-Bold.ttf')
    size = 8
    while ImageFont.truetype(font_path, size + 1).getlength(CREDITS[0]) <= 720:
        size += 1
    f = ImageFont.truetype(font_path, size)
    c = round(140 * level)
    for text, top in zip(CREDITS, (824, 846, 870)):
        b = f.getbbox(text)
        d.text((849 - (b[2] - b[0]) / 2 - b[0], top - f.getbbox('I')[1]), text, font=f, fill=(c, c, c))
    return cv2.cvtColor(np.array(im), cv2.COLOR_RGB2BGR)

def work(job):
    i, frame = job
    src = frame[:, :828].copy()
    src[0:56, 0:390] = 0                           # remove the video caption
    if i in LOGO:
        out = logo_frame()
    elif src.max() < 8:
        out = np.zeros((H, W, 3), np.uint8)
    else:
        level = None
        if i in JAVA:
            level = min(1.0, src[412:445, 180:680].max() / 136.0)
            src[405:456, 150:700] = 0              # old credits out before upscaling
        up = model().upscale(src)
        out = soft_black(cv2.resize(up, (W, H), interpolation=cv2.INTER_AREA))
        if level is not None:
            out = draw_credits(out, level)
    im = Image.fromarray(cv2.cvtColor(out, cv2.COLOR_BGR2RGB))
    q = imagequant.quantize_pil_image(im, dithering_level=1.0, max_colors=256)
    pal = q.getpalette('RGB')
    q = Image.frombytes('P', q.size, q.tobytes())   # opaque palette (no tRNS)
    q.putpalette(pal)
    path = os.path.join(OUT, f'_tmp_{i}.png')
    q.save(path)
    return i, hashlib.md5(out.tobytes()).hexdigest(), path

def main():
    only = [int(a) for a in sys.argv[1:]]          # optional: frame numbers to test
    os.makedirs(OUT, exist_ok=True)
    cap = cv2.VideoCapture(os.path.join(HERE, 'intro.mp4'))
    frames, n = [], 0
    while True:
        ok, fr = cap.read()
        if not ok:
            break
        k = n - FIRST
        if 0 <= k < COUNT and (not only or k in only):
            frames.append((k, fr))
        n += 1
    if not only and len(frames) != COUNT:
        sys.exit(f'expected {COUNT} frames, got {len(frames)}')
    results = {}
    with Pool(os.cpu_count()) as p:
        for done, (i, h, path) in enumerate(p.imap_unordered(work, frames), 1):
            results[i] = (h, path)
            if done % 20 == 0:
                print(f'{done}/{len(frames)} frames', flush=True)
    # store identical frames once
    tex, seq = {}, []
    for i in sorted(results):
        h, path = results[i]
        if h not in tex:
            tex[h] = len(tex)
            os.replace(path, os.path.join(OUT, f'{tex[h]}.png'))
            with open(os.path.join(OUT, f'{tex[h]}.png.mcmeta'), 'w') as fh:
                fh.write(META)
        else:
            os.remove(path)
        seq.append(tex[h])
    with open(os.path.join(ROOT, 'intro_seq.txt'), 'w') as fh:
        fh.write(','.join(map(str, seq)))
    print(f'intro frames done: {len(seq)} frames, {len(tex)} pictures')

if __name__ == '__main__':
    main()
