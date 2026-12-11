#!/usr/bin/env python3
"""Salir de deudas: gráficas (12 idiomas). Cada línea: clave|es|en|pt|fr|de|it|zh|ja|ko|ar|hi|ru
Uso: python3 tools/deudasgraf_textos.py && python3 tools/ios_textos.py"""
import os, re
RAIZ = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main")
IDIOMAS = ["es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru"]
T = r"""
dh_n_deudas|%1$d deudas|%1$d debts|%1$d dívidas|%1$d dettes|%1$d Schulden|%1$d debiti|%1$d 笔债务|借金 %1$d 件|빚 %1$d개|%1$d ديون|%1$d कर्ज़|Долгов: %1$d
dh_camino|%1$s del camino recorrido|%1$s of the way done|%1$s do caminho percorrido|%1$s du chemin parcouru|%1$s des Weges geschafft|%1$s del cammino fatto|已走完 %1$s|道のりの %1$s|%1$s 진행|%1$s من الطريق|%1$s रास्ता तय|Пройдено %1$s пути
dh_en|en %1$s|in %1$s|em %1$s|dans %1$s|in %1$s|tra %1$s|%1$s 后|%1$s 後|%1$s 후|خلال %1$s|%1$s में|через %1$s
dh_pagas_mes|Pagas al mes|You pay a month|Você paga por mês|Tu paies par mois|Du zahlst im Monat|Paghi al mese|每月还款|毎月の支払い|월 상환액|تدفع شهريًا|महीने का भुगतान|Платите в месяц
dh_min_extra|mínimos %1$s + extra %2$s|minimums %1$s + extra %2$s|mínimos %1$s + extra %2$s|minimums %1$s + extra %2$s|Mindestraten %1$s + Extra %2$s|minimi %1$s + extra %2$s|最低 %1$s + 额外 %2$s|最低 %1$s + 追加 %2$s|최소 %1$s + 추가 %2$s|الحد الأدنى %1$s + إضافي %2$s|न्यूनतम %1$s + अतिरिक्त %2$s|минимум %1$s + сверх %2$s
dh_solo_min|solo los mínimos|minimums only|só os mínimos|seulement les minimums|nur Mindestraten|solo i minimi|仅最低还款|最低額のみ|최소 금액만|الحد الأدنى فقط|सिर्फ़ न्यूनतम|только минимумы
dh_ahorras|Te ahorras|You save|Você economiza|Tu économises|Du sparst|Risparmi|你省下|節約できる額|절약 금액|توفّر|आपकी बचत|Вы экономите
dh_ahorras_d|en intereses y %1$s antes que con solo mínimos|in interest, and %1$s sooner than with minimums only|em juros e %1$s antes do que só com mínimos|d'intérêts et %1$s plus tôt qu'avec les seuls minimums|an Zinsen und %1$s früher als nur mit Mindestraten|di interessi e %1$s prima che con i soli minimi|利息，且比只还最低额早 %1$s|の利息、最低額だけより %1$s 早く|이자, 최소 금액만 낼 때보다 %1$s 빨리|من الفوائد وقبل %1$s من دفع الحد الأدنى فقط|ब्याज में, और सिर्फ़ न्यूनतम से %1$s पहले|процентов и на %1$s раньше, чем с одними минимумами
dh_nunca|Pagando solo mínimos la deuda no se acaba|With minimums only, the debt never ends|Pagando só os mínimos a dívida não acaba|Avec les seuls minimums, la dette ne finit jamais|Nur mit Mindestraten endet die Schuld nie|Con i soli minimi il debito non finisce|只还最低额，债务永远还不完|最低額だけでは借金は終わりません|최소 금액만으론 빚이 끝나지 않아요|بالحد الأدنى فقط لا ينتهي الدين|सिर्फ़ न्यूनतम से कर्ज़ कभी खत्म नहीं होगा|С одними минимумами долг не закончится
dh_sano|Lo sano: menos de 30 %|Healthy: under 30%|O saudável: menos de 30 %|Sain : moins de 30 %|Gesund: unter 30 %|Sano: meno del 30 %|健康：低于 30%|健全：30% 未満|건강: 30% 미만|الصحي: أقل من 30 %|स्वस्थ: 30% से कम|Здорово: меньше 30 %
dh_hoy|Hoy|Today|Hoje|Aujourd'hui|Heute|Oggi|今天|今日|오늘|اليوم|आज|Сегодня
dh_libre|Libre|Debt-free|Livre|Libre|Schuldenfrei|Libero|无债|完済後|빚 없음|بلا ديون|कर्ज़-मुक्त|Без долгов
dh_de_a_cero|De %1$s a cero en %2$s|From %1$s to zero by %2$s|De %1$s a zero em %2$s|De %1$s à zéro en %2$s|Von %1$s auf null bis %2$s|Da %1$s a zero entro %2$s|%2$s 从 %1$s 降到零|%2$s に %1$s からゼロへ|%2$s까지 %1$s에서 0으로|من %1$s إلى صفر في %2$s|%2$s तक %1$s से शून्य|С %1$s до нуля к %2$s
dh_debes|Debes|You owe|Você deve|Tu dois|Du schuldest|Devi|欠款|残高|남은 빚|عليك|बकाया|Долг
dh_toca|Toca o desliza sobre la gráfica para ver cada mes.|Tap or slide over the chart to see each month.|Toque ou deslize no gráfico para ver cada mês.|Touche ou glisse sur le graphique pour voir chaque mois.|Tippe oder wische über das Diagramm, um jeden Monat zu sehen.|Tocca o scorri sul grafico per vedere ogni mese.|点按或滑动图表查看每个月。|グラフをタップまたはなぞると各月が見られます。|차트를 탭하거나 밀어 매달을 보세요.|المس الرسم أو مرّر عليه لترى كل شهر.|हर महीना देखने के लिए चार्ट पर टैप या स्लाइड करें।|Коснитесь или проведите по графику, чтобы увидеть каждый месяц.
dh_activos|Anota tus activos en Patrimonio|Add your assets in Net worth|Anote seus ativos em Patrimônio|Note tes actifs dans Patrimoine|Trage dein Vermögen unter Vermögen ein|Annota i tuoi beni in Patrimonio|在“净资产”中记录你的资产|純資産に資産を記録しましょう|순자산에 자산을 적어 보세요|سجّل أصولك في صافي الثروة|नेट वर्थ में अपनी संपत्ति दर्ज करें|Добавьте активы в «Капитал»
dh_salida|Tu salida de deudas|Your way out of debt|Sua saída das dívidas|Ta sortie des dettes|Dein Weg aus den Schulden|La tua uscita dai debiti|你的脱债之路|借金からの出口|빚에서 벗어나는 길|طريقك للخروج من الديون|कर्ज़ से निकलने की राह|Ваш выход из долгов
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
