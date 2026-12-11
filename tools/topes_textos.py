#!/usr/bin/env python3
"""Topes del mes (Preparación): lo que recibes, la proyección y el tope de cada bolsillo, en 12 idiomas.
Cada línea: clave|es|en|pt|fr|de|it|zh|ja|ko|ar|hi|ru
Uso: python3 tools/topes_textos.py && python3 tools/ios_textos.py"""
import os, re
RAIZ = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main")
IDIOMAS = ["es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru"]
T = r"""
tpl_titulo|Topes del mes|Monthly limits|Limites do mês|Plafonds du mois|Monatsgrenzen|Tetti del mese|本月上限|今月の上限|이달 한도|حدود الشهر|महीने की सीमाएँ|Лимиты месяца
tpl_sub|Lo que recibes y lo que vas a gastar|What you receive and what you'll spend|O que você recebe e o que vai gastar|Ce que tu reçois et ce que tu vas dépenser|Was du bekommst und was du ausgibst|Ciò che ricevi e ciò che spenderai|你的收入与将要的支出|受け取る額と使う予定の額|받는 돈과 쓸 돈|ما تتلقاه وما ستنفقه|आपको क्या मिलता है और क्या ख़र्च होगा|Что вы получаете и что потратите
tpl_recibes|Recibes|You receive|Você recebe|Tu reçois|Du bekommst|Ricevi|收入|受け取る額|받는 돈|تتلقى|आपको मिलता है|Получаете
tpl_recibes_meta|tu meta del mes|your goal for the month|sua meta do mês|ton objectif du mois|dein Monatsziel|il tuo obiettivo del mese|你的本月目标|今月の目標|이달 목표|هدفك للشهر|महीने का लक्ष्य|ваша цель на месяц
tpl_recibes_prom|promedio de %1$d meses|average of %1$d months|média de %1$d meses|moyenne de %1$d mois|Schnitt aus %1$d Monaten|media di %1$d mesi|%1$d 个月平均|%1$d か月の平均|%1$d개월 평균|متوسط %1$d أشهر|%1$d महीनों का औसत|среднее за %1$d мес.
tpl_recibes_va|lo que ha entrado|what has come in|o que já entrou|ce qui est entré|was eingegangen ist|ciò che è entrato|已收到的|入ってきた額|들어온 돈|ما دخل|जो आया है|что поступило
tpl_topes|Topes de gastos|Spending limits|Limites de gastos|Plafonds de dépenses|Ausgabengrenzen|Tetti di spesa|支出上限|支出の上限|지출 한도|حدود الإنفاق|ख़र्च की सीमाएँ|Лимиты расходов
tpl_sin_tope|Bolsillos sin tope: %1$d|Pockets without a limit: %1$d|Bolsos sem limite: %1$d|Poches sans plafond : %1$d|Taschen ohne Grenze: %1$d|Tasche senza tetto: %1$d|无上限的口袋：%1$d|上限なしのポケット：%1$d|한도 없는 주머니: %1$d|جيوب بلا حد: %1$d|बिना सीमा की जेबें: %1$d|Карманы без лимита: %1$d
tpl_todos|todos con tope|all with a limit|todos com limite|tous avec plafond|alle mit Grenze|tutte con tetto|全部已设上限|すべて上限あり|모두 한도 있음|كلها بحد|सबकी सीमा तय|у всех есть лимит
tpl_metas|Ahorro, inversión y dar|Saving, investing and giving|Poupança, investimento e doação|Épargne, investissement et dons|Sparen, Investieren und Geben|Risparmio, investimento e dono|储蓄、投资与捐赠|貯蓄・投資・寄付|저축, 투자, 나눔|الادخار والاستثمار والعطاء|बचत, निवेश और दान|Сбережения, инвестиции и помощь
tpl_metas_sub|tus metas del mes|your goals for the month|suas metas do mês|tes objectifs du mois|deine Monatsziele|i tuoi obiettivi del mese|你的本月目标|今月の目標|이달 목표|أهدافك للشهر|महीने के लक्ष्य|ваши цели на месяц
tpl_queda|Queda por asignar|Left to assign|Falta destinar|Reste à attribuer|Noch zuzuweisen|Da assegnare|待分配|割り当て残り|배정할 남은 돈|المتبقي للتخصيص|बाँटना बाक़ी|Осталось распределить
tpl_cuadra|cada peso tiene destino|every peso has a job|cada real tem destino|chaque euro a sa place|jeder Euro hat ein Ziel|ogni euro ha una destinazione|每一分钱都有去处|すべてのお金に行き先あり|모든 돈에 용도가 있음|لكل قرش وجهة|हर पैसे की जगह तय|у каждого рубля есть цель
tpl_pasado|asignaste más de lo que recibes|you assigned more than you receive|você destinou mais do que recebe|tu as attribué plus que tu reçois|mehr zugewiesen als du bekommst|hai assegnato più di quanto ricevi|分配的超过了收入|受け取る額より多く割り当てた|받는 돈보다 많이 배정함|خصصت أكثر مما تتلقى|मिलने से ज़्यादा बाँटा|распределено больше, чем вы получаете
tpl_destino|ponle destino|give it a job|dê um destino|donne-lui une place|gib ihm ein Ziel|dagli una destinazione|给它安排去处|行き先を決めよう|용도를 정하세요|حدد وجهته|इसकी जगह तय करें|определите назначение
tpl_proy|Si el mes cierra como va (día %1$d de %2$d): gastos de %3$s y te quedarían %4$s después de tus metas.|If the month ends as it's going (day %1$d of %2$d): spending of %3$s, leaving you %4$s after your goals.|Se o mês fechar como vai (dia %1$d de %2$d): gastos de %3$s e sobrariam %4$s depois das suas metas.|Si le mois finit comme il va (jour %1$d sur %2$d) : dépenses de %3$s et il te resterait %4$s après tes objectifs.|Wenn der Monat so endet (Tag %1$d von %2$d): Ausgaben von %3$s, nach deinen Zielen bleiben %4$s.|Se il mese finisce così (giorno %1$d di %2$d): spese di %3$s e ti resterebbero %4$s dopo i tuoi obiettivi.|如果本月照此结束（第 %1$d/%2$d 天）：支出 %3$s，完成目标后剩 %4$s。|このまま月末を迎えると（%2$d 日中 %1$d 日目）：支出 %3$s、目標の後に %4$s 残ります。|이대로 달이 끝나면(%2$d일 중 %1$d일째): 지출 %3$s, 목표 후 %4$s 남아요.|إذا انتهى الشهر كما يسير (اليوم %1$d من %2$d): إنفاق %3$s ويتبقى لك %4$s بعد أهدافك.|अगर महीना ऐसे ही ख़त्म हो (दिन %1$d/%2$d): ख़र्च %3$s और लक्ष्यों के बाद %4$s बचेंगे।|Если месяц закончится так же (день %1$d из %2$d): расходы %3$s, после целей останется %4$s.
tpl_pasan|Bolsillos que se pasarían de su tope (▲): %1$d.|Pockets that would go over their limit (▲): %1$d.|Bolsos que passariam do limite (▲): %1$d.|Poches qui dépasseraient leur plafond (▲) : %1$d.|Taschen über der Grenze (▲): %1$d.|Tasche che supererebbero il tetto (▲): %1$d.|将超出上限的口袋（▲）：%1$d。|上限を超えそうなポケット（▲）：%1$d。|한도를 넘을 주머니(▲): %1$d.|جيوب ستتجاوز حدها (▲): %1$d.|सीमा पार करने वाली जेबें (▲): %1$d।|Карманы сверх лимита (▲): %1$d.
tpl_sugerir|Sugerir topes con mi historial|Suggest limits from my history|Sugerir limites com meu histórico|Suggérer des plafonds avec mon historique|Grenzen aus meinem Verlauf vorschlagen|Suggerisci tetti dal mio storico|根据我的记录建议上限|履歴から上限を提案|내 기록으로 한도 제안|اقترح حدودًا من سجلي|मेरे रिकॉर्ड से सीमाएँ सुझाएँ|Предложить лимиты по истории
tpl_lo_recibes|Lo que recibes|What you receive|O que você recebe|Ce que tu reçois|Was du bekommst|Ciò che ricevi|你的收入|受け取る額|받는 돈|ما تتلقاه|आपको क्या मिलता है|Что вы получаете
tpl_bolsillos|Tus bolsillos de gastos|Your spending pockets|Seus bolsos de gastos|Tes poches de dépenses|Deine Ausgabentaschen|Le tue tasche di spesa|你的支出口袋|支出のポケット|지출 주머니|جيوب إنفاقك|आपकी ख़र्च की जेबें|Ваши карманы расходов
tpl_ayuda|Proyección = lo que llevas más lo programado o, si es mayor, tu promedio de los 3 meses anteriores. Escribe el tope de cada bolsillo: se guarda solo.|Projection = what you've spent plus what's scheduled or, if higher, your average of the previous 3 months. Type each pocket's limit: it saves itself.|Projeção = o que já gastou mais o programado ou, se for maior, sua média dos 3 meses anteriores. Escreva o limite de cada bolso: salva sozinho.|Projection = ce que tu as dépensé plus le programmé ou, si c'est plus, ta moyenne des 3 mois précédents. Écris le plafond de chaque poche : il s'enregistre seul.|Prognose = bisher Ausgegebenes plus Geplantes oder, wenn höher, dein Schnitt der 3 Vormonate. Trag die Grenze jeder Tasche ein: sie speichert sich selbst.|Proiezione = ciò che hai speso più il programmato o, se maggiore, la tua media dei 3 mesi precedenti. Scrivi il tetto di ogni tasca: si salva da solo.|预测 = 已花费加已安排的，或（若更高）前 3 个月的平均。填写每个口袋的上限：会自动保存。|見込み = 使った額＋予定分、または前 3 か月の平均の大きい方。各ポケットの上限を入力すると自動で保存されます。|예상 = 쓴 돈 + 예정된 돈, 또는 더 크면 이전 3개월 평균. 주머니마다 한도를 적으면 자동 저장돼요.|التوقع = ما أنفقته مع المبرمج، أو متوسط الأشهر الثلاثة السابقة إن كان أكبر. اكتب حد كل جيب: يُحفظ تلقائيًا.|अनुमान = अब तक का ख़र्च और तय भुगतान, या अगर ज़्यादा हो तो पिछले 3 महीनों का औसत। हर जेब की सीमा लिखें: अपने आप सहेजी जाती है।|Прогноз = потраченное плюс запланированное или, если больше, ваше среднее за 3 прошлых месяца. Введите лимит каждого кармана: он сохранится сам.
tpl_promedio|Promedio|Average|Média|Moyenne|Schnitt|Media|平均|平均|평균|المتوسط|औसत|Среднее
tpl_este_mes|Este mes|This month|Este mês|Ce mois|Diesen Monat|Questo mese|本月|今月|이번 달|هذا الشهر|इस महीने|В этом месяце
tpl_esperas|Esperas recibir|You expect|Espera receber|Tu attends|Du erwartest|Ti aspetti|预计收入|受け取る見込み|받을 예정|تتوقع أن تتلقى|अपेक्षित आय|Ожидаете
tpl_llevas|Llevas|Spent|Já gastou|Dépensé|Bisher|Speso|已花|使った額|쓴 돈|أنفقت|अब तक|Потрачено
tpl_proyeccion|Proyección|Projection|Projeção|Projection|Prognose|Proiezione|预测|見込み|예상|التوقع|अनुमान|Прогноз
tpl_tope|Tope|Limit|Limite|Plafond|Grenze|Tetto|上限|上限|한도|الحد|सीमा|Лимит
tpl_vacio|Anota tus gastos y aquí verás cada bolsillo con su proyección.|Record your expenses and you'll see each pocket with its projection here.|Anote seus gastos e aqui verá cada bolso com sua projeção.|Note tes dépenses et tu verras ici chaque poche avec sa projection.|Notiere deine Ausgaben und du siehst hier jede Tasche mit Prognose.|Annota le spese e qui vedrai ogni tasca con la sua proiezione.|记下支出，这里会显示每个口袋的预测。|支出を記録すると、ここに各ポケットの見込みが表示されます。|지출을 기록하면 여기서 주머니별 예상을 볼 수 있어요.|سجّل نفقاتك وسترى هنا كل جيب مع توقعه.|ख़र्च लिखें, यहाँ हर जेब का अनुमान दिखेगा।|Записывайте расходы, и здесь появится прогноз по каждому карману.
tpl_programar|Programar mis topes|Set my limits|Programar meus limites|Programmer mes plafonds|Meine Grenzen planen|Programma i miei tetti|设定我的上限|上限を設定する|한도 설정하기|برمج حدودي|मेरी सीमाएँ तय करें|Задать лимиты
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
