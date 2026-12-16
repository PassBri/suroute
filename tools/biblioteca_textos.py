"""Textos de la biblioteca (muestra gratis, descargar PDF, planificadores para imprimir) en 12 idiomas.
Escribe las cadenas «bib_*» y «etapa_bonos*», «etapa_planificadores*» en app/src/main/res/values*/strings.xml.
Uso: python3 tools/biblioteca_textos.py && python3 tools/ios_textos.py"""
import os, re
RES = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res")
CLAVES = ["bib_muestra", "bib_imprimir", "bib_descargar", "bib_descargar_imprimir", "bib_descargando", "bib_error_pdf", "bib_muestra_t", "bib_muestra_d",
          "bib_sesion", "bib_pronto", "bib_actualizando", "bib_mas_secciones", "bib_pdf_preparando", "bib_imprimir_d", "bib_precio",
          "etapa_bonos", "etapa_bonos_desc", "etapa_planificadores", "etapa_planificadores_desc",
          # El plan de acción por sub-meta (metas del año)
          "plan_por_submeta", "plan_toda_meta", "plan_sin_pasos"]
T = {
 "es": ["Muestra", "Para imprimir", "Descargar PDF", "Descargar para imprimir", "Descargando…", "No se pudo descargar el PDF. Intenta de nuevo.", "Muestra gratis", "Lees %1$d de %2$d secciones.",
        "Inicia sesión para leerla completa y descargarla.", "Muy pronto podrás comprarla aquí y leerla completa.", "Vuelve a abrirla en un momento: tu acceso se está actualizando.", "%1$d secciones más en la obra completa", "El PDF se está preparando.",
        "Para imprimir en tamaño carta (21,59 × 27,94 cm) y llenar a mano, al ritmo de tu ascenso.", "Precio: %1$s", "Bonos", "Retos y herramientas extra para tu camino", "Planificadores para imprimir", "Descárgalos en PDF y llénalos a mano", "Cada sub-meta tiene su propio plan. Escribe los pasos que la cumplen.", "Para toda la meta", "Sin pasos"],
 "en": ["Sample", "Printable", "Download PDF", "Download to print", "Downloading…", "The PDF couldn't be downloaded. Try again.", "Free sample", "You're reading %1$d of %2$d sections.",
        "Sign in to read it all and download it.", "Soon you'll be able to buy it here and read it all.", "Open it again in a moment: your access is updating.", "%1$d more sections in the full work", "The PDF is being prepared.",
        "To print on letter size (21.59 × 27.94 cm) and fill in by hand, at the pace of your climb.", "Price: %1$s", "Bonuses", "Challenges and extra tools for your path", "Planners to print", "Download them as PDF and fill them in by hand", "Each sub-goal has its own plan. Write the steps that achieve it.", "For the whole goal", "No steps"],
 "pt": ["Amostra", "Para imprimir", "Baixar PDF", "Baixar para imprimir", "Baixando…", "Não foi possível baixar o PDF. Tente de novo.", "Amostra grátis", "Você lê %1$d de %2$d seções.",
        "Entre na sua conta para ler tudo e baixar.", "Em breve você poderá comprá-la aqui e ler tudo.", "Abra de novo em instantes: seu acesso está sendo atualizado.", "Mais %1$d seções na obra completa", "O PDF está sendo preparado.",
        "Para imprimir em tamanho carta (21,59 × 27,94 cm) e preencher à mão, no ritmo da sua subida.", "Preço: %1$s", "Bônus", "Desafios e ferramentas extras para o seu caminho", "Planejadores para imprimir", "Baixe em PDF e preencha à mão", "Cada submeta tem seu próprio plano. Escreva os passos que a cumprem.", "Para toda a meta", "Sem passos"],
 "fr": ["Extrait", "À imprimer", "Télécharger le PDF", "Télécharger pour imprimer", "Téléchargement…", "Impossible de télécharger le PDF. Réessaie.", "Extrait gratuit", "Tu lis %1$d sections sur %2$d.",
        "Connecte-toi pour tout lire et le télécharger.", "Bientôt, tu pourras l’acheter ici et tout lire.", "Rouvre-le dans un instant : ton accès se met à jour.", "%1$d sections de plus dans l’œuvre complète", "Le PDF est en préparation.",
        "À imprimer en format lettre (21,59 × 27,94 cm) et à remplir à la main, au rythme de ton ascension.", "Prix : %1$s", "Bonus", "Défis et outils en plus pour ton chemin", "Agendas à imprimer", "Télécharge-les en PDF et remplis-les à la main", "Chaque sous-objectif a son propre plan. Écris les étapes qui le réalisent.", "Pour tout l’objectif", "Aucune étape"],
 "de": ["Leseprobe", "Zum Drucken", "PDF herunterladen", "Zum Drucken herunterladen", "Wird heruntergeladen…", "Das PDF konnte nicht heruntergeladen werden. Versuch es noch einmal.", "Kostenlose Leseprobe", "Du liest %1$d von %2$d Abschnitten.",
        "Melde dich an, um alles zu lesen und herunterzuladen.", "Bald kannst du es hier kaufen und ganz lesen.", "Öffne es gleich noch einmal: Dein Zugang wird aktualisiert.", "%1$d weitere Abschnitte im vollständigen Werk", "Das PDF wird vorbereitet.",
        "Zum Drucken im Letter-Format (21,59 × 27,94 cm) und zum Ausfüllen von Hand, im Tempo deines Aufstiegs.", "Preis: %1$s", "Boni", "Herausforderungen und zusätzliche Werkzeuge für deinen Weg", "Planer zum Drucken", "Lade sie als PDF herunter und fülle sie von Hand aus", "Jedes Teilziel hat seinen eigenen Plan. Schreib die Schritte auf, die es erfüllen.", "Für das ganze Ziel", "Keine Schritte"],
 "it": ["Anteprima", "Da stampare", "Scarica il PDF", "Scarica per stampare", "Download in corso…", "Non è stato possibile scaricare il PDF. Riprova.", "Anteprima gratuita", "Leggi %1$d sezioni su %2$d.",
        "Accedi per leggerla tutta e scaricarla.", "Presto potrai acquistarla qui e leggerla tutta.", "Riaprila tra un momento: il tuo accesso si sta aggiornando.", "Altre %1$d sezioni nell’opera completa", "Il PDF è in preparazione.",
        "Da stampare in formato lettera (21,59 × 27,94 cm) e compilare a mano, al ritmo della tua salita.", "Prezzo: %1$s", "Bonus", "Sfide e strumenti in più per il tuo cammino", "Agende da stampare", "Scaricale in PDF e compilale a mano", "Ogni sotto-obiettivo ha il suo piano. Scrivi i passi che lo realizzano.", "Per tutto l’obiettivo", "Nessun passo"],
 "zh": ["试读", "可打印", "下载 PDF", "下载打印", "正在下载…", "无法下载 PDF，请重试。", "免费试读", "你正在阅读 %2$d 个部分中的 %1$d 个。",
        "登录后即可阅读全部内容并下载。", "很快你就能在这里购买并阅读全部内容。", "请稍后再打开：你的权限正在更新。", "完整版还有 %1$d 个部分", "PDF 正在准备中。",
        "用信纸尺寸（21.59 × 27.94 厘米）打印，按你攀登的节奏手写填写。", "价格：%1$s", "赠品", "为你的道路准备的挑战和额外工具", "可打印的计划本", "下载 PDF 后手写填写", "每个子目标都有自己的计划。写下实现它的步骤。", "整个目标", "没有步骤"],
 "ja": ["試し読み", "印刷用", "PDFをダウンロード", "印刷用にダウンロード", "ダウンロード中…", "PDFをダウンロードできませんでした。もう一度お試しください。", "無料の試し読み", "%2$d セクション中 %1$d セクションを読めます。",
        "ログインすると全部読めて、ダウンロードもできます。", "まもなくここで購入して全部読めるようになります。", "少ししてからもう一度開いてください。アクセスを更新中です。", "完全版にはあと %1$d セクション", "PDFを準備中です。",
        "レターサイズ（21.59 × 27.94 cm）で印刷し、登山のペースに合わせて手書きで記入します。", "価格：%1$s", "特典", "あなたの道のためのチャレンジと追加ツール", "印刷用プランナー", "PDFでダウンロードして手書きで記入", "サブ目標ごとに計画があります。達成するためのステップを書きましょう。", "目標全体", "ステップなし"],
 "ko": ["미리보기", "인쇄용", "PDF 다운로드", "인쇄용으로 다운로드", "다운로드 중…", "PDF를 다운로드하지 못했어요. 다시 시도해 주세요.", "무료 미리보기", "%2$d개 중 %1$d개 섹션을 읽고 있어요.",
        "로그인하면 전부 읽고 다운로드할 수 있어요.", "곧 여기서 구매해 전부 읽을 수 있어요.", "잠시 후 다시 열어 주세요. 이용 권한을 업데이트하고 있어요.", "전체판에 %1$d개 섹션이 더 있어요", "PDF를 준비하고 있어요.",
        "레터 크기(21.59 × 27.94cm)로 인쇄해 등반 속도에 맞춰 손으로 채워 보세요.", "가격: %1$s", "보너스", "당신의 길을 위한 도전과 추가 도구", "인쇄용 플래너", "PDF로 다운로드해 손으로 채워 보세요", "하위 목표마다 자기 계획이 있어요. 그것을 이루는 단계를 적어 보세요.", "목표 전체", "단계 없음"],
 "ar": ["عيّنة", "للطباعة", "تنزيل PDF", "تنزيل للطباعة", "جارٍ التنزيل…", "تعذّر تنزيل ملف PDF. حاول مرة أخرى.", "عيّنة مجانية", "تقرأ %1$d من %2$d أقسام.",
        "سجّل الدخول لقراءتها كاملة وتنزيلها.", "قريبًا يمكنك شراؤها هنا وقراءتها كاملة.", "افتحها مرة أخرى بعد لحظة: يجري تحديث وصولك.", "%1$d أقسام إضافية في العمل الكامل", "يجري تجهيز ملف PDF.",
        "للطباعة بمقاس letter ‏(21.59 × 27.94 سم) والتعبئة باليد، على إيقاع صعودك.", "السعر: %1$s", "مكافآت", "تحديات وأدوات إضافية لطريقك", "مخططات للطباعة", "نزّلها بصيغة PDF واملأها باليد", "لكل هدف فرعي خطته الخاصة. اكتب الخطوات التي تحققه.", "للهدف كله", "لا خطوات"],
 "hi": ["नमूना", "प्रिंट के लिए", "PDF डाउनलोड करें", "प्रिंट के लिए डाउनलोड करें", "डाउनलोड हो रहा है…", "PDF डाउनलोड नहीं हो सका। फिर से कोशिश करें।", "मुफ़्त नमूना", "आप %2$d में से %1$d खंड पढ़ रहे हैं।",
        "पूरा पढ़ने और डाउनलोड करने के लिए साइन इन करें।", "जल्द ही आप इसे यहाँ ख़रीदकर पूरा पढ़ सकेंगे।", "थोड़ी देर में फिर खोलें: आपकी पहुँच अपडेट हो रही है।", "पूरी किताब में %1$d खंड और", "PDF तैयार हो रहा है।",
        "लेटर आकार (21.59 × 27.94 सेमी) में प्रिंट करें और अपनी चढ़ाई की गति से हाथ से भरें।", "क़ीमत: %1$s", "बोनस", "आपके रास्ते के लिए चुनौतियाँ और अतिरिक्त साधन", "प्रिंट करने वाले प्लानर", "PDF में डाउनलोड करें और हाथ से भरें", "हर उप-लक्ष्य की अपनी योजना है। उसे पूरा करने वाले कदम लिखें।", "पूरे लक्ष्य के लिए", "कोई कदम नहीं"],
 "ru": ["Фрагмент", "Для печати", "Скачать PDF", "Скачать для печати", "Скачивание…", "Не удалось скачать PDF. Попробуйте ещё раз.", "Бесплатный фрагмент", "Вы читаете %1$d из %2$d разделов.",
        "Войдите, чтобы прочитать полностью и скачать.", "Скоро здесь можно будет купить и прочитать полностью.", "Откройте снова через минуту: доступ обновляется.", "Ещё %1$d разделов в полной версии", "PDF готовится.",
        "Для печати на формате Letter (21,59 × 27,94 см) и заполнения от руки в темпе вашего восхождения.", "Цена: %1$s", "Бонусы", "Испытания и дополнительные инструменты для вашего пути", "Планеры для печати", "Скачайте в PDF и заполняйте от руки", "У каждой подцели свой план. Запишите шаги, которые к ней ведут.", "Для всей цели", "Нет шагов"],
}


def esc(v):
    return v.replace("&", "&amp;").replace("<", "&lt;").replace("'", "\\'").replace('"', '\\"')


if __name__ == "__main__":
    for k, l in T.items():
        assert len(l) == len(CLAVES), (k, len(l))
        p = os.path.join(RES, "values" if k == "es" else f"values-{k}", "strings.xml")
        x = open(p, encoding="utf-8").read()
        for c, v in zip(CLAVES, l):
            linea = f'    <string name="{c}">{esc(v)}</string>'
            if f'name="{c}"' in x:
                x = re.sub(rf'    <string name="{c}">.*?</string>', lambda _: linea, x)
            else:
                x = x.replace("</resources>", linea + "\n</resources>", 1)
        open(p, "w", encoding="utf-8").write(x)
    print("biblioteca:", len(T), "idiomas ·", len(CLAVES), "textos")
