#!/usr/bin/env python3
"""Lista de espera del Ascenso financiero, en los 12 idiomas (res/values*/strings.xml).
Cada línea: clave|es|en|pt|fr|de|it|zh|ja|ko|ar|hi|ru
Uso: python3 tools/espera_textos.py && python3 tools/ios_textos.py"""
import os, re
RAIZ = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main")
IDIOMAS = ["es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru"]
T = r"""
es_titulo|Lista de espera|Waiting list|Lista de espera|Liste d'attente|Warteliste|Lista d'attesa|等待清单|待機リスト|대기 목록|قائمة الانتظار|प्रतीक्षा सूची|Лист ожидания
es_sub|Antes de comprar por impulso, espera|Before an impulse buy, wait|Antes de comprar por impulso, espere|Avant un achat impulsif, attends|Vor einem Impulskauf: warten|Prima di un acquisto d'impulso, aspetta|冲动消费前，先等等|衝動買いの前に、待つ|충동구매 전에 기다리기|قبل الشراء الاندفاعي، انتظر|आवेग में ख़रीदने से पहले रुकें|Перед импульсивной покупкой — подождите
es_listas|%1$d listas para decidir|%1$d ready to decide|%1$d prontas para decidir|%1$d prêtes à décider|%1$d bereit zur Entscheidung|%1$d pronte da decidere|%1$d 项可以决定了|%1$d 件決められます|결정할 항목 %1$d개|%1$d جاهزة للقرار|%1$d तय करने को तैयार|Готово к решению: %1$d
es_en_espera_n|%1$d en espera|%1$d waiting|%1$d em espera|%1$d en attente|%1$d warten|%1$d in attesa|%1$d 项等待中|待機中 %1$d 件|대기 중 %1$d개|%1$d قيد الانتظار|%1$d प्रतीक्षा में|В ожидании: %1$d
es_intro|¿Quieres algo que no estaba en tu plan? Anótalo aquí y espera. Si después de la espera todavía lo quieres y te alcanza, cómpralo sin culpa. Casi siempre el antojo se pasa.|Want something that wasn't in your plan? Add it here and wait. If you still want it afterwards and can afford it, buy it guilt-free. The urge usually passes.|Quer algo que não estava no plano? Anote aqui e espere. Se depois da espera ainda quiser e couber no bolso, compre sem culpa. Quase sempre a vontade passa.|Tu veux quelque chose qui n'était pas prévu ? Note-le ici et attends. Si tu le veux encore après et que ça rentre dans ton budget, achète-le sans culpabilité. L'envie passe presque toujours.|Du willst etwas, das nicht im Plan war? Trag es hier ein und warte. Willst du es danach noch und reicht das Geld, kauf es ohne schlechtes Gewissen. Meist vergeht der Wunsch.|Vuoi qualcosa che non era nel piano? Annotalo qui e aspetta. Se dopo lo vuoi ancora e te lo puoi permettere, compralo senza sensi di colpa. Quasi sempre la voglia passa.|想买计划外的东西？先记在这里等一等。等完仍想要且负担得起，就安心买。冲动几乎总会过去。|計画になかった物が欲しい？ここに書いて待ちましょう。待った後もまだ欲しくて余裕があれば、気兼ねなく買って。たいてい欲しさは消えます。|계획에 없던 게 갖고 싶나요? 여기 적고 기다려요. 기다린 뒤에도 원하고 여유가 있으면 마음 편히 사세요. 대개 충동은 지나가요.|تريد شيئًا لم يكن في خطتك؟ سجّله هنا وانتظر. إن بقيت تريده بعد الانتظار وكان في متناولك، اشترِه بلا ذنب. غالبًا تزول الرغبة.|कुछ ऐसा चाहिए जो योजना में नहीं था? यहाँ लिखें और रुकें। रुकने के बाद भी चाहिए और बजट में है तो बेझिझक ख़रीदें। अक्सर इच्छा चली जाती है।|Хотите то, чего не было в плане? Запишите сюда и подождите. Если потом всё ещё хотите и хватает денег — покупайте без чувства вины. Обычно желание проходит.
es_evitado|%1$s que no se fueron en compras por impulso.|%1$s not spent on impulse buys.|%1$s que não foram em compras por impulso.|%1$s non dépensés en achats impulsifs.|%1$s nicht für Impulskäufe ausgegeben.|%1$s non spesi in acquisti d'impulso.|%1$s 没有花在冲动消费上。|衝動買いに使わずに済んだ %1$s。|충동구매로 나가지 않은 %1$s.|%1$s لم تُنفق في مشتريات اندفاعية.|%1$s आवेग वाली ख़रीद में नहीं गए।|%1$s не ушли на импульсивные покупки.
es_que|¿Qué quieres comprar?|What do you want to buy?|O que quer comprar?|Que veux-tu acheter ?|Was willst du kaufen?|Cosa vuoi comprare?|你想买什么？|何を買いたい？|무엇을 사고 싶나요?|ماذا تريد أن تشتري؟|क्या ख़रीदना है?|Что хотите купить?
es_cuanto|¿Cuánto cuesta?|How much is it?|Quanto custa?|Combien ça coûte ?|Was kostet es?|Quanto costa?|多少钱？|いくら？|얼마예요?|كم سعره؟|कितने का है?|Сколько стоит?
es_bolsillo|Bolsillo|Pocket|Bolso|Poche|Tasche|Tasca|口袋|ポケット|주머니|الجيب|जेब|Карман
es_24|24 horas|24 hours|24 horas|24 heures|24 Stunden|24 ore|24 小时|24 時間|24시간|24 ساعة|24 घंटे|24 часа
es_48|48 horas|48 hours|48 horas|48 heures|48 Stunden|48 ore|48 小时|48 時間|48시간|48 ساعة|48 घंटे|48 часов
es_7d|7 días|7 days|7 dias|7 jours|7 Tage|7 giorni|7 天|7 日|7일|7 أيام|7 दिन|7 дней
es_poner|Poner en espera|Put on hold|Colocar em espera|Mettre en attente|Auf die Liste|Metti in attesa|放入等待|待機に入れる|대기에 넣기|ضعه في الانتظار|प्रतीक्षा में रखें|Отложить
es_en_espera|En espera|Waiting|Em espera|En attente|Wartet|In attesa|等待中|待機中|대기 중|قيد الانتظار|प्रतीक्षा में|В ожидании
es_ya|Ya pasó la espera: ¿todavía lo quieres?|The wait is over: do you still want it?|A espera acabou: ainda quer?|L'attente est finie : tu le veux encore ?|Die Wartezeit ist vorbei: Willst du es noch?|L'attesa è finita: lo vuoi ancora?|等待结束了：你还想要吗？|待つ時間は終わり：まだ欲しい？|기다림이 끝났어요: 아직 원하나요?|انتهى الانتظار: هل ما زلت تريده؟|इंतज़ार ख़त्म: अब भी चाहिए?|Ожидание прошло: всё ещё хотите?
es_desde|Puedes decidir desde el %1$s|You can decide from %1$s|Pode decidir a partir de %1$s|Tu pourras décider dès le %1$s|Entscheiden ab %1$s|Puoi decidere dal %1$s|%1$s 起可以决定|%1$s から決められます|%1$s부터 결정할 수 있어요|يمكنك القرار ابتداءً من %1$s|%1$s से तय कर सकते हैं|Решить можно с %1$s
es_si|Lo compro|I'll buy it|Vou comprar|Je l'achète|Ich kaufe es|Lo compro|我要买|買う|살게요|سأشتريه|ख़रीदूँगा|Покупаю
es_no|Ya no lo quiero|I don't want it anymore|Não quero mais|Je n'en veux plus|Will ich nicht mehr|Non lo voglio più|不想要了|もういらない|이제 필요 없어요|لم أعد أريده|अब नहीं चाहिए|Уже не хочу
es_decidiste|Lo que decidiste|What you decided|O que você decidiu|Ce que tu as décidé|Was du entschieden hast|Cosa hai deciso|你的决定|決めたこと|결정한 것|ما قررته|आपने क्या तय किया|Что вы решили
es_compraste|lo compraste|you bought it|comprou|acheté|gekauft|comprato|买了|買った|샀어요|اشتريته|ख़रीदा|купили
es_no_compraste|no lo compraste|you didn't buy it|não comprou|pas acheté|nicht gekauft|non comprato|没买|買わなかった|안 샀어요|لم تشترِه|नहीं ख़रीदा|не купили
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
