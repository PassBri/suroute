"""Textos de fondo, estilo, texto, adorno, deshacer y mejorar del armador del álbum (Android e iPhone) en 12 idiomas.
Uso: python3 tools/album_canva_textos.py && python3 tools/ios_textos.py"""
import os, re, importlib.util
spec = importlib.util.spec_from_file_location("bt", os.path.join(os.path.dirname(__file__), "biblioteca_textos.py"))
bt = importlib.util.module_from_spec(spec); spec.loader.exec_module(bt)
CLAVES = ["alb_pg_extra", "alb_pg_fondo", "alb_pg_estilo", "alb_pg_inclinadas", "alb_pg_texto", "alb_pg_texto_ph", "alb_pg_adorno", "alb_pg_todas", "alb_pg_deshacer", "alb_ed_mejorar",
          "alb_pg_del_album", "alb_fo_blanco", "alb_fo_crema", "alb_fo_kraft", "alb_fo_salvia", "alb_fo_cielo", "alb_fo_rosa", "alb_fo_noche", "alb_fo_lacre",
          "alb_es_borde", "alb_es_polaroid", "alb_es_redonda", "alb_es_sombra", "alb_es_esquinas", "alb_es_cinta",
          "alb_ad_ninguno", "alb_ad_sello", "alb_ad_montana", "alb_ad_brujula", "alb_ad_ramita", "alb_ad_sol", "alb_ad_corazon"]
T = {
 "es": ["Fondo, estilo, texto y adorno", "Fondo", "Estilo de las fotos", "Fotos inclinadas, como pegadas a mano", "Texto de la página", "Una frase para esta página", "Adorno", "Usar este fondo y estilo en todas", "Deshacer", "Mejorar",
        "Del álbum", "Blanco", "Crema", "Kraft", "Salvia", "Cielo", "Rosa", "Noche", "Lacre",
        "Borde blanco", "Polaroid", "Redondeadas", "Con sombra", "Esquineros", "Con cinta",
        "Ninguno", "Sello", "Montaña", "Brújula", "Ramita", "Sol", "Corazón"],
 "en": ["Background, style, text and ornament", "Background", "Photo style", "Tilted photos, as if glued by hand", "Page text", "A line for this page", "Ornament", "Use this background and style on all", "Undo", "Enhance",
        "Album's", "White", "Cream", "Kraft", "Sage", "Sky", "Pink", "Night", "Wax red",
        "White border", "Polaroid", "Rounded", "With shadow", "Photo corners", "With tape",
        "None", "Seal", "Mountain", "Compass", "Sprig", "Sun", "Heart"],
 "pt": ["Fundo, estilo, texto e enfeite", "Fundo", "Estilo das fotos", "Fotos inclinadas, como coladas à mão", "Texto da página", "Uma frase para esta página", "Enfeite", "Usar este fundo e estilo em todas", "Desfazer", "Melhorar",
        "Do álbum", "Branco", "Creme", "Kraft", "Sálvia", "Céu", "Rosa", "Noite", "Lacre",
        "Borda branca", "Polaroid", "Arredondadas", "Com sombra", "Cantoneiras", "Com fita",
        "Nenhum", "Selo", "Montanha", "Bússola", "Raminho", "Sol", "Coração"],
 "fr": ["Fond, style, texte et ornement", "Fond", "Style des photos", "Photos inclinées, comme collées à la main", "Texte de la page", "Une phrase pour cette page", "Ornement", "Appliquer ce fond et ce style partout", "Annuler", "Améliorer",
        "De l'album", "Blanc", "Crème", "Kraft", "Sauge", "Ciel", "Rose", "Nuit", "Cire",
        "Bord blanc", "Polaroid", "Arrondies", "Avec ombre", "Coins photo", "Avec ruban",
        "Aucun", "Sceau", "Montagne", "Boussole", "Brin", "Soleil", "Cœur"],
 "de": ["Hintergrund, Stil, Text und Verzierung", "Hintergrund", "Fotostil", "Schräge Fotos, wie von Hand geklebt", "Seitentext", "Ein Satz für diese Seite", "Verzierung", "Hintergrund und Stil für alle nutzen", "Rückgängig", "Verbessern",
        "Vom Album", "Weiß", "Creme", "Kraft", "Salbei", "Himmel", "Rosa", "Nacht", "Siegelrot",
        "Weißer Rand", "Polaroid", "Abgerundet", "Mit Schatten", "Fotoecken", "Mit Klebeband",
        "Keine", "Siegel", "Berg", "Kompass", "Zweig", "Sonne", "Herz"],
 "it": ["Sfondo, stile, testo e decorazione", "Sfondo", "Stile delle foto", "Foto inclinate, come incollate a mano", "Testo della pagina", "Una frase per questa pagina", "Decorazione", "Usa questo sfondo e stile su tutte", "Annulla", "Migliora",
        "Dell'album", "Bianco", "Crema", "Kraft", "Salvia", "Cielo", "Rosa", "Notte", "Ceralacca",
        "Bordo bianco", "Polaroid", "Arrotondate", "Con ombra", "Angolini", "Con nastro",
        "Nessuna", "Sigillo", "Montagna", "Bussola", "Rametto", "Sole", "Cuore"],
 "zh": ["背景、样式、文字和装饰", "背景", "照片样式", "倾斜照片，像手工粘贴", "页面文字", "为这一页写一句话", "装饰", "将此背景和样式用于所有页面", "撤销", "优化",
        "相册默认", "白色", "奶油色", "牛皮纸", "鼠尾草绿", "天空蓝", "粉色", "夜色", "火漆红",
        "白边", "拍立得", "圆角", "带阴影", "相角", "胶带",
        "无", "火漆印", "山", "指南针", "枝叶", "太阳", "爱心"],
 "ja": ["背景・スタイル・テキスト・飾り", "背景", "写真のスタイル", "手で貼ったように傾ける", "ページのテキスト", "このページのひとこと", "飾り", "この背景とスタイルを全ページに", "元に戻す", "補正",
        "アルバムの設定", "白", "クリーム", "クラフト", "セージ", "空色", "ピンク", "夜", "封蝋",
        "白い縁", "ポラロイド", "角丸", "影付き", "コーナー", "テープ",
        "なし", "封蝋", "山", "コンパス", "小枝", "太陽", "ハート"],
 "ko": ["배경, 스타일, 텍스트, 장식", "배경", "사진 스타일", "손으로 붙인 듯 기울인 사진", "페이지 텍스트", "이 페이지의 한 줄", "장식", "이 배경과 스타일을 모든 페이지에", "실행 취소", "보정",
        "앨범 기본", "흰색", "크림", "크라프트", "세이지", "하늘", "분홍", "밤", "봉랍",
        "흰 테두리", "폴라로이드", "둥근 모서리", "그림자", "포토 코너", "테이프",
        "없음", "봉인", "산", "나침반", "잔가지", "해", "하트"],
 "ar": ["الخلفية والنمط والنص والزينة", "الخلفية", "نمط الصور", "صور مائلة كأنها ملصقة باليد", "نص الصفحة", "عبارة لهذه الصفحة", "زينة", "استخدم هذه الخلفية والنمط للجميع", "تراجع", "تحسين",
        "من الألبوم", "أبيض", "كريمي", "كرافت", "ميرمية", "سماوي", "وردي", "ليلي", "أحمر الختم",
        "إطار أبيض", "بولارويد", "مستديرة", "بظل", "زوايا الصور", "بشريط لاصق",
        "بلا", "ختم", "جبل", "بوصلة", "غصن", "شمس", "قلب"],
 "hi": ["पृष्ठभूमि, शैली, पाठ और सजावट", "पृष्ठभूमि", "फ़ोटो शैली", "हाथ से चिपकाई जैसी तिरछी फ़ोटो", "पेज का पाठ", "इस पेज के लिए एक पंक्ति", "सजावट", "यह पृष्ठभूमि और शैली सभी पर लगाएँ", "पूर्ववत करें", "बेहतर करें",
        "एल्बम की", "सफ़ेद", "क्रीम", "क्राफ़्ट", "सेज", "आसमानी", "गुलाबी", "रात", "लाख लाल",
        "सफ़ेद किनारा", "पोलरॉइड", "गोल कोने", "छाया के साथ", "फ़ोटो कोने", "टेप के साथ",
        "कोई नहीं", "मुहर", "पहाड़", "कम्पास", "टहनी", "सूरज", "दिल"],
 "ru": ["Фон, стиль, текст и украшение", "Фон", "Стиль фото", "Наклонные фото, как наклеенные вручную", "Текст страницы", "Фраза для этой страницы", "Украшение", "Применить этот фон и стиль ко всем", "Отменить", "Улучшить",
        "Как в альбоме", "Белый", "Кремовый", "Крафт", "Шалфей", "Небо", "Розовый", "Ночь", "Сургуч",
        "Белая рамка", "Полароид", "Скруглённые", "С тенью", "Уголки", "С лентой",
        "Нет", "Печать", "Гора", "Компас", "Веточка", "Солнце", "Сердце"],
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
    print("álbum canva:", len(T), "idiomas")
