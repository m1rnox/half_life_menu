"""Builds the intro frames (2x enhanced) from tools/intro.mp4. Run by GitHub Actions before the Gradle build."""
import os, sys
from multiprocessing import Pool
import cv2, numpy as np, imagequant
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, '..', 'build', 'generated-intro', 'assets', 'hlmenu', 'textures', 'intro')
FIRST, COUNT = 15, 285          # video frames 15..299 (0.5 s .. 10.0 s at 30 fps)
META = '{"texture":{"blur":true,"clamp":true}}\n'

_sr = None
def sr():
    global _sr
    if _sr is None:
        _sr = cv2.dnn_superres.DnnSuperResImpl_create()
        _sr.readModel(os.path.join(HERE, 'FSRCNN_x2.pb'))
        _sr.setModel('fsrcnn', 2)
    return _sr

def enhance(img):
    img = img[:, :828].copy()
    img[0:56, 0:390] = 0                                   # remove the video caption
    den = cv2.fastNlMeansDenoisingColored(img, None, 3, 3, 5, 15)
    den = cv2.bilateralFilter(den, 5, 18, 5)
    up = sr().upsample(den)                                 # 828x456 -> 1656x912
    blur = cv2.GaussianBlur(up, (0, 0), 1.6)
    up = cv2.addWeighted(up, 1.45, blur, -0.45, 0)
    f = up.astype(np.int16) + np.random.randint(-1, 2, up.shape, dtype=np.int16)
    up = np.clip(f, 0, 255).astype(np.uint8)
    m = up.max(2).astype(np.float32)
    k = np.clip((m - 2.0) / 9.0, 0, 1)[:, :, None]
    return (up.astype(np.float32) * k).astype(np.uint8)

def work(job):
    i, frame = job
    up = enhance(frame)
    im = Image.fromarray(cv2.cvtColor(up, cv2.COLOR_BGR2RGB))
    q = imagequant.quantize_pil_image(im, dithering_level=1.0, max_colors=256)
    q.info.pop('transparency', None)
    q.save(os.path.join(OUT, f'{i}.png'))
    with open(os.path.join(OUT, f'{i}.png.mcmeta'), 'w') as fh:
        fh.write(META)
    return i

def main():
    os.makedirs(OUT, exist_ok=True)
    cap = cv2.VideoCapture(os.path.join(HERE, 'intro.mp4'))
    frames, n = [], 0
    while True:
        ok, fr = cap.read()
        if not ok:
            break
        if FIRST <= n < FIRST + COUNT:
            frames.append((n - FIRST, fr))
        n += 1
    if len(frames) != COUNT:
        sys.exit(f'expected {COUNT} frames, got {len(frames)}')
    with Pool(os.cpu_count()) as p:
        for k, _ in enumerate(p.imap_unordered(work, frames), 1):
            if k % 50 == 0:
                print(f'{k}/{COUNT} frames', flush=True)
    print('intro frames done')

if __name__ == '__main__':
    main()
