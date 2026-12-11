#!/usr/bin/env python3
"""Editor de fotos del álbum, en los 12 idiomas (res/values*/strings.xml).
Cada línea: clave|es|en|pt|fr|de|it|zh|ja|ko|ar|hi|ru
Uso: python3 tools/album_editor_textos.py && python3 tools/ios_textos.py"""
import os, re
RAIZ = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main")
IDIOMAS = ["es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru"]
T = r"""
alb_ed_t|Editar foto|Edit photo|Editar foto|Modifier la photo|Foto bearbeiten|Modifica foto|编辑照片|写真を編集|사진 편집|تعديل الصورة|फ़ोटो संपादित करें|Изменить фото
alb_ed_d|Toca o arrastra sobre la parte más importante (una cara, por ejemplo): queda a la vista en cualquier recorte.|Tap or drag over the most important part (a face, for example): it stays visible in any crop.|Toque ou arraste sobre a parte mais importante (um rosto, por exemplo): ela fica visível em qualquer recorte.|Touche ou fais glisser sur la partie la plus importante (un visage, par exemple) : elle reste visible dans chaque recadrage.|Tippe oder ziehe auf den wichtigsten Teil (z. B. ein Gesicht): Er bleibt in jedem Zuschnitt sichtbar.|Tocca o trascina sulla parte più importante (un volto, per esempio): resta visibile in ogni ritaglio.|点按或拖动到最重要的部分（例如人脸）：任何裁剪中都会保留。|いちばん大切な部分（顔など）をタップまたはドラッグ：どの切り抜きでも見えます。|가장 중요한 부분(얼굴 등)을 탭하거나 끌어요: 어떻게 잘려도 보여요.|اضغط أو اسحب على أهم جزء (وجه مثلًا): يبقى ظاهرًا في أي قصّ.|सबसे ज़रूरी हिस्से (जैसे चेहरा) पर टैप करें या खींचें: हर कटाई में वह दिखेगा।|Коснитесь или проведите по самой важной части (например, лицу): она останется видна при любой обрезке.
alb_ed_acercar|Acercar|Zoom|Aproximar|Zoom|Zoomen|Ingrandisci|放大|拡大|확대|تكبير|ज़ूम|Приблизить
alb_ed_voltear|Voltear|Flip|Espelhar|Retourner|Spiegeln|Capovolgi|翻转|反転|좌우 반전|قلب|पलटें|Отразить
alb_ed_filtro|Filtro|Filter|Filtro|Filtre|Filter|Filtro|滤镜|フィルター|필터|مرشح|फ़िल्टर|Фильтр
alb_ed_ajustes|Ajustes|Adjustments|Ajustes|Réglages|Anpassungen|Regolazioni|调整|調整|조정|تعديلات|समायोजन|Настройки
alb_ed_brillo|Brillo|Brightness|Brilho|Luminosité|Helligkeit|Luminosità|亮度|明るさ|밝기|السطوع|चमक|Яркость
alb_ed_contraste|Contraste|Contrast|Contraste|Contraste|Kontrast|Contrasto|对比度|コントラスト|대비|التباين|कंट्रास्ट|Контраст
alb_ed_saturacion|Saturación|Saturation|Saturação|Saturation|Sättigung|Saturazione|饱和度|彩度|채도|التشبع|संतृप्ति|Насыщенность
alb_ed_calidez|Calidez|Warmth|Temperatura|Chaleur|Wärme|Calore|暖度|暖かさ|따뜻함|الدفء|गर्माहट|Теплота
alb_ed_original|Volver al original|Back to original|Voltar ao original|Revenir à l'original|Zurück zum Original|Torna all'originale|恢复原图|元に戻す|원본으로|العودة إلى الأصل|मूल पर लौटें|Вернуть оригинал
alb_fl_|Original|Original|Original|Original|Original|Originale|原图|オリジナル|원본|الأصل|मूल|Оригинал
alb_fl_pelicula|Película|Film|Filme|Pellicule|Film|Pellicola|胶片|フィルム|필름|فيلم|फ़िल्म|Плёнка
alb_fl_calido|Cálido|Warm|Quente|Chaud|Warm|Caldo|暖调|暖かい|따뜻하게|دافئ|गर्म|Тёплый
alb_fl_fresco|Fresco|Cool|Frio|Frais|Kühl|Freddo|冷调|涼しげ|시원하게|بارد|ठंडा|Холодный
alb_fl_suave|Suave|Soft|Suave|Doux|Sanft|Morbido|柔和|ソフト|부드럽게|ناعم|मुलायम|Мягкий
alb_fl_vivo|Vivo|Vivid|Vivo|Vif|Lebendig|Vivace|鲜艳|ビビッド|선명하게|حيوي|चटक|Яркий
alb_fl_byn|Blanco y negro|Black and white|Preto e branco|Noir et blanc|Schwarzweiß|Bianco e nero|黑白|モノクロ|흑백|أبيض وأسود|श्वेत-श्याम|Чёрно-белый
alb_fl_sepia|Sepia|Sepia|Sépia|Sépia|Sepia|Seppia|复古棕|セピア|세피아|بني داكن|सीपिया|Сепия
alb_fl_noche|Noche|Night|Noite|Nuit|Nacht|Notte|夜色|夜|밤|ليل|रात|Ночь
"""
def esc(t): return t.replace("&", "&amp;").replace("<", "&lt;").replace("'", "\\'").replace('"', '\\"')
filas = []
for linea in T.strip().splitlines():
    partes = linea.split("|")
    assert len(partes) == 13, (partes[0], len(partes))
    filas.append(partes)
for i, lang in enumerate(IDIOMAS):
    p = os.path.join(RAIZ, "res", "values" if lang == "es" else f"values-{lang}", "strings.xml")
    x = open(p, encoding="utf-8").read()
    for f in filas:
        k, v = f[0], f[i + 1]
        linea = f'    <string name="{k}">{esc(v)}</string>'
        x = re.sub(rf'    <string name="{k}">.*?</string>', lambda _: linea, x) if f'name="{k}"' in x else x.replace("</resources>", linea + "\n</resources>", 1)
    open(p, "w", encoding="utf-8").write(x)
print("ok", len(filas))
