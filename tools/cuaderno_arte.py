"""Materiales de «Mi cuaderno» (assets/cuaderno): la tapa de cuero burdeos con el logo de SuRoute grabado y el papel.
Se calculan desde cero (relieve + una luz arriba a la izquierda); no usan imágenes de terceros.
    python3 tools/cuaderno_arte.py      (necesita numpy y opencv-python)"""
import cv2, numpy as np, os
S = os.path.join(os.path.dirname(__file__), "..", "app/src/main/assets/cuaderno")
rng = np.random.default_rng(81)

def ruido(h, w, esc):
    n = rng.normal(size=(max(2, int(h / esc) + 2), max(2, int(w / esc) + 2))).astype("f4")
    n = cv2.resize(n, (w, h), interpolation=cv2.INTER_CUBIC); return n / (n.std() + 1e-6)

def cuero(h, w, celda):
    """Grano de cuero: distancia a la celda vecina (Voronoi) deformada con ruido."""
    n = int(h * w / celda ** 2)
    img = np.full((h, w), 255, "uint8")
    img[rng.integers(0, h, n), rng.integers(0, w, n)] = 0
    d = cv2.distanceTransform(img, cv2.DIST_L2, 5)
    yy, xx = np.mgrid[0:h, 0:w].astype("f4")
    k = celda * .32
    d = cv2.remap(d, xx + ruido(h, w, celda * .8) * k, yy + ruido(h, w, celda * .8) * k, cv2.INTER_LINEAR, borderMode=cv2.BORDER_REFLECT)
    return -cv2.GaussianBlur(np.clip(d / celda, 0, 1), (0, 0), celda * .09)

def luz(alt, fuerza):
    gx = cv2.Sobel(alt, cv2.CV_32F, 1, 0, ksize=3) * fuerza; gy = cv2.Sobel(alt, cv2.CV_32F, 0, 1, ksize=3) * fuerza
    z = 1 / np.sqrt(gx ** 2 + gy ** 2 + 1); nx, ny = -gx * z, -gy * z
    L = np.array([-.42, -.55, .72]); L /= np.linalg.norm(L); H = L + [0, 0, 1]; H /= np.linalg.norm(H)
    return np.clip(nx * L[0] + ny * L[1] + z * L[2], 0, 1), np.clip(nx * H[0] + ny * H[1] + z * H[2], 0, 1)

# Los colores de la tapa (BGR): el burdeos de SuRoute y cinco más. Cada año puede llevar el suyo.
TAPAS = {"burdeos": (26, 40, 104), "azul": (86, 52, 30), "verde": (48, 74, 34), "grafito": (50, 46, 44), "miel": (52, 104, 172), "ciruela": (74, 34, 78)}
def tapa(color, w=1000, h=1360):
    alt = cuero(h, w, 6.5) * .30 + cuero(h, w, 3.6) * .10 + ruido(h, w, 90) * .05
    # El logo de SuRoute (web/iconos/marca-tinta.svg): círculo abierto al sur y el punto en el hueco
    f = 4; m = np.zeros((h * f // 2, w * f // 2), "uint8"); e = f / 2
    r = 118; cx, cy = w * .5, h * .40; k = r / 38
    a = np.degrees(np.arctan2(85.53 - 48.5, 58.55 - 50))   # donde se abre el círculo, a cada lado del sur
    ang = np.radians(np.linspace(180 - a, 360 + a, 500))
    pts = np.stack([cx + r * np.cos(ang), cy + r * np.sin(ang)], 1) * e
    cv2.polylines(m, [np.round(pts * 16).astype("i4")], False, 255, int(3.1 * k * e), cv2.LINE_AA, 4)
    cv2.circle(m, (int(cx * e), int((cy + r) * e)), int(4.3 * k * e), 255, -1, cv2.LINE_AA)
    m = cv2.resize(m, (w, h), interpolation=cv2.INTER_AREA).astype("f4") / 255
    hondo = cv2.GaussianBlur(m, (0, 0), 2.2)
    alt = alt * (1 - .8 * m) - hondo * 2.6
    # Lomo: la bisagra marcada a la izquierda
    x = np.arange(w, dtype="f4"); alt += (-1.9 * np.exp(-((x - 74) / 9) ** 2))[None]
    dif, esp = luz(alt, .62)
    base = np.array(color, "f4") / 255                  # algo más vivo que el color final, para que la luz lo asiente
    tono = 1 + ruido(h, w, 160)[..., None] * .035
    yy, xx = np.mgrid[0:h, 0:w].astype("f4"); cae = (1.13 - .30 * (xx / w * .45 + yy / h * .55))[..., None]
    c = base * (.20 + 1.12 * dif[..., None]) * tono * cae + (esp ** 26)[..., None] * np.array([.10, .12, .17])
    oro = np.array([92, 150, 196], "f4") / 255          # lámina de oro viejo dentro del grabado
    co = oro * (.34 + .86 * dif[..., None]) * (1 + ruido(h, w, 7)[..., None] * .05) + (esp ** 14)[..., None] * np.array([.22, .30, .36])
    c = c * (1 - m[..., None]) + co * m[..., None]
    return np.clip(c * 255, 0, 255).astype("uint8")

def papel(n=640):
    """Papel marfil sin blanquear, en baldosa sin costuras: fibras y nubes muy leves."""
    f = np.zeros((n, n), "f4")
    for _ in range(900):
        x, y = rng.uniform(0, n, 2); t = rng.uniform(0, np.pi); l = rng.uniform(6, 26); v = rng.uniform(-1, .6)
        p = np.array([[x, y], [x + l * .5 * np.cos(t), y + l * .5 * np.sin(t)], [x + l * np.cos(t + .5), y + l * np.sin(t + .5)]])
        for dx in (-n, 0, n):
            for dy in (-n, 0, n):
                cv2.polylines(f, [np.round((p + [dx, dy]) * 8).astype("i4")], False, float(v), 1, cv2.LINE_AA, 3)
    F = np.fft.fft2(rng.normal(size=(n, n))); q = np.hypot(*np.meshgrid(np.fft.fftfreq(n), np.fft.fftfreq(n))); q[0, 0] = 1
    nube = np.real(np.fft.ifft2(F / q ** 1.25)); nube /= nube.std(); g = rng.normal(size=(n, n))
    v = 1 + nube * .007 + g * .009 + cv2.GaussianBlur(f, (0, 0), .7) * .03
    return np.clip(np.array([226, 240, 247], "f4") * v[..., None], 0, 255).astype("uint8")

os.makedirs(S, exist_ok=True)
for n, c in TAPAS.items():
    rng = np.random.default_rng(81)   # el mismo grano en todas: solo cambia el color
    cv2.imwrite(f"{S}/tapa-{n}.webp", cv2.resize(tapa(c), (800, 1088), interpolation=cv2.INTER_AREA), [cv2.IMWRITE_WEBP_QUALITY, 82])
cv2.imwrite(f"{S}/papel.webp", papel(), [cv2.IMWRITE_WEBP_QUALITY, 93])
