#!/usr/bin/env python3
"""«Mi cuaderno» en los 12 idiomas: assets/cuaderno/textos.js (el motor) y el botón de las apps (res/values*/strings.xml).
Cada línea: clave|es|en|pt|fr|de|it|zh|ja|ko|ar|hi|ru
Uso: python3 tools/cuaderno_textos.py && python3 tools/ios_textos.py"""
import json, os, re
RAIZ = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main")
ID = ["es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru"]
T = """
titulo|Mi cuaderno|My notebook|Meu caderno|Mon carnet|Mein Notizbuch|Il mio quaderno|我的笔记本|わたしのノート|나의 노트|دفتري|मेरी डायरी|Моя тетрадь
dia|Día|Day|Dia|Jour|Tag|Giorno|日|日|일|يوم|दिन|День
mes|Mes|Month|Mês|Mois|Monat|Mese|月|月|월|شهر|महीना|Месяц
anio|Año|Year|Ano|Année|Jahr|Anno|年|年|년|سنة|साल|Год
album|Álbum|Album|Álbum|Album|Album|Album|相册|アルバム|앨범|الألبوم|एल्बम|Альбом
abrir|Abrir el cuaderno|Open the notebook|Abrir o caderno|Ouvrir le carnet|Notizbuch öffnen|Apri il quaderno|打开笔记本|ノートを開く|노트 열기|افتح الدفتر|डायरी खोलें|Открыть тетрадь
cerrar|Cerrar|Close|Fechar|Fermer|Schließen|Chiudi|关闭|閉じる|닫기|إغلاق|बंद करें|Закрыть
anterior|Página anterior|Previous page|Página anterior|Page précédente|Vorherige Seite|Pagina precedente|上一页|前のページ|이전 페이지|الصفحة السابقة|पिछला पन्ना|Предыдущая страница
siguiente|Página siguiente|Next page|Próxima página|Page suivante|Nächste Seite|Pagina successiva|下一页|次のページ|다음 페이지|الصفحة التالية|अगला पन्ना|Следующая страница
hoy|Ir a hoy|Go to today|Ir para hoje|Aller à aujourd'hui|Zu heute|Vai a oggi|回到今天|今日へ|오늘로 가기|اذهب إلى اليوم|आज पर जाएँ|К сегодняшнему дню
paso|¿Qué paso diste hoy hacia tu cumbre?|What step did you take toward your summit today?|Que passo você deu hoje rumo ao seu cume?|Quel pas as-tu fait aujourd'hui vers ton sommet ?|Welchen Schritt bist du heute zu deinem Gipfel gegangen?|Che passo hai fatto oggi verso la tua vetta?|今天你向顶峰迈出了哪一步？|今日、頂に向けてどんな一歩を踏み出しましたか？|오늘 정상을 향해 어떤 걸음을 내디뎠나요?|ما الخطوة التي خطوتها اليوم نحو قمتك؟|आज आपने अपने शिखर की ओर कौन-सा कदम उठाया?|Какой шаг к своей вершине ты сделал сегодня?
pasoantes|¿Qué paso diste este día?|What step did you take that day?|Que passo você deu nesse dia?|Quel pas as-tu fait ce jour-là ?|Welchen Schritt bist du an diesem Tag gegangen?|Che passo hai fatto quel giorno?|那天你迈出了哪一步？|この日はどんな一歩を踏み出しましたか？|이날 어떤 걸음을 내디뎠나요?|ما الخطوة التي خطوتها في ذلك اليوم؟|उस दिन आपने कौन-सा कदम उठाया?|Какой шаг ты сделал в этот день?
escribir|Escribir|Write|Escrever|Écrire|Schreiben|Scrivi|书写|書く|쓰기|اكتب|लिखें|Написать
foto|Foto|Photo|Foto|Photo|Foto|Foto|照片|写真|사진|صورة|फ़ोटो|Фото
foto1|Ver la foto|View photo|Ver a foto|Voir la photo|Foto ansehen|Vedi la foto|查看照片|写真を見る|사진 보기|عرض الصورة|फ़ोटो देखें|Посмотреть фото
victorias|Victorias de hoy|Today's wins|Vitórias de hoje|Victoires du jour|Erfolge des Tages|Vittorie di oggi|今日的胜利|今日の勝利|오늘의 승리|انتصارات اليوم|आज की जीत|Победы дня
aprendizaje|Aprendizaje|What I learned|Aprendizado|Ce que j'ai appris|Gelernt|Cosa ho imparato|学到的|学んだこと|배운 점|ما تعلمته|सीख|Чему я научился
gratitud|Gratitud|Gratitude|Gratidão|Gratitude|Dankbarkeit|Gratitudine|感恩|感謝|감사|الامتنان|आभार|Благодарность
guardar|Guardar|Save|Salvar|Enregistrer|Speichern|Salva|保存|保存|저장|حفظ|सहेजें|Сохранить
cancelar|Cancelar|Cancel|Cancelar|Annuler|Abbrechen|Annulla|取消|キャンセル|취소|إلغاء|रद्द करें|Отмена
escrito|escrito|written|escrito|écrit|beschrieben|scritto|已书写|記入あり|작성됨|مكتوب|लिखा हुआ|записано
metas|Metas del mes|Goals of the month|Metas do mês|Objectifs du mois|Ziele des Monats|Obiettivi del mese|本月目标|今月の目標|이달의 목표|أهداف الشهر|महीने के लक्ष्य|Цели месяца
logros|Logros|Achievements|Conquistas|Réussites|Erreichtes|Traguardi|成就|達成したこと|이룬 일|الإنجازات|उपलब्धियाँ|Достижения
agradecido|Agradecido por|Grateful for|Grato por|Reconnaissant pour|Dankbar für|Grato per|感恩之事|感謝していること|감사한 일|ممتنّ لـ|किसके लिए आभारी|Благодарен за
vaciomes|Este mes aún no tiene metas ni balance escrito.|This month has no goals or written review yet.|Este mês ainda não tem metas nem balanço escrito.|Ce mois n'a pas encore d'objectifs ni de bilan.|Dieser Monat hat noch keine Ziele und keinen Rückblick.|Questo mese non ha ancora obiettivi né bilancio.|本月还没有目标或总结。|今月はまだ目標も振り返りもありません。|이번 달에는 아직 목표나 돌아보기가 없습니다.|لا توجد أهداف أو مراجعة مكتوبة لهذا الشهر بعد.|इस महीने का अभी कोई लक्ष्य या लेखा-जोखा नहीं है।|В этом месяце пока нет целей и итогов.
ndias|días en el cuaderno|days in the notebook|dias no caderno|jours dans le carnet|Tage im Notizbuch|giorni nel quaderno|天已记录|日分の記録|일의 기록|أيام في الدفتر|दिन डायरी में|дней в тетради
nfotos|fotos|photos|fotos|photos|Fotos|foto|张照片|枚の写真|장의 사진|صور|फ़ोटो|фото
mejor|Lo mejor del año|Best of the year|O melhor do ano|Le meilleur de l'année|Das Beste des Jahres|Il meglio dell'anno|年度最佳|今年のいちばん|올해 최고의 순간|أفضل ما في السنة|साल का सबसे अच्छा|Лучшее за год
sigue|Objetivos del próximo año|Goals for next year|Objetivos do próximo ano|Objectifs de l'année prochaine|Ziele für nächstes Jahr|Obiettivi del prossimo anno|明年的目标|来年の目標|내년의 목표|أهداف السنة القادمة|अगले साल के लक्ष्य|Цели на следующий год
vacioanio|El balance de este año aún está por escribirse.|This year's review is yet to be written.|O balanço deste ano ainda está por escrever.|Le bilan de cette année reste à écrire.|Der Rückblick auf dieses Jahr ist noch zu schreiben.|Il bilancio di quest'anno è ancora da scrivere.|今年的总结还未写下。|今年の振り返りはこれからです。|올해의 돌아보기는 아직 쓰이지 않았습니다.|مراجعة هذه السنة لم تُكتب بعد.|इस साल का लेखा-जोखा अभी लिखना बाकी है।|Итоги этого года ещё не написаны.
sinfotos|Las fotos de tus recuerdos se guardan aquí, en orden.|Photos of your memories are kept here, in order.|As fotos das suas lembranças ficam aqui, em ordem.|Les photos de tes souvenirs sont gardées ici, dans l'ordre.|Hier liegen die Fotos deiner Erinnerungen, der Reihe nach.|Le foto dei tuoi ricordi sono qui, in ordine.|你的回忆照片会按顺序保存在这里。|思い出の写真が順番にここに並びます。|추억의 사진이 여기에 순서대로 보관됩니다.|تُحفظ صور ذكرياتك هنا بالترتيب.|आपकी यादों की फ़ोटो यहाँ क्रम से रहती हैं।|Фото твоих воспоминаний хранятся здесь по порядку.
armar|Armar mi álbum|Build my album|Montar meu álbum|Créer mon album|Mein Album gestalten|Crea il mio album|制作我的相册|アルバムを作る|내 앨범 만들기|أنشئ ألبومي|मेरा एल्बम बनाएँ|Собрать мой альбом
letra|Tipo de letra|Handwriting style|Tipo de letra|Type d'écriture|Schriftart|Tipo di scrittura|字体|文字の種類|글씨체|نوع الخط|लिखावट|Шрифт
letrad|Cambia todo lo que has escrito, también al imprimir.|Changes everything you've written, in print too.|Muda tudo o que você escreveu, também na impressão.|S'applique à tout ce que tu as écrit, à l'impression aussi.|Gilt für alles, was du geschrieben hast, auch beim Drucken.|Cambia tutto ciò che hai scritto, anche in stampa.|应用于你写的所有内容，包括打印。|書いた内容すべてに適用され、印刷にも反映されます。|쓴 내용 전체에 적용되며 인쇄에도 반영됩니다.|يغيّر كل ما كتبته، وعند الطباعة أيضًا.|आपके लिखे सब कुछ पर लागू, प्रिंट में भी।|Меняет всё написанное, в том числе при печати.
l_pluma|Pluma|Fountain pen|Caneta|Plume|Füller|Stilografica|钢笔|万年筆|만년필|قلم حبر|कलम|Перо
l_cursiva|Cursiva|Cursive|Cursiva|Cursive|Kursiv|Corsivo|草书|筆記体|필기체|متصل|घसीट|Курсив
l_clara|Clara|Clear|Clara|Claire|Klar|Chiara|清晰|読みやすい|또렷한|واضح|साफ़|Чёткий
l_lapiz|Lápiz|Pencil|Lápis|Crayon|Bleistift|Matita|铅笔|鉛筆|연필|قلم رصاص|पेंसिल|Карандаш
l_imprenta|Imprenta|Print|Imprensa|Imprimerie|Druckschrift|Stampatello|印刷体|活字体|인쇄체|مطبوع|छपाई|Печатный
ejemplo|Hoy subí un paso más|One more step today|Hoje subi mais um passo|Un pas de plus|Heute ein Schritt mehr|Oggi un passo in più|今天又进一步|今日も一歩|오늘도 한 걸음|خطوة أخرى اليوم|आज एक कदम और|Ещё один шаг
imprimir|Imprimir|Print|Imprimir|Imprimer|Drucken|Stampa|打印|印刷|인쇄|طباعة|प्रिंट करें|Печать
impt|Imprimir mi cuaderno|Print my notebook|Imprimir meu caderno|Imprimer mon carnet|Mein Notizbuch drucken|Stampa il mio quaderno|打印我的笔记本|ノートを印刷|내 노트 인쇄|طباعة دفتري|मेरी डायरी प्रिंट करें|Напечатать мою тетрадь
impd|Elige el año y qué incluir. Sale en tamaño A5; puedes imprimirlo o guardarlo como PDF.|Choose the year and what to include. It comes out in A5; you can print it or save it as a PDF.|Escolha o ano e o que incluir. Sai em tamanho A5; você pode imprimir ou salvar como PDF.|Choisis l'année et ce qu'il faut inclure. Au format A5 ; tu peux l'imprimer ou l'enregistrer en PDF.|Wähle das Jahr und den Inhalt. Im Format A5; du kannst es drucken oder als PDF speichern.|Scegli l'anno e cosa includere. In formato A5; puoi stamparlo o salvarlo come PDF.|选择年份和内容。A5 尺寸，可打印或保存为 PDF。|年と内容を選びます。A5サイズで、印刷またはPDF保存ができます。|연도와 포함할 내용을 고르세요. A5 크기로 인쇄하거나 PDF로 저장할 수 있습니다.|اختر السنة وما تريد تضمينه. بمقاس A5، ويمكنك طباعته أو حفظه بصيغة PDF.|साल और सामग्री चुनें। A5 आकार में; प्रिंट करें या PDF के रूप में सहेजें।|Выбери год и содержание. Формат A5: можно напечатать или сохранить в PDF.
portada|Portada|Cover|Capa|Couverture|Einband|Copertina|封面|表紙|표지|الغلاف|आवरण|Обложка
fondo|Fondo marfil|Ivory background|Fundo marfim|Fond ivoire|Elfenbein-Hintergrund|Sfondo avorio|象牙色背景|アイボリーの背景|아이보리 배경|خلفية عاجية|हाथीदाँत रंग की पृष्ठभूमि|Фон слоновой кости
preparando|Preparando…|Preparing…|Preparando…|Préparation…|Wird vorbereitet…|Preparazione…|准备中…|準備中…|준비 중…|جارٍ التحضير…|तैयार हो रहा है…|Подготовка…
impnada|Ese año no tiene nada de lo que elegiste.|That year has nothing from what you chose.|Esse ano não tem nada do que você escolheu.|Cette année ne contient rien de ce que tu as choisi.|Für dieses Jahr gibt es nichts davon.|Quell'anno non ha nulla di ciò che hai scelto.|该年份没有所选内容。|その年には選んだ内容がありません。|그 해에는 선택한 내용이 없습니다.|لا يوجد في تلك السنة شيء مما اخترته.|उस साल में चुनी हुई कोई सामग्री नहीं है।|За этот год нет ничего из выбранного.
cerrarc|Cerrar el cuaderno|Close the notebook|Fechar o caderno|Fermer le carnet|Notizbuch schließen|Chiudi il quaderno|合上笔记本|ノートを閉じる|노트 덮기|أغلق الدفتر|डायरी बंद करें|Закрыть тетрадь
salir|Salir|Exit|Sair|Quitter|Verlassen|Esci|退出|終了|나가기|خروج|बाहर निकलें|Выйти
abrirb|Abrir mi Brújula|Open my Compass|Abrir minha Bússola|Ouvrir ma Boussole|Meinen Kompass öffnen|Apri la mia Bussola|打开我的指南针|コンパスを開く|내 나침반 열기|افتح بوصلتي|मेरा कम्पास खोलें|Открыть мой Компас
cumbre|Mi cumbre|My summit|Meu cume|Mon sommet|Mein Gipfel|La mia vetta|我的顶峰|わたしの頂|나의 정상|قمتي|मेरा शिखर|Моя вершина
sincumbre|Escribe tu cumbre|Write your summit|Escreva seu cume|Écris ton sommet|Schreib deinen Gipfel|Scrivi la tua vetta|写下你的顶峰|頂を書こう|정상을 적어 보세요|اكتب قمتك|अपना शिखर लिखें|Напиши свою вершину
edpag|Editar páginas|Edit pages|Editar páginas|Modifier les pages|Seiten bearbeiten|Modifica pagine|编辑页面|ページを編集|페이지 편집|تعديل الصفحات|पन्ने संपादित करें|Изменить страницы
revista|Hojear como revista|View as a magazine|Folhear como revista|Feuilleter en magazine|Als Magazin ansehen|Sfoglia come rivista|杂志模式浏览|雑誌のように見る|잡지처럼 보기|تصفّح كمجلة|पत्रिका की तरह देखें|Листать как журнал
revistac|Revista|Magazine|Revista|Magazine|Magazin|Rivista|杂志|雑誌|잡지|مجلة|पत्रिका|Журнал
editar|Editar|Edit|Editar|Modifier|Bearbeiten|Modifica|编辑|編集|편집|تعديل|संपादित करें|Изменить
color|Color de la tapa|Cover color|Cor da capa|Couleur de la couverture|Farbe des Einbands|Colore della copertina|封面颜色|表紙の色|표지 색|لون الغلاف|आवरण का रंग|Цвет обложки
c_burdeos|Burdeos|Burgundy|Bordô|Bordeaux|Bordeaux|Bordeaux|酒红|ボルドー|버건디|خمري|बरगंडी|Бордовый
c_azul|Azul|Blue|Azul|Bleu|Blau|Blu|蓝色|青|파랑|أزرق|नीला|Синий
c_verde|Verde|Green|Verde|Vert|Grün|Verde|绿色|緑|초록|أخضر|हरा|Зелёный
c_grafito|Grafito|Graphite|Grafite|Graphite|Graphit|Grafite|石墨灰|グラファイト|흑연색|رمادي داكن|ग्रेफ़ाइट|Графит
c_miel|Miel|Honey|Mel|Miel|Honig|Miele|蜜色|はちみつ色|꿀색|عسلي|शहद|Медовый
c_ciruela|Ciruela|Plum|Ameixa|Prune|Pflaume|Prugna|梅紫|プラム|자두색|برقوقي|आलूबुखारा|Сливовый
estante|Mis cuadernos por año|My notebooks by year|Meus cadernos por ano|Mes carnets par année|Meine Notizbücher nach Jahr|I miei quaderni per anno|按年份的笔记本|年ごとのノート|연도별 노트|دفاتري حسب السنة|साल के अनुसार मेरी डायरियाँ|Мои тетради по годам
otroanio|Abrir el cuaderno de un año anterior|Open an earlier year's notebook|Abrir o caderno de um ano anterior|Ouvrir le carnet d'une année précédente|Notizbuch eines früheren Jahres öffnen|Apri il quaderno di un anno precedente|打开更早年份的笔记本|前の年のノートを開く|이전 해의 노트 열기|افتح دفتر سنة سابقة|पिछले साल की डायरी खोलें|Открыть тетрадь за более ранний год
sub|Hojea tu día, tu mes, tu año y tu álbum|Leaf through your day, month, year and album|Folheie seu dia, mês, ano e álbum|Feuillette ton jour, ton mois, ton année et ton album|Blättere durch Tag, Monat, Jahr und Album|Sfoglia giorno, mese, anno e album|翻阅你的日、月、年和相册|日・月・年・アルバムをめくる|하루, 한 달, 한 해와 앨범을 넘겨 보세요|تصفّح يومك وشهرك وسنتك وألبومك|अपना दिन, महीना, साल और एल्बम पलटें|Листай свой день, месяц, год и альбом
"""
filas = [l.split("|") for l in T.strip().splitlines()]
for f in filas: assert len(f) == 13, f[0]
with open(f"{RAIZ}/assets/cuaderno/textos.js", "w", encoding="utf-8") as o:
    o.write("/* Generado por tools/cuaderno_textos.py: no editar aquí. */\nwindow.CUADERNO_TEXTOS = " + json.dumps({f[0]: dict(zip(ID, f[1:])) for f in filas}, ensure_ascii=False, indent=0) + ";\n")
for i, idi in enumerate(ID):
    p = f"{RAIZ}/res/values{'' if idi == 'es' else '-' + idi}/strings.xml"; s = open(p, encoding="utf-8").read()
    for f in filas:
        if f[0] not in ("titulo", "sub"): continue
        k = "cuaderno_" + f[0]; v = f[i + 1].replace("'", "\\'")
        s = re.sub(rf'\n    <string name="{k}">.*?</string>', "", s); s = s.replace("</resources>", f'    <string name="{k}">{v}</string>\n</resources>')
    open(p, "w", encoding="utf-8").write(s)
print(len(filas), "textos")
