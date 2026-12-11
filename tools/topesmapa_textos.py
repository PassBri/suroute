#!/usr/bin/env python3
"""Tus topes mes a mes como mapa de calor (12 idiomas). Cada línea: clave|es|en|pt|fr|de|it|zh|ja|ko|ar|hi|ru
Uso: python3 tools/topesmapa_textos.py && python3 tools/ios_textos.py"""
import os, re
RAIZ = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main")
IDIOMAS = ["es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru"]
T = r"""
tmm_ok|Dentro del tope|Within the limit|Dentro do limite|Dans le plafond|Innerhalb der Grenze|Entro il tetto|未超上限|上限内|한도 안|ضمن الحد|सीमा के भीतर|В пределах лимита
tmm_cerca|Hasta 20 % encima|Up to 20% over|Até 20 % acima|Jusqu'à 20 % au-dessus|Bis 20 % darüber|Fino al 20 % sopra|超出不到 20%|20% 以内の超過|20% 이내 초과|حتى 20 % فوق الحد|20% तक ऊपर|До 20 % сверху
tmm_pasa|Más del 20 % encima|More than 20% over|Mais de 20 % acima|Plus de 20 % au-dessus|Mehr als 20 % darüber|Oltre il 20 % sopra|超出 20% 以上|20% を超える超過|20% 넘게 초과|أكثر من 20 % فوق الحد|20% से ज़्यादा ऊपर|Более 20 % сверху
tmm_sin|Sin tope|No limit|Sem limite|Sans plafond|Ohne Grenze|Senza tetto|无上限|上限なし|한도 없음|بلا حد|सीमा नहीं|Без лимита
tmm_con|%1$d de %2$d bolsillos con tope|%1$d of %2$d pockets with a limit|%1$d de %2$d bolsos com limite|%1$d poches sur %2$d avec plafond|%1$d von %2$d Taschen mit Grenze|%1$d tasche su %2$d con tetto|%2$d 个口袋中 %1$d 个有上限|%2$d 個中 %1$d 個に上限|주머니 %2$d개 중 %1$d개 한도 있음|%1$d من %2$d جيوب بحد|%2$d में से %1$d जेबों की सीमा|%1$d из %2$d карманов с лимитом
tmm_sevan|Se pasan en promedio: %1$d|Over on average: %1$d|Passam na média: %1$d|Au-dessus en moyenne : %1$d|Im Schnitt darüber: %1$d|Sopra in media: %1$d|平均超出：%1$d|平均で超過：%1$d|평균 초과: %1$d|تتجاوز في المتوسط: %1$d|औसतन ऊपर: %1$d|В среднем сверх: %1$d
tmm_meses|Meses pasados de tope: %1$d|Months over the limit: %1$d|Meses acima do limite: %1$d|Mois au-dessus du plafond : %1$d|Monate über der Grenze: %1$d|Mesi sopra il tetto: %1$d|超出上限的月数：%1$d|上限を超えた月：%1$d|한도 초과 달: %1$d|أشهر تجاوز الحد: %1$d|सीमा पार महीने: %1$d|Месяцев сверх лимита: %1$d
tmm_gastas|Gastas %1$s al mes|You spend %1$s a month|Você gasta %1$s por mês|Tu dépenses %1$s par mois|Du gibst %1$s im Monat aus|Spendi %1$s al mese|每月花费 %1$s|月に %1$s 使っています|월 %1$s 지출|تنفق %1$s شهريًا|महीने में %1$s ख़र्च|Вы тратите %1$s в месяц
tmm_tope|Tope %1$s|Limit %1$s|Limite %1$s|Plafond %1$s|Grenze %1$s|Tetto %1$s|上限 %1$s|上限 %1$s|한도 %1$s|الحد %1$s|सीमा %1$s|Лимит %1$s
tmm_topes|Topes %1$s|Limits %1$s|Limites %1$s|Plafonds %1$s|Grenzen %1$s|Tetti %1$s|上限 %1$s|上限 %1$s|한도 %1$s|الحدود %1$s|सीमाएँ %1$s|Лимиты %1$s
tmm_al_mes|Al mes · vs tope|Monthly · vs limit|Por mês · vs limite|Par mois · vs plafond|Pro Monat · vs Grenze|Al mese · vs tetto|每月 · 对比上限|月平均 · 上限比|월평균 · 한도 대비|شهريًا · مقابل الحد|महीना · सीमा से|В месяц · к лимиту
tmm_siempre|%1$s pasó su tope todos los meses. Si es una cuota fija (una deuda, el arriendo), sube su tope a la cuota o márcalo como fijo con el pin en tu montaña del mes.|%1$s went over its limit every month. If it's a fixed payment (a debt, the rent), raise its limit to the payment or mark it as fixed with the pin on your month's mountain.|%1$s passou do limite todos os meses. Se for uma parcela fixa (uma dívida, o aluguel), suba o limite para a parcela ou marque como fixo com o alfinete na sua montanha do mês.|%1$s a dépassé son plafond chaque mois. Si c'est une mensualité fixe (une dette, le loyer), monte son plafond au montant ou marque-la comme fixe avec l'épingle sur ta montagne du mois.|%1$s lag jeden Monat über der Grenze. Ist es eine feste Rate (Schuld, Miete), heb die Grenze auf die Rate an oder markiere sie mit der Nadel in deinem Monatsberg als fest.|%1$s ha superato il tetto ogni mese. Se è una rata fissa (un debito, l'affitto), alza il tetto alla rata o segnala come fissa con la puntina nella tua montagna del mese.|%1$s 每个月都超出上限。如果是固定还款（债务、房租），把上限调到该金额，或在本月的山上用图钉标为固定。|%1$s は毎月上限を超えました。固定の支払い（借金、家賃）なら、上限を支払額に上げるか、今月の山でピンを使って固定にしてください。|%1$s은(는) 매달 한도를 넘었어요. 고정 납부(빚, 월세)라면 한도를 그 금액으로 올리거나 이달의 산에서 핀으로 고정 표시하세요.|تجاوز %1$s حده كل شهر. إن كان قسطًا ثابتًا (دين، إيجار) فارفع حده إلى القسط أو علّمه كثابت بالدبوس في جبل الشهر.|%1$s ने हर महीने अपनी सीमा पार की। अगर यह तय भुगतान है (कर्ज़, किराया), तो सीमा उतनी करें या महीने के पहाड़ में पिन से तय चिह्नित करें।|%1$s превышал лимит каждый месяц. Если это фиксированный платёж (долг, аренда), поднимите лимит до платежа или отметьте его булавкой как фиксированный в горе месяца.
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
