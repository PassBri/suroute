#!/usr/bin/env python3
"""Álbum: ver y editar páginas (12 idiomas). Cada línea: clave|es|en|pt|fr|de|it|zh|ja|ko|ar|hi|ru
Uso: python3 tools/albed_textos.py && python3 tools/ios_textos.py"""
import os, re
RAIZ = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main")
IDIOMAS = ["es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru"]
T = r"""
alb_ed_btn|Ver y editar páginas|View and edit pages|Ver e editar páginas|Voir et modifier les pages|Seiten ansehen und bearbeiten|Vedi e modifica le pagine|查看和编辑页面|ページを見て編集|페이지 보기와 편집|عرض الصفحات وتعديلها|पन्ने देखें और बदलें|Смотреть и править страницы
alb_ed_toca|Toca una página para cambiar su título, la ubicación, el texto, cómo van las fotos o su diseño.|Tap a page to change its title, location, text, photo layout or design.|Toque uma página para mudar o título, o local, o texto, as fotos ou o design.|Touche une page pour changer son titre, le lieu, le texte, la disposition des photos ou son design.|Tippe auf eine Seite, um Titel, Ort, Text, Fotoanordnung oder Design zu ändern.|Tocca una pagina per cambiare titolo, luogo, testo, disposizione delle foto o design.|点按一页即可更改标题、地点、文字、照片排列或设计。|ページをタップすると、タイトル、場所、文、写真の配置、デザインを変えられます。|페이지를 탭하면 제목, 위치, 글, 사진 배치, 디자인을 바꿀 수 있어요.|المس صفحة لتغيير عنوانها أو موقعها أو نصها أو ترتيب صورها أو تصميمها.|शीर्षक, जगह, लेख, फ़ोटो की व्यवस्था या डिज़ाइन बदलने के लिए पन्ना छुएँ।|Коснитесь страницы, чтобы изменить заголовок, место, текст, расположение фото или дизайн.
alb_ed_pagina|Página %1$d|Page %1$d|Página %1$d|Page %1$d|Seite %1$d|Pagina %1$d|第 %1$d 页|%1$d ページ|%1$d페이지|الصفحة %1$d|पन्ना %1$d|Страница %1$d
alb_ed_paginas|%1$d páginas|%1$d pages|%1$d páginas|%1$d pages|%1$d Seiten|%1$d pagine|%1$d 页|%1$d ページ|%1$d페이지|%1$d صفحات|%1$d पन्ने|Страниц: %1$d
alb_ed_ubicacion|Ubicación|Location|Local|Lieu|Ort|Luogo|地点|場所|위치|الموقع|जगह|Место
alb_ed_igual|Igual que el álbum|Same as the album|Igual ao álbum|Comme l'album|Wie das Album|Come l'album|与相册相同|アルバムと同じ|앨범과 같게|مثل الألبوم|एल्बम जैसा|Как у альбома
alb_ed_diseno_alb|Diseño del álbum|Album design|Design do álbum|Design de l'album|Album-Design|Design dell'album|相册设计|アルバムのデザイン|앨범 디자인|تصميم الألبوم|एल्बम डिज़ाइन|Дизайн альбома
alb_ed_mas|Más (personas, fotos, enlace)|More (people, photos, link)|Mais (pessoas, fotos, link)|Plus (personnes, photos, lien)|Mehr (Personen, Fotos, Link)|Altro (persone, foto, link)|更多（人物、照片、链接）|その他（人、写真、リンク）|더 보기(사람, 사진, 링크)|المزيد (الأشخاص، الصور، الرابط)|और (लोग, फ़ोटो, लिंक)|Ещё (люди, фото, ссылка)
alb_ed_otro|Esta página se edita desde Contenido o la publicación.|This page is edited from Contents or the post.|Esta página é editada em Conteúdo ou na publicação.|Cette page se modifie depuis Contenu ou la publication.|Diese Seite wird unter Inhalt oder im Beitrag bearbeitet.|Questa pagina si modifica da Contenuto o dal post.|此页在“内容”或帖子中编辑。|このページは「内容」か投稿から編集します。|이 페이지는 내용이나 게시물에서 편집해요.|تُعدَّل هذه الصفحة من المحتوى أو من المنشور.|यह पन्ना सामग्री या पोस्ट से बदला जाता है।|Эта страница правится в «Содержании» или в публикации.
alb_ed_portada|Portada|Cover|Capa|Couverture|Titelseite|Copertina|封面|表紙|표지|الغلاف|कवर|Обложка
alb_ed_hojear|Hojear como revista|Flip through like a magazine|Folhear como revista|Feuilleter comme un magazine|Wie ein Magazin blättern|Sfoglia come una rivista|像杂志一样翻阅|雑誌のようにめくる|잡지처럼 넘겨 보기|تصفح كمجلة|पत्रिका की तरह पलटें|Листать как журнал
alb_ed_guardado|Los cambios se guardan y la página se actualiza.|Changes are saved and the page updates.|As mudanças são salvas e a página se atualiza.|Les changements s'enregistrent et la page se met à jour.|Änderungen werden gespeichert und die Seite aktualisiert.|Le modifiche si salvano e la pagina si aggiorna.|更改会保存，页面随之更新。|変更は保存され、ページが更新されます。|바뀐 내용은 저장되고 페이지가 새로 고쳐져요.|تُحفَظ التغييرات وتتحدث الصفحة.|बदलाव सहेजे जाते हैं और पन्ना अपडेट होता है।|Изменения сохраняются, страница обновляется.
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
