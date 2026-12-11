#!/usr/bin/env python3
"""Cinta de fases y presupuesto base cero, en los 12 idiomas (res/values*/strings.xml).
Cada línea: clave|es|en|pt|fr|de|it|zh|ja|ko|ar|hi|ru
Uso: python3 tools/cinta_textos.py && python3 tools/ios_textos.py"""
import os, re
RAIZ = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main")
IDIOMAS = ["es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru"]
T = r"""
ff_cinta_t|Fase %1$d de 7 · %2$s|Phase %1$d of 7 · %2$s|Fase %1$d de 7 · %2$s|Phase %1$d sur 7 · %2$s|Phase %1$d von 7 · %2$s|Fase %1$d di 7 · %2$s|第 %1$d/7 阶段 · %2$s|7 段階中 %1$d · %2$s|7단계 중 %1$d · %2$s|المرحلة %1$d من 7 · %2$s|7 में से चरण %1$d · %2$s|Этап %1$d из 7 · %2$s
ff_cinta_aqui|Esta herramienta es la de tu fase de ahora|This tool belongs to your current phase|Esta ferramenta é da sua fase atual|Cet outil correspond à ta phase actuelle|Dieses Werkzeug gehört zu deiner aktuellen Phase|Questo strumento è della tua fase attuale|此工具属于你当前的阶段|このツールは今の段階のものです|이 도구는 지금 단계의 것이에요|هذه الأداة لمرحلتك الحالية|यह साधन आपके अभी के चरण का है|Этот инструмент — для вашего текущего этапа
ff_cinta_de|Esta herramienta es de la fase %1$d, %2$s|This tool belongs to phase %1$d, %2$s|Esta ferramenta é da fase %1$d, %2$s|Cet outil correspond à la phase %1$d, %2$s|Dieses Werkzeug gehört zu Phase %1$d, %2$s|Questo strumento è della fase %1$d, %2$s|此工具属于第 %1$d 阶段：%2$s|このツールは段階 %1$d（%2$s）のものです|이 도구는 %1$d단계, %2$s의 것이에요|هذه الأداة للمرحلة %1$d، %2$s|यह साधन चरण %1$d, %2$s का है|Этот инструмент — для этапа %1$d, %2$s
p9_intro0|Con lo que ya anotaste, este es tu plan para los próximos 90 días.|Based on what you've recorded, here's your plan for the next 90 days.|Com o que você já anotou, este é seu plano para os próximos 90 dias.|D'après ce que tu as noté, voici ton plan pour les 90 prochains jours.|Nach deinen Einträgen ist das dein Plan für die nächsten 90 Tage.|Con ciò che hai annotato, ecco il tuo piano per i prossimi 90 giorni.|根据你的记录，这是未来 90 天的计划。|記録をもとにした今後 90 日のプランです。|기록을 바탕으로 한 앞으로 90일 계획이에요.|بناءً على ما سجّلته، هذه خطتك للأيام الـ90 القادمة.|आपके लिखे के आधार पर अगले 90 दिनों की योजना।|По вашим записям — план на ближайшие 90 дней.
bc_titulo|Presupuesto base cero|Zero-based budget|Orçamento base zero|Budget base zéro|Nullbasiertes Budget|Budget a base zero|零基预算|ゼロベース予算|제로 베이스 예산|ميزانية الأساس الصفري|शून्य-आधारित बजट|Бюджет с нуля
bc_queda0|Queda $0|Nothing left to assign|Resta 0|Reste 0|Nichts mehr zuzuweisen|Resta 0|剩余 0|残り 0|남은 금액 0|المتبقي 0|शेष 0|Осталось 0
bc_queda|Queda por asignar %1$s|Left to assign %1$s|Falta destinar %1$s|Reste à attribuer %1$s|Noch zuzuweisen %1$s|Da assegnare %1$s|待分配 %1$s|未割り当て %1$s|배정할 금액 %1$s|المتبقي للتوزيع %1$s|बाँटना बाकी %1$s|Осталось распределить %1$s
bc_linea|%1$s: %2$s · Con destino: %3$s|%1$s: %2$s · Assigned: %3$s|%1$s: %2$s · Com destino: %3$s|%1$s : %2$s · Attribué : %3$s|%1$s: %2$s · Zugewiesen: %3$s|%1$s: %2$s · Assegnato: %3$s|%1$s：%2$s · 已分配：%3$s|%1$s：%2$s · 割り当て済み：%3$s|%1$s: %2$s · 배정됨: %3$s|%1$s: %2$s · مخصّص: %3$s|%1$s: %2$s · तय: %3$s|%1$s: %2$s · Распределено: %3$s
bc_entro|Lo que entró|What came in|O que entrou|Ce qui est entré|Was hereinkam|Ciò che è entrato|已收入|入ったお金|들어온 돈|ما دخل|जो आया|Поступило
bc_espera|Lo que esperas recibir|What you expect to receive|O que espera receber|Ce que tu prévois de recevoir|Was du erwartest|Ciò che prevedi di ricevere|预计收入|受け取る予定|받을 예정|ما تتوقع استلامه|जो मिलने की उम्मीद है|Ожидаемый доход
bc_ok|Cada peso de este mes ya sabe a dónde va. Cuando un sobre se vacía, ese gasto se acabó hasta el próximo mes.|Every peso this month already knows where it's going. When an envelope runs out, that spending is done until next month.|Cada real deste mês já sabe para onde vai. Quando um envelope esvazia, esse gasto acabou até o próximo mês.|Chaque euro de ce mois sait déjà où il va. Quand une enveloppe est vide, cette dépense s'arrête jusqu'au mois prochain.|Jeder Euro dieses Monats weiß schon, wohin er geht. Ist ein Umschlag leer, ist diese Ausgabe bis nächsten Monat vorbei.|Ogni euro di questo mese sa già dove va. Quando una busta si svuota, quella spesa finisce fino al mese prossimo.|本月每一分钱都已有去处。信封空了，这项支出就到下个月再说。|今月のお金はすべて行き先が決まっています。封筒が空になったら、その出費は来月まで終わりです。|이번 달 돈은 모두 갈 곳이 정해졌어요. 봉투가 비면 그 지출은 다음 달까지 끝이에요.|كل قرش هذا الشهر يعرف وجهته. حين يفرغ الظرف، ينتهي ذلك المصروف حتى الشهر القادم.|इस महीने का हर पैसा जानता है कि कहाँ जाना है। लिफ़ाफ़ा ख़ाली हुआ तो वह खर्च अगले महीने तक बंद।|Каждый рубль этого месяца уже знает своё место. Конверт опустел — эти траты закончились до следующего месяца.
bc_falta|Te quedan %1$s sin destino: ponles tope o meta en un bolsillo (ahorro, deudas o una meta) para que no se escapen.|%1$s has no destination yet: give it a limit or goal in a pocket (savings, debts or a goal) so it doesn't slip away.|Restam %1$s sem destino: defina limite ou meta num bolso (poupança, dívidas ou uma meta) para não escaparem.|Il te reste %1$s sans destination : donne-leur un plafond ou un objectif dans une poche (épargne, dettes ou objectif).|%1$s haben noch kein Ziel: Gib ihnen eine Grenze oder ein Ziel in einer Tasche (Sparen, Schulden oder ein Ziel).|Ti restano %1$s senza destinazione: dai loro un tetto o un obiettivo in una tasca (risparmio, debiti o un obiettivo).|还有 %1$s 没有去处：在某个口袋（储蓄、还债或目标）设上限或目标，别让它溜走。|%1$s の行き先が未定です：ポケット（貯蓄・借金・目標）に上限か目標を。|%1$s가 갈 곳이 없어요: 주머니(저축, 부채, 목표)에 한도나 목표를 주세요.|بقي %1$s بلا وجهة: ضع لها حدًا أو هدفًا في جيب (ادخار أو ديون أو هدف).|%1$s का अभी कोई ठिकाना नहीं: किसी जेब (बचत, कर्ज़ या लक्ष्य) में सीमा या लक्ष्य दें।|%1$s пока без назначения: задайте им лимит или цель в кармане (сбережения, долги или цель).
bc_pasa|Asignaste %1$s más de lo que entra: baja un tope o una meta hasta llegar a cero.|You assigned %1$s more than comes in: lower a limit or goal until you reach zero.|Você destinou %1$s a mais do que entra: baixe um limite ou meta até chegar a zero.|Tu as attribué %1$s de plus que ce qui entre : baisse un plafond ou un objectif jusqu'à zéro.|Du hast %1$s mehr zugewiesen als hereinkommt: Senke eine Grenze oder ein Ziel bis auf null.|Hai assegnato %1$s più di quanto entra: abbassa un tetto o un obiettivo fino a zero.|你分配的比收入多 %1$s：调低上限或目标直到为零。|収入より %1$s 多く割り当てています：上限か目標を下げてゼロに。|들어오는 돈보다 %1$s 더 배정했어요: 한도나 목표를 낮춰 0으로 맞추세요.|خصّصت %1$s أكثر مما يدخل: خفّض حدًا أو هدفًا حتى تصل إلى الصفر.|आपने आमदनी से %1$s ज़्यादा बाँटा: शून्य तक कोई सीमा या लक्ष्य घटाएँ।|Распределено на %1$s больше, чем поступает: снизьте лимит или цель до нуля.
ff_h_presupuesto|Presupuesto del mes|This month's budget|Orçamento do mês|Budget du mois|Monatsbudget|Budget del mese|本月预算|今月の予算|이번 달 예산|ميزانية الشهر|महीने का बजट|Бюджет месяца
ff_h_logradas|Metas logradas|Goals reached|Metas alcançadas|Objectifs atteints|Erreichte Ziele|Obiettivi raggiunti|已达成目标|達成した目標|이룬 목표|الأهداف المحققة|पूरे हुए लक्ष्य|Достигнутые цели
ff_h_diag|Diagnóstico de hoy|Today's diagnosis|Diagnóstico de hoje|Diagnostic du jour|Heutige Diagnose|Diagnosi di oggi|今天的诊断|今日の診断|오늘의 진단|تشخيص اليوم|आज का निदान|Диагностика сегодня
ff_h_proximo|Plan del próximo ciclo|Next cycle's plan|Plano do próximo ciclo|Plan du prochain cycle|Plan für den nächsten Zyklus|Piano del prossimo ciclo|下一周期计划|次のサイクルのプラン|다음 주기 계획|خطة الدورة القادمة|अगले चक्र की योजना|План следующего цикла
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
