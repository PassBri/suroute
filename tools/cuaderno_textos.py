#!/usr/bin/env python3
"""«Mi cuaderno» en los 12 idiomas: assets/cuaderno/textos.js (el motor) y el botón de las apps (res/values*/strings.xml).
Cada línea: clave|es|en|pt|fr|de|it|zh|ja|ko|ar|hi|ru
Uso: python3 tools/cuaderno_textos.py && python3 tools/ios_textos.py"""
import html, json, os, re
RAIZ = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main")
ID = ["es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru"]
T = """
stickers|Stickers|Stickers|Adesivos|Autocollants|Sticker|Adesivi|贴纸|ステッカー|스티커|ملصقات|स्टिकर|Стикеры
stpega|Toca la página donde quieres pegarlo|Tap the page where you want to stick it|Toque a página onde quer colar|Touchez la page où le coller|Tippe auf die Seite, wo er kleben soll|Tocca la pagina dove vuoi attaccarlo|点按要贴的页面位置|貼りたいページの場所をタップ|붙일 페이지 위치를 누르세요|المس الصفحة حيث تريد لصقه|जहाँ चिपकाना है, उस पन्ने पर टैप करें|Нажмите на страницу, куда приклеить
st_logre|¡Lo logré!|I did it!|Consegui!|J’ai réussi !|Geschafft!|Ce l’ho fatta!|我做到了！|できた！|해냈다!|لقد نجحت!|मैंने कर दिखाया!|Я смог!
st_paso|Paso a paso|Step by step|Passo a passo|Pas à pas|Schritt für Schritt|Passo dopo passo|一步一步|一歩ずつ|한 걸음씩|خطوة بخطوة|कदम दर कदम|Шаг за шагом
st_cumbre|¡Cumbre!|Summit!|Cume!|Sommet !|Gipfel!|Cima!|登顶！|登頂！|정상!|القمة!|शिखर!|Вершина!
girar|Girar|Rotate|Girar|Tourner|Drehen|Ruota|旋转|回転|회전|تدوير|घुमाएँ|Повернуть
masgrande|Más grande|Bigger|Maior|Plus grand|Größer|Più grande|放大|大きく|크게|أكبر|बड़ा|Больше
maschico|Más pequeño|Smaller|Menor|Plus petit|Kleiner|Più piccolo|缩小|小さく|작게|أصغر|छोटा|Меньше
hecha|Hecha|Done|Feita|Fait|Erledigt|Fatta|已完成|済み|완료|منجزة|पूरा|Сделано
quitar|Quitar|Remove|Remover|Retirer|Entfernen|Rimuovi|删除|削除|삭제|إزالة|हटाएँ|Убрать
hora|Hora|Time|Hora|Heure|Uhrzeit|Ora|时间|時刻|시간|الساعة|समय|Время
agregaract|Agregar actividad|Add activity|Adicionar atividade|Ajouter une activité|Aktivität hinzufügen|Aggiungi attività|添加活动|予定を追加|활동 추가|إضافة نشاط|गतिविधि जोड़ें|Добавить дело
continua|continúa|continued|continua|suite|Fortsetzung|continua|续|つづき|이어서|تتمة|जारी|продолжение
agenda|Agenda|Planner|Agenda|Agenda|Tagesplan|Agenda|日程|手帳|일정|الأجندة|दिनचर्या|Ежедневник
intencion|Intención del día|Intention for the day|Intenção do dia|Intention du jour|Absicht des Tages|Intenzione del giorno|今日的意图|今日の意図|오늘의 의도|نية اليوم|आज का इरादा|Намерение дня
cumbresdia|Las 3 cumbres del día|The day's 3 summits|Os 3 cumes do dia|Les 3 sommets du jour|Die 3 Gipfel des Tages|Le 3 cime del giorno|当天的 3 座山峰|その日の3つの頂|그날의 3개 봉우리|قمم اليوم الثلاث|दिन के 3 शिखर|3 вершины дня
actividades|Actividades|Activities|Atividades|Activités|Aktivitäten|Attività|活动|予定|활동|الأنشطة|गतिविधियाँ|Дела
habitos|Hábitos|Habits|Hábitos|Habitudes|Gewohnheiten|Abitudini|习惯|習慣|습관|العادات|आदतें|Привычки
energia|Energía|Energy|Energia|Énergie|Energie|Energia|精力|エネルギー|에너지|الطاقة|ऊर्जा|Энергия
clima|Clima interior|Inner weather|Clima interior|Météo intérieure|Inneres Wetter|Clima interiore|内心天气|心の天気|마음 날씨|الطقس الداخلي|अंदर का मौसम|Внутренняя погода
masact|+{n} más en «Tu día»|+{n} more in "Your day"|+{n} a mais em «Seu dia»|+{n} de plus dans « Ta journée »|+{n} weitere in „Dein Tag“|+{n} in più in «La tua giornata»|「你的一天」中还有 {n} 项|「あなたの一日」にあと{n}件|‘나의 하루’에 {n}개 더|+{n} أخرى في «يومك»|«आपका दिन» में {n} और|ещё {n} в «Вашем дне»
nde|{n} de {m}|{n} of {m}|{n} de {m}|{n} sur {m}|{n} von {m}|{n} su {m}|{n} / {m}|{n} / {m}|{n} / {m}|{n} من {m}|{m} में से {n}|{n} из {m}
veragenda|Ver mi agenda en el cuaderno|See my planner in the notebook|Ver minha agenda no caderno|Voir mon agenda dans le carnet|Meinen Tagesplan im Notizbuch ansehen|Vedi la mia agenda nel quaderno|在笔记本中查看我的日程|ノートで手帳を見る|노트에서 내 일정 보기|عرض أجندتي في الدفتر|डायरी में मेरी दिनचर्या देखें|Мой ежедневник в тетради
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
armar|Imprimir y compartir|Print and share|Imprimir e compartilhar|Imprimer et partager|Drucken und teilen|Stampa e condividi|打印与分享|印刷と共有|인쇄 및 공유|طباعة ومشاركة|प्रिंट और साझा करें|Печать и отправка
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
edpag|Diseño del álbum|Album design|Design do álbum|Design de l'album|Albumdesign|Design dell'album|相册设计|アルバムのデザイン|앨범 디자인|تصميم الألبوم|एल्बम का डिज़ाइन|Дизайн альбома
acomodar|Acomodar esta página|Arrange this page|Arrumar esta página|Disposer cette page|Diese Seite anordnen|Sistema questa pagina|排列此页|このページを整える|이 페이지 배치하기|رتّب هذه الصفحة|यह पन्ना सजाएँ|Расставить эту страницу
pagina|Página|Page|Página|Page|Seite|Pagina|页|ページ|페이지|صفحة|पन्ना|Страница
masdatos|Más datos|More details|Mais dados|Plus de détails|Mehr Angaben|Altri dati|更多信息|詳しい情報|자세한 정보|تفاصيل أكثر|और जानकारी|Подробнее
a_fotos|Fotos de esta página|Photos on this page|Fotos desta página|Photos de cette page|Fotos dieser Seite|Foto di questa pagina|此页的照片|このページの写真|이 페이지의 사진|صور هذه الصفحة|इस पन्ने की फ़ोटो|Фото на этой странице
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
tcumbre|Cumbre|Summit|Cume|Sommet|Gipfel|Vetta|顶峰|頂|정상|القمة|शिखर|Вершина
sostienen|Metas que la sostienen|Goals that hold it up|Metas que a sustentam|Objectifs qui le soutiennent|Ziele, die ihn tragen|Obiettivi che la sostengono|支撑它的目标|頂を支える目標|정상을 받치는 목표|الأهداف التي تسندها|इसे थामने वाले लक्ष्य|Цели, на которых она держится
sinmetas|Este año aún no tiene metas. Las que escribas en Mi ruta aparecerán aquí.|This year has no goals yet. The ones you write in My route will appear here.|Este ano ainda não tem metas. As que você escrever em Minha rota aparecerão aqui.|Cette année n'a pas encore d'objectifs. Ceux que tu écriras dans Ma route apparaîtront ici.|Dieses Jahr hat noch keine Ziele. Was du in deiner Route notierst, erscheint hier.|Quest'anno non ha ancora obiettivi. Quelli che scriverai nel tuo percorso appariranno qui.|今年还没有目标。你在路线中写下的目标会显示在这里。|今年の目標はまだありません。ルートに書いた目標がここに表示されます。|올해는 아직 목표가 없습니다. 내 루트에 적은 목표가 여기에 나타납니다.|لا أهداف لهذه السنة بعد. ما تكتبه في مسارك سيظهر هنا.|इस साल अभी कोई लक्ष्य नहीं है। अपने मार्ग में लिखे लक्ष्य यहाँ दिखेंगे।|В этом году пока нет целей. Те, что ты запишешь в своём маршруте, появятся здесь.
ascenso|Mi ascenso|My ascent|Minha subida|Mon ascension|Mein Aufstieg|La mia ascesa|我的攀登|わたしの登り|나의 등반|صعودي|मेरी चढ़ाई|Моё восхождение
ascensod|La altura es el avance de tus metas del año; la forma, los pasos de cada mes.|The height is the progress of your goals for the year; the shape, each month's steps.|A altura é o avanço das suas metas do ano; a forma, os passos de cada mês.|La hauteur, c'est l'avancée de tes objectifs de l'année ; la forme, les pas de chaque mois.|Die Höhe zeigt den Fortschritt deiner Jahresziele, die Form die Schritte jedes Monats.|L'altezza è il progresso dei tuoi obiettivi dell'anno; la forma, i passi di ogni mese.|高度是年度目标的进展，形状是每月的脚步。|高さは今年の目標の進み具合、形は月ごとの歩みです。|높이는 올해 목표의 진행도, 모양은 매달의 걸음입니다.|الارتفاع هو تقدّم أهدافك في السنة، والشكل خطوات كل شهر.|ऊँचाई साल के लक्ष्यों की प्रगति है; आकार हर महीने के कदम।|Высота — прогресс целей года, форма — шаги каждого месяца.
pasosd|pasos dados|steps taken|passos dados|pas accomplis|Schritte gegangen|passi fatti|已迈步数|歩んだ歩数|내디딘 걸음|خطوات تمّت|उठाए गए कदम|шагов сделано
metasc|metas del mes cumplidas|monthly goals met|metas do mês cumpridas|objectifs du mois atteints|Monatsziele erreicht|obiettivi del mese raggiunti|月度目标完成|達成した月の目標|달성한 월 목표|أهداف شهرية تحققت|महीने के लक्ष्य पूरे|целей месяца достигнуто
sinpasos|Marca un paso en una meta del mes y tu ascenso empezará a dibujarse.|Mark a step on a monthly goal and your ascent will begin to take shape.|Marque um passo em uma meta do mês e sua subida começará a se desenhar.|Marque un pas dans un objectif du mois et ton ascension commencera à se dessiner.|Markiere einen Schritt bei einem Monatsziel, und dein Aufstieg nimmt Gestalt an.|Segna un passo in un obiettivo del mese e la tua ascesa inizierà a disegnarsi.|在月度目标中标记一步，你的攀登就会开始成形。|今月の目標に一歩を記すと、登りの線が描かれ始めます。|월 목표에 한 걸음을 표시하면 등반이 그려지기 시작합니다.|ضع علامة خطوة في هدف شهري وسيبدأ صعودك بالظهور.|महीने के किसी लक्ष्य में एक कदम दर्ज करें, आपकी चढ़ाई बनने लगेगी।|Отметь шаг в цели месяца, и твоё восхождение начнёт вырисовываться.
coronado|Lo que ya coronaste|What you have already summited|O que você já conquistou|Ce que tu as déjà conquis|Was du schon bezwungen hast|Ciò che hai già conquistato|你已登顶的|すでに登りきったもの|이미 오른 정상|ما بلغتَ قمّته|जो आप जीत चुके हैं|Что ты уже покорил
sincoronar|Aquí quedará cada meta que corones.|Every goal you complete will be kept here.|Aqui ficará cada meta que você conquistar.|Ici restera chaque objectif que tu atteindras.|Hier bleibt jedes Ziel, das du erreichst.|Qui resterà ogni obiettivo che raggiungerai.|你完成的每个目标都会留在这里。|達成した目標がここに残ります。|이룬 목표가 모두 여기에 남습니다.|هنا سيبقى كل هدف تبلغه.|आपका हर पूरा लक्ष्य यहाँ रहेगा।|Здесь останется каждая достигнутая цель.
titulor|Título|Title|Título|Titre|Titel|Titolo|标题|タイトル|제목|العنوان|शीर्षक|Заголовок
notap|+ nota|+ note|+ nota|+ note|+ Notiz|+ nota|+ 备注|+ メモ|+ 메모|+ ملاحظة|+ नोट|+ заметка
escribenota|Escribe una nota|Write a note|Escreva uma nota|Écris une note|Schreib eine Notiz|Scrivi una nota|写一条备注|メモを書く|메모 쓰기|اكتب ملاحظة|एक नोट लिखें|Напиши заметку
encuadre|Encuadre y filtros|Crop and filters|Enquadramento e filtros|Cadrage et filtres|Zuschnitt und Filter|Ritaglio e filtri|裁剪和滤镜|切り抜きとフィルター|자르기와 필터|القص والمرشحات|क्रॉप और फ़िल्टर|Кадр и фильтры
sacar|Sacar del álbum|Take out of the album|Tirar do álbum|Retirer de l'album|Aus dem Album nehmen|Togli dall'album|从相册移出|アルバムから外す|앨범에서 빼기|إخراج من الألبوم|एल्बम से हटाएँ|Убрать из альбома
sacarq|¿Sacarlo del álbum? No se borra: puedes volver a incluirlo en «Contenido».|Take it out of the album? It isn't deleted: you can add it back under Contents.|Tirar do álbum? Não é apagado: você pode incluir de novo em «Conteúdo».|Le retirer de l'album ? Il n'est pas supprimé : tu peux le remettre dans « Contenu ».|Aus dem Album nehmen? Es wird nicht gelöscht: Unter „Inhalt“ kannst du es wieder aufnehmen.|Toglierlo dall'album? Non viene eliminato: puoi rimetterlo in «Contenuto».|从相册移出？不会删除，可在“内容”中重新加入。|アルバムから外しますか？削除はされず、「内容」からいつでも戻せます。|앨범에서 뺄까요? 삭제되지 않으며 ‘내용’에서 다시 넣을 수 있습니다.|إخراجه من الألبوم؟ لن يُحذف: يمكنك إعادته من «المحتوى».|एल्बम से हटाएँ? यह मिटेगा नहीं: «सामग्री» में फिर जोड़ सकते हैं।|Убрать из альбома? Он не удалится: вернуть можно в «Содержании».
si|Sí|Yes|Sim|Oui|Ja|Sì|是|はい|예|نعم|हाँ|Да
no|No|No|Não|Non|Nein|No|否|いいえ|아니요|لا|नहीं|Нет
masrec|Aquí va tu próximo recuerdo|Your next memory goes here|Aqui vai sua próxima lembrança|Ton prochain souvenir vient ici|Hier kommt deine nächste Erinnerung hin|Qui va il tuo prossimo ricordo|下一个回忆放在这里|次の思い出はここに|다음 추억이 들어갈 자리|هنا ذكراك القادمة|आपकी अगली याद यहाँ|Здесь будет твоё следующее воспоминание
agfoto|Agregar foto|Add photo|Adicionar foto|Ajouter une photo|Foto hinzufügen|Aggiungi foto|添加照片|写真を追加|사진 추가|أضف صورة|फ़ोटो जोड़ें|Добавить фото
esrec|Escribir un recuerdo|Write a memory|Escrever uma lembrança|Écrire un souvenir|Eine Erinnerung schreiben|Scrivi un ricordo|写下回忆|思い出を書く|추억 쓰기|اكتب ذكرى|एक याद लिखें|Записать воспоминание
hojat|Tipo de hoja|Page style|Tipo de folha|Type de page|Seitenart|Tipo di pagina|页面样式|ページの種類|속지 종류|نوع الصفحة|पन्ने का प्रकार|Тип страницы
h_rayas|Rayas|Lines|Pautada|Lignes|Liniert|Righe|横线|罫線|줄|مسطّرة|रेखाएँ|Линейка
h_puntos|Puntos|Dots|Pontos|Points|Punkte|Puntini|点阵|ドット|점|نقاط|बिंदु|Точки
h_cuadros|Cuadros|Grid|Quadros|Carreaux|Kariert|Quadretti|方格|方眼|모눈|مربعات|खाने|Клетка
h_lisa|Lisa|Plain|Lisa|Unie|Blanko|Bianca|空白|無地|무지|سادة|सादा|Без линий
nombret|Nombre en la tapa|Name on the cover|Nome na capa|Nom sur la couverture|Name auf dem Einband|Nome in copertina|封面上的名字|表紙の名前|표지 이름|الاسم على الغلاف|आवरण पर नाम|Имя на обложке
descargar|Descargar|Download|Baixar|Télécharger|Herunterladen|Scarica|下载|ダウンロード|다운로드|تنزيل|डाउनलोड करें|Скачать
d_cuaderno|Mi cuaderno|My notebook|Meu caderno|Mon carnet|Mein Notizbuch|Il mio quaderno|我的笔记本|わたしのノート|나의 노트|دفتري|मेरी डायरी|Моя тетрадь
d_cuadernod|Para guardar: tu cumbre, tus días y tu álbum como lo diseñaste.|To keep: your summit, your days and your album as you designed it.|Para guardar: seu cume, seus dias e seu álbum como você o criou.|À garder : ton sommet, tes jours et ton album tel que tu l'as conçu.|Zum Aufbewahren: dein Gipfel, deine Tage und dein Album, wie du es gestaltet hast.|Da conservare: la tua vetta, i tuoi giorni e il tuo album come l'hai creato.|用于珍藏：你的顶峰、你的日子和你设计的相册。|残すために：あなたの頂、日々、デザインしたままのアルバム。|간직하기 위해: 나의 정상, 하루하루, 직접 꾸민 앨범.|للاحتفاظ: قمتك وأيامك وألبومك كما صمّمته.|सँजोने के लिए: आपका शिखर, आपके दिन और आपका बनाया एल्बम।|На память: твоя вершина, твои дни и альбом, каким ты его создал.
d_informe|Informe de mi cumbre|My summit report|Relatório do meu cume|Rapport de mon sommet|Bericht zu meinem Gipfel|Rapporto della mia vetta|我的顶峰报告|わたしの頂レポート|나의 정상 보고서|تقرير قمتي|मेरे शिखर की रिपोर्ट|Отчёт о моей вершине
d_informed|Para revisar y mostrar: avance, campamentos y firmas.|To review and share: progress, camps and signatures.|Para revisar e mostrar: progresso, acampamentos e assinaturas.|À revoir et à montrer : progression, camps et signatures.|Zum Prüfen und Zeigen: Fortschritt, Lager und Unterschriften.|Da rivedere e mostrare: progressi, campi e firme.|用于回顾和展示：进展、营地和签名。|見直しと共有のために：進み具合、キャンプ、署名。|점검하고 보여 주기 위해: 진행, 캠프, 서명.|للمراجعة والعرض: التقدّم والمخيمات والتوقيعات.|देखने और दिखाने के लिए: प्रगति, शिविर और हस्ताक्षर।|Для обзора и показа: прогресс, лагеря и подписи.
d_completo|Completo|Full|Completo|Complet|Vollständig|Completo|完整|全体|전체|كامل|पूरी|Полный
d_resumen|Resumen ejecutivo|Executive summary|Resumo executivo|Résumé exécutif|Kurzfassung|Sintesi|摘要|要約|요약|ملخّص|संक्षिप्त सारांश|Краткая сводка
d_sin|Primero escribe tu cumbre en la Brújula.|First write your summit in the Compass.|Primeiro escreva seu cume na Bússola.|Écris d'abord ton sommet dans la Boussole.|Schreib zuerst deinen Gipfel in den Kompass.|Prima scrivi la tua vetta nella Bussola.|请先在指南针中写下你的顶峰。|まずコンパスに頂を書いてください。|먼저 나침반에 정상을 적어 주세요.|اكتب قمتك أولًا في البوصلة.|पहले कम्पास में अपना शिखर लिखें।|Сначала запиши свою вершину в Компасе.
ptit|Portada del álbum|Album cover|Capa do álbum|Couverture de l'album|Albumeinband|Copertina dell'album|相册封面|アルバムの表紙|앨범 표지|غلاف الألبوم|एल्बम का आवरण|Обложка альбома
abrira|Abrir el álbum|Open the album|Abrir o álbum|Ouvrir l'album|Album öffnen|Apri l'album|打开相册|アルバムを開く|앨범 열기|افتح الألبوم|एल्बम खोलें|Открыть альбом
titulot|Título|Title|Título|Titre|Titel|Titolo|标题|タイトル|제목|العنوان|शीर्षक|Название
subt|Subtítulo|Subtitle|Subtítulo|Sous-titre|Untertitel|Sottotitolo|副标题|サブタイトル|부제|العنوان الفرعي|उपशीर्षक|Подзаголовок
pfoto|Foto de la portada|Cover photo|Foto da capa|Photo de couverture|Titelfoto|Foto di copertina|封面照片|表紙の写真|표지 사진|صورة الغلاف|आवरण की फ़ोटो|Фото на обложке
sinf|Sin foto: el logo|No photo: the logo|Sem foto: o logo|Sans photo : le logo|Ohne Foto: das Logo|Senza foto: il logo|无照片：徽标|写真なし：ロゴ|사진 없음: 로고|بلا صورة: الشعار|बिना फ़ोटो: लोगो|Без фото: логотип
carta|Carta de cierre|Closing letter|Carta de encerramento|Lettre de clôture|Abschlussbrief|Lettera di chiusura|结语信|結びの手紙|맺음 편지|رسالة الختام|समापन पत्र|Заключительное письмо
tunota|Tu nota|Your note|Sua nota|Ta note|Deine Notiz|La tua nota|你的笔记|あなたのメモ|나의 메모|ملاحظتك|आपका नोट|Твоя заметка
lepara|Aplicar a|Apply to|Aplicar a|Appliquer à|Anwenden auf|Applica a|应用于|適用する範囲|적용 범위|تطبيق على|कहाँ लागू हो|Применить к
letodo|Todos mis cuadernos y álbumes|All my notebooks and albums|Todos os meus cadernos e álbuns|Tous mes carnets et albums|Alle meine Notizbücher und Alben|Tutti i miei quaderni e album|所有笔记本和相册|すべてのノートとアルバム|모든 노트와 앨범|كل دفاتري وألبوماتي|मेरी सभी डायरियाँ और एल्बम|Во всех тетрадях и альбомах
lecu|Este cuaderno|This notebook|Este caderno|Ce carnet|Dieses Notizbuch|Questo quaderno|本笔记本|このノート|이 노트|هذا الدفتر|यह डायरी|В этой тетради
leal|Este álbum|This album|Este álbum|Cet album|Dieses Album|Questo album|本相册|このアルバム|이 앨범|هذا الألبوم|यह एल्बम|В этом альбоме
estapag|Esta página|This page|Esta página|Cette page|Diese Seite|Questa pagina|本页|このページ|이 페이지|هذه الصفحة|यह पन्ना|На этой странице
izqa|izquierda|left|esquerda|gauche|links|sinistra|左|左|왼쪽|اليسرى|बायाँ|левая
dera|derecha|right|direita|droite|rechts|destra|右|右|오른쪽|اليمنى|दायाँ|правая
l_maquina|Máquina|Typewriter|Máquina|Machine|Schreibmaschine|Macchina|打字机|タイプライター|타자기|آلة كاتبة|टाइपराइटर|Машинка
l_marcador|Marcador|Marker|Marcador|Marqueur|Marker|Pennarello|马克笔|マーカー|마커|قلم تخطيط|मार्कर|Маркер
l_elegante|Elegante|Elegant|Elegante|Élégante|Elegant|Elegante|优雅|エレガント|우아한|أنيق|सुंदर|Изящный
f_fr|La frase|The phrase|A frase|La phrase|Der Satz|La frase|一句话|ひとこと|한마디|العبارة|वाक्य|Фраза
f_su|Subtítulo|Subtitle|Subtítulo|Sous-titre|Untertitel|Sottotitolo|副标题|サブタイトル|부제|العنوان الفرعي|उपशीर्षक|Подзаголовок
f_ca|Carta|Letter|Carta|Lettre|Brief|Lettera|信|手紙|편지|الرسالة|पत्र|Письмо
f_fi|Firma|Signature|Assinatura|Signature|Unterschrift|Firma|签名|署名|서명|التوقيع|हस्ताक्षर|Подпись
f_mano|Texto de la página|Page text|Texto da página|Texte de la page|Text der Seite|Testo della pagina|页面文字|ページの文章|페이지 글|نص الصفحة|पन्ने का पाठ|Текст страницы
f_lema|Lema|Motto|Lema|Devise|Motto|Motto|格言|モットー|좌우명|الشعار|आदर्श वाक्य|Девиз
f_exp|Encabezado de cada viaje|Heading of each trip|Título de cada viagem|En-tête de chaque voyage|Überschrift jeder Reise|Intestazione di ogni viaggio|每次旅行的标题|各旅の見出し|여행별 머리글|عنوان كل رحلة|हर यात्रा का शीर्ष|Заголовок каждой поездки
f_res|Encabezado del resumen|Summary heading|Título do resumo|En-tête du résumé|Überschrift der Übersicht|Intestazione del riepilogo|摘要标题|まとめの見出し|요약 머리글|عنوان الملخّص|सारांश का शीर्ष|Заголовок сводки
f_lug|Título del resumen|Summary title|Nome do resumo|Titre du résumé|Titel der Übersicht|Titolo del riepilogo|摘要名称|まとめのタイトル|요약 제목|اسم الملخّص|सारांश का नाम|Название сводки
editalb|Abrir y editar mi álbum|Open and edit my album|Abrir e editar meu álbum|Ouvrir et modifier mon album|Mein Album öffnen und bearbeiten|Apri e modifica il mio album|打开并编辑我的相册|アルバムを開いて編集|내 앨범 열어 편집|افتح ألبومي وعدّله|मेरा एल्बम खोलें और संपादित करें|Открыть и изменить альбом
editalbd|En el libro escribes, cambias la portada, las fotos, la letra y el diseño.|In the book you write and change the cover, photos, font and design.|No livro você escreve e muda a capa, as fotos, a letra e o design.|Dans le livre, tu écris et changes la couverture, les photos, l'écriture et le design.|Im Buch schreibst du und änderst Einband, Fotos, Schrift und Design.|Nel libro scrivi e cambi copertina, foto, carattere e design.|在相册中书写并更改封面、照片、字体和设计。|本の中で書き、表紙・写真・文字・デザインを変えられます。|책 안에서 글을 쓰고 표지, 사진, 글씨체, 디자인을 바꿉니다.|في الكتاب تكتب وتغيّر الغلاف والصور والخط والتصميم.|किताब में लिखें और आवरण, फ़ोटो, लिखावट व डिज़ाइन बदलें।|В книге ты пишешь и меняешь обложку, фото, шрифт и дизайн.
letrahoja|Letra y hoja|Font and page|Letra e folha|Écriture et page|Schrift und Seite|Carattere e pagina|字体与页面|文字とページ|글씨체와 속지|الخط والصفحة|लिखावट और पन्ना|Шрифт и страница
hito|Mostrarlo en mi cuaderno|Show it in my notebook|Mostrar no meu caderno|L'afficher dans mon carnet|In meinem Notizbuch zeigen|Mostrarlo nel mio quaderno|显示在我的笔记本中|ノートに表示する|내 노트에 표시|اعرضه في دفتري|मेरी डायरी में दिखाएँ|Показать в моей тетради
hitod|Cuando lo logres, sale en «Lo que ya coronaste», solo con su nombre y su fecha. Se ve aunque Ascenso financiero esté bloqueado.|Once achieved, it appears among the summits you've reached, with only its name and date. It shows even while your finances are locked.|Quando você conseguir, aparece entre os cumes conquistados, só com o nome e a data. É visível mesmo com as finanças bloqueadas.|Une fois atteint, il apparaît parmi tes sommets conquis, avec seulement son nom et sa date. Visible même si tes finances sont verrouillées.|Wenn du es erreicht hast, steht es bei deinen bezwungenen Gipfeln, nur mit Name und Datum. Sichtbar, auch wenn deine Finanzen gesperrt sind.|Quando lo raggiungi, appare tra le vette conquistate, solo con nome e data. Si vede anche se le finanze sono bloccate.|达成后，它会出现在你已登顶的列表中，只显示名称和日期。即使财务已锁定也可见。|達成すると、登頂した一覧に名前と日付だけが表示されます。家計がロック中でも見えます。|달성하면 이미 오른 정상 목록에 이름과 날짜만 표시됩니다. 재정이 잠겨 있어도 보입니다.|عند تحقيقه يظهر بين القمم التي بلغتها باسمه وتاريخه فقط. يظهر حتى لو كانت أموالك مقفلة.|पूरा होने पर यह जीते हुए शिखरों में केवल नाम और तारीख के साथ दिखेगा। वित्त लॉक होने पर भी दिखता है।|Когда достигнешь, цель появится среди покорённых вершин, только с названием и датой. Видно, даже если финансы заблокированы.
hitov|Saldrá así: «%1$s»|It will read: “%1$s”|Vai aparecer assim: “%1$s”|Il s'affichera ainsi : « %1$s »|So erscheint es: „%1$s“|Apparirà così: «%1$s»|将显示为：“%1$s”|表示：「%1$s」|이렇게 표시됩니다: “%1$s”|سيظهر هكذا: «%1$s»|ऐसे दिखेगा: “%1$s”|Будет так: «%1$s»
sub|Hojea tu día, tu mes, tu año y tu álbum|Leaf through your day, month, year and album|Folheie seu dia, mês, ano e álbum|Feuillette ton jour, ton mois, ton année et ton album|Blättere durch Tag, Monat, Jahr und Album|Sfoglia giorno, mese, anno e album|翻阅你的日、月、年和相册|日・月・年・アルバムをめくる|하루, 한 달, 한 해와 앨범을 넘겨 보세요|تصفّح يومك وشهرك وسنتك وألبومك|अपना दिन, महीना, साल और एल्बम पलटें|Листай свой день, месяц, год и альбом
"""
filas = [l.split("|") for l in T.strip().splitlines()]
# Las opciones de las páginas del Álbum ya están traducidas en la app: se toman de sus textos (res/values*/strings.xml)
DE_LA_APP = {"diseno": "alb_diseno", "a_comb": "alb_combinacion", "a_sobran": "alb_pg_sobran", "a_antes": "alb_pg_antes", "a_despues": "alb_pg_despues",
    "a_arriba": "alb_pg_a_anterior", "a_abajo": "alb_pg_a_siguiente", "a_recortar": "alb_pg_recortar", "a_fuera": "alb_pg_sacar", "a_sueltas": "alb_pg_sueltas", "a_tam": "alb_pg_tamano", "a_extra": "alb_pg_extra", "a_fondo": "alb_pg_fondo",
    "a_estilo": "alb_pg_estilo", "a_inc": "alb_pg_inclinadas", "a_texto": "alb_pg_texto", "a_adorno": "alb_pg_adorno", "a_todas": "alb_pg_todas", "a_dz": "alb_dz", "a_igual": "alb_dz_igual", "a_sube": "alb_pg_subir", "a_baja": "alb_pg_bajar",
    "a_quita": "alb_pg_quitar", "a_auto": "alb_pg_auto", "a_fo_no": "alb_pg_del_album", "a_es_no": "alb_pg_del_album", "a_ad_no": "alb_ad_ninguno",
    **{"d_" + k: "alb_d_" + k.lower() for k in "ANTIGUO BLANCO PASTEL EXPEDICION NAVIDAD GRADO BEBE SANTANDER".split()}, **{"a_ly_" + k: "alb_pg_" + k.lower() for k in "UNA VERTICAL COMPLETA MARCO DOS TRES CUATRO SEIS".split()},
    **{"a_fo_" + k: "alb_fo_" + k for k in "blanco crema kraft salvia cielo rosa noche lacre".split()}, **{"a_es_" + k: "alb_es_" + k for k in "borde polaroid redonda sombra esquinas cinta".split()}, **{"a_ad_" + k: "alb_ad_" + k for k in "sello montana brujula ramita sol corazon".split()}}
def de_la_app(clave, idi):
    s = open(f"{RAIZ}/res/values{'' if idi == 'es' else '-' + idi}/strings.xml", encoding="utf-8").read()
    v = re.search(rf'<string name="{clave}"[^>]*>(.*?)</string>', s, re.S).group(1)
    return html.unescape(v).replace("\\'", "'").replace('\\"', '"').strip('"')
filas += [[k] + [de_la_app(v, i) for i in ID] for k, v in DE_LA_APP.items()]
for f in filas: assert len(f) == 13, f[0]
with open(f"{RAIZ}/assets/cuaderno/textos.js", "w", encoding="utf-8") as o:
    o.write("/* Generado por tools/cuaderno_textos.py: no editar aquí. */\nwindow.CUADERNO_TEXTOS = " + json.dumps({f[0]: dict(zip(ID, f[1:])) for f in filas}, ensure_ascii=False, indent=0) + ";\n")
for i, idi in enumerate(ID):
    p = f"{RAIZ}/res/values{'' if idi == 'es' else '-' + idi}/strings.xml"; s = open(p, encoding="utf-8").read()
    for f in filas:
        if f[0] not in ("titulo", "sub", "editalb", "editalbd", "hito", "hitod", "hitov", "veragenda"): continue
        k = "cuaderno_" + f[0]; v = f[i + 1].replace("'", "\\'")
        s = re.sub(rf'\n    <string name="{k}">.*?</string>', "", s); s = s.replace("</resources>", f'    <string name="{k}">{v}</string>\n</resources>')
    open(p, "w", encoding="utf-8").write(s)
print(len(filas), "textos")
