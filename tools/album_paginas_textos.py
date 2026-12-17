"""Textos del armador de páginas del álbum (Android e iPhone) en 12 idiomas.
Uso: python3 tools/album_paginas_textos.py && python3 tools/ios_textos.py"""
import os, re, importlib.util
spec = importlib.util.spec_from_file_location("bt", os.path.join(os.path.dirname(__file__), "biblioteca_textos.py"))
bt = importlib.util.module_from_spec(spec); spec.loader.exec_module(bt)
CLAVES = ["alb_pg_titulo", "alb_pg_ayuda", "alb_pg_una", "alb_pg_vertical", "alb_pg_completa", "alb_pg_marco", "alb_pg_dos", "alb_pg_tres", "alb_pg_cuatro", "alb_pg_seis",
          "alb_pg_subir", "alb_pg_bajar", "alb_pg_quitar", "alb_pg_antes", "alb_pg_despues", "alb_pg_a_anterior", "alb_pg_a_siguiente", "alb_pg_recortar", "alb_pg_sacar",
          "alb_pg_agregar", "alb_pg_sobran", "alb_pg_tamano", "alb_pg_nueva", "alb_pg_auto", "alb_pg_sueltas"]
T = {
 "es": ["Páginas de este recuerdo", "Elige el diseño de cada página, qué fotos lleva y de qué tamaño. Con las flechas mueves una foto dentro de la página o a otra; con el recorte la ajustas.", "Una foto", "Una alta", "Página completa", "Con marco", "Dos fotos", "Tres fotos", "Cuatro fotos", "Seis fotos",
        "Subir esta página", "Bajar esta página", "Quitar esta página", "Mover antes", "Mover después", "Pasar a la página anterior", "Pasar a la página siguiente", "Recortar y ajustar", "Quitar de la página",
        "Agregar foto", "Este diseño lleva %1$d: las demás no salen.", "Tamaño", "Página nueva", "Que el álbum las arme solo", "Fotos sin página · tócala para ponerla en la página %1$d"],
 "en": ["Pages of this memory", "Choose each page's layout, which photos it has and their size. Use the arrows to move a photo within the page or to another; crop to adjust it.", "One photo", "One tall", "Full page", "Framed", "Two photos", "Three photos", "Four photos", "Six photos",
        "Move page up", "Move page down", "Remove this page", "Move earlier", "Move later", "Move to previous page", "Move to next page", "Crop and adjust", "Remove from page",
        "Add photo", "This layout holds %1$d: the rest won't show.", "Size", "New page", "Let the album arrange them", "Photos without a page · tap one to put it on page %1$d"],
 "pt": ["Páginas desta lembrança", "Escolha o layout de cada página, quais fotos leva e o tamanho. Com as setas você move uma foto dentro da página ou para outra; com o recorte, ajusta.", "Uma foto", "Uma alta", "Página inteira", "Com moldura", "Duas fotos", "Três fotos", "Quatro fotos", "Seis fotos",
        "Subir esta página", "Descer esta página", "Remover esta página", "Mover para antes", "Mover para depois", "Passar à página anterior", "Passar à próxima página", "Recortar e ajustar", "Tirar da página",
        "Adicionar foto", "Este layout leva %1$d: as outras não aparecem.", "Tamanho", "Nova página", "Deixar o álbum montar", "Fotos sem página · toque para colocá-la na página %1$d"],
 "fr": ["Pages de ce souvenir", "Choisissez la mise en page de chaque page, ses photos et leur taille. Les flèches déplacent une photo dans la page ou vers une autre ; le recadrage l'ajuste.", "Une photo", "Une haute", "Pleine page", "Avec cadre", "Deux photos", "Trois photos", "Quatre photos", "Six photos",
        "Monter cette page", "Descendre cette page", "Retirer cette page", "Avancer", "Reculer", "Vers la page précédente", "Vers la page suivante", "Recadrer et ajuster", "Retirer de la page",
        "Ajouter une photo", "Cette mise en page en contient %1$d : les autres n'apparaissent pas.", "Taille", "Nouvelle page", "Laisser l'album les organiser", "Photos sans page · touchez-en une pour la mettre en page %1$d"],
 "de": ["Seiten dieser Erinnerung", "Wähle für jede Seite das Layout, welche Fotos sie hat und wie groß. Mit den Pfeilen verschiebst du ein Foto in der Seite oder auf eine andere; mit dem Zuschnitt passt du es an.", "Ein Foto", "Ein hohes", "Ganze Seite", "Mit Rahmen", "Zwei Fotos", "Drei Fotos", "Vier Fotos", "Sechs Fotos",
        "Seite nach oben", "Seite nach unten", "Seite entfernen", "Nach vorn", "Nach hinten", "Auf vorherige Seite", "Auf nächste Seite", "Zuschneiden und anpassen", "Von der Seite nehmen",
        "Foto hinzufügen", "Dieses Layout fasst %1$d: die übrigen erscheinen nicht.", "Größe", "Neue Seite", "Album anordnen lassen", "Fotos ohne Seite · tippe eines an, um es auf Seite %1$d zu legen"],
 "it": ["Pagine di questo ricordo", "Scegli il layout di ogni pagina, quali foto contiene e la loro dimensione. Con le frecce sposti una foto nella pagina o in un'altra; con il ritaglio la regoli.", "Una foto", "Una alta", "Pagina intera", "Con cornice", "Due foto", "Tre foto", "Quattro foto", "Sei foto",
        "Sposta su la pagina", "Sposta giù la pagina", "Rimuovi questa pagina", "Sposta prima", "Sposta dopo", "Alla pagina precedente", "Alla pagina successiva", "Ritaglia e regola", "Togli dalla pagina",
        "Aggiungi foto", "Questo layout ne contiene %1$d: le altre non escono.", "Dimensione", "Nuova pagina", "Lascia che l'album le disponga", "Foto senza pagina · toccane una per metterla a pagina %1$d"],
 "zh": ["这段回忆的页面", "为每一页选择版式、放哪些照片以及大小。用箭头在页内或页间移动照片；用裁剪来调整。", "一张照片", "一张竖图", "整页", "带相框", "两张照片", "三张照片", "四张照片", "六张照片",
        "上移此页", "下移此页", "删除此页", "向前移", "向后移", "移到上一页", "移到下一页", "裁剪和调整", "从页面移除",
        "添加照片", "此版式可放 %1$d 张：其余不会显示。", "大小", "新页面", "让相册自动排版", "未放入页面的照片 · 点按即可放到第 %1$d 页"],
 "ja": ["この思い出のページ", "各ページのレイアウト、入れる写真、サイズを選びます。矢印で写真をページ内や別のページに移動し、トリミングで調整します。", "写真1枚", "縦長1枚", "全面", "フレーム付き", "写真2枚", "写真3枚", "写真4枚", "写真6枚",
        "ページを上へ", "ページを下へ", "このページを削除", "前へ", "後ろへ", "前のページへ", "次のページへ", "トリミングと調整", "ページから外す",
        "写真を追加", "このレイアウトは %1$d 枚まで：残りは表示されません。", "サイズ", "新しいページ", "アルバムに任せる", "ページのない写真 · タップすると %1$d ページ目に入ります"],
 "ko": ["이 추억의 페이지", "각 페이지의 레이아웃, 넣을 사진과 크기를 고르세요. 화살표로 사진을 페이지 안이나 다른 페이지로 옮기고, 자르기로 조정하세요.", "사진 1장", "세로 1장", "전체 페이지", "액자", "사진 2장", "사진 3장", "사진 4장", "사진 6장",
        "페이지 위로", "페이지 아래로", "이 페이지 삭제", "앞으로", "뒤로", "이전 페이지로", "다음 페이지로", "자르기 및 조정", "페이지에서 빼기",
        "사진 추가", "이 레이아웃은 %1$d장: 나머지는 나오지 않습니다.", "크기", "새 페이지", "앨범이 자동으로 배치", "페이지 없는 사진 · 탭하면 %1$d페이지에 넣습니다"],
 "ar": ["صفحات هذه الذكرى", "اختر تخطيط كل صفحة والصور التي فيها وحجمها. بالأسهم تنقل صورة داخل الصفحة أو إلى أخرى، وبالقص تضبطها.", "صورة واحدة", "صورة طولية", "صفحة كاملة", "بإطار", "صورتان", "ثلاث صور", "أربع صور", "ست صور",
        "رفع هذه الصفحة", "إنزال هذه الصفحة", "حذف هذه الصفحة", "تقديم", "تأخير", "إلى الصفحة السابقة", "إلى الصفحة التالية", "قص وضبط", "إزالة من الصفحة",
        "إضافة صورة", "هذا التخطيط يسع %1$d: الباقي لا يظهر.", "الحجم", "صفحة جديدة", "دع الألبوم يرتبها", "صور بلا صفحة · المسها لوضعها في الصفحة %1$d"],
 "hi": ["इस याद के पन्ने", "हर पन्ने का लेआउट, उसमें कौन-सी फ़ोटो और उनका आकार चुनें। तीरों से फ़ोटो को पन्ने में या दूसरे पन्ने पर ले जाएँ; क्रॉप से ठीक करें।", "एक फ़ोटो", "एक लंबी", "पूरा पन्ना", "फ़्रेम के साथ", "दो फ़ोटो", "तीन फ़ोटो", "चार फ़ोटो", "छह फ़ोटो",
        "पन्ना ऊपर", "पन्ना नीचे", "यह पन्ना हटाएँ", "पहले करें", "बाद में करें", "पिछले पन्ने पर", "अगले पन्ने पर", "क्रॉप और समायोजन", "पन्ने से हटाएँ",
        "फ़ोटो जोड़ें", "इस लेआउट में %1$d आती हैं: बाकी नहीं दिखेंगी।", "आकार", "नया पन्ना", "एल्बम को खुद सजाने दें", "बिना पन्ने की फ़ोटो · पन्ना %1$d पर रखने के लिए छुएँ"],
 "ru": ["Страницы этого воспоминания", "Выберите макет каждой страницы, какие фото на ней и их размер. Стрелками перемещайте фото внутри страницы или на другую; обрезкой подгоняйте.", "Одно фото", "Одно вертикальное", "Во всю страницу", "В рамке", "Два фото", "Три фото", "Четыре фото", "Шесть фото",
        "Страницу выше", "Страницу ниже", "Убрать страницу", "Раньше", "Позже", "На предыдущую страницу", "На следующую страницу", "Обрезать и настроить", "Убрать со страницы",
        "Добавить фото", "В этом макете %1$d: остальные не попадут.", "Размер", "Новая страница", "Пусть альбом расставит сам", "Фото без страницы · коснитесь, чтобы поставить на страницу %1$d"],
}
if __name__ == "__main__":
    for k, l in T.items():
        assert len(l) == len(CLAVES), (k, len(l))
        p = os.path.join(bt.RES, "values" if k == "es" else f"values-{k}", "strings.xml")
        x = open(p, encoding="utf-8").read()
        for c, v in zip(CLAVES, l):
            linea = f'    <string name="{c}">{bt.esc(v)}</string>'
            if f'name="{c}"' in x: x = re.sub(rf'    <string name="{c}">.*?</string>', lambda _: linea, x)
            else: x = x.replace("</resources>", linea + "\n</resources>", 1)
        open(p, "w", encoding="utf-8").write(x)
    print("álbum páginas:", len(T), "idiomas")
