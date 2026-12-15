"""Textos de la gráfica de los diez signos vitales, de la aclaración «¿Por qué dos números?» y del escalón de la
montaña. Se agregan al grupo "mt" de app/src/main/assets/informe/<idioma>.json (Android e iPhone).
Uso: python3 tools/signos_textos.py"""
import json, os
R = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "assets", "informe")
K = ["metaMas", "metaHasta", "metaPat", "sinDatos", "camino", "grafD", "grafInfT", "dosNumT", "dosNum", "isfFrase", "isfFraseSin"]
T = {
"es": ["Meta: {v} o más", "Meta: hasta {v}", "Meta: positivo sin bienes de uso", "Sin datos", "{n} % del camino al verde",
  "Los diez indicadores que forman tu Índice SuRoute. Cada barra muestra qué tan cerca está del verde; la línea marca dónde empieza el amarillo.",
  "Tus diez signos vitales en gráfica", "¿Por qué dos números?",
  "Tu Índice SuRoute ({i}) mide tus diez signos vitales contra las metas del libro Cima financiera. Tu rúbrica ({r}) ubica cada una de tus cinco dimensiones en un nivel para armar tu plan. Miden cosas distintas; por eso pueden no coincidir.",
  "Tu Índice de Salud Financiera SuRoute es {i} de 100 ({b}) y tu Índice de Ascenso, {a} % del camino al verde.", "Tu Índice de Salud Financiera SuRoute es {i} de 100 ({b})."],
"en": ["Goal: {v} or more", "Goal: up to {v}", "Goal: positive without personal-use assets", "No data", "{n}% of the way to green",
  "The ten indicators that make up your SuRoute Index. Each bar shows how close it is to green; the line marks where yellow begins.",
  "Your ten vital signs in a chart", "Why two numbers?",
  "Your SuRoute Index ({i}) measures your ten vital signs against the goals in the book Cima financiera. Your rubric ({r}) places each of your five dimensions at a level to build your plan. They measure different things, so they may not match.",
  "Your SuRoute Financial Health Index is {i} out of 100 ({b}) and your Ascent Index is {a}% of the way to green.", "Your SuRoute Financial Health Index is {i} out of 100 ({b})."],
"pt": ["Meta: {v} ou mais", "Meta: até {v}", "Meta: positivo sem bens de uso", "Sem dados", "{n}% do caminho até o verde",
  "Os dez indicadores que formam seu Índice SuRoute. Cada barra mostra quão perto está do verde; a linha marca onde começa o amarelo.",
  "Seus dez sinais vitais em gráfico", "Por que dois números?",
  "Seu Índice SuRoute ({i}) mede seus dez sinais vitais contra as metas do livro Cima financiera. Sua rubrica ({r}) situa cada uma das suas cinco dimensões em um nível para montar seu plano. Medem coisas diferentes; por isso podem não coincidir.",
  "Seu Índice de Saúde Financeira SuRoute é {i} de 100 ({b}) e seu Índice de Ascensão, {a}% do caminho até o verde.", "Seu Índice de Saúde Financeira SuRoute é {i} de 100 ({b})."],
"fr": ["Objectif : {v} ou plus", "Objectif : jusqu'à {v}", "Objectif : positif sans biens d'usage", "Sans données", "{n} % du chemin vers le vert",
  "Les dix indicateurs qui composent votre Indice SuRoute. Chaque barre montre à quel point il est proche du vert ; la ligne marque le début du jaune.",
  "Vos dix signes vitaux en graphique", "Pourquoi deux nombres ?",
  "Votre Indice SuRoute ({i}) mesure vos dix signes vitaux par rapport aux objectifs du livre Cima financiera. Votre grille ({r}) situe chacune de vos cinq dimensions à un niveau pour bâtir votre plan. Ils mesurent des choses différentes ; ils peuvent donc ne pas coïncider.",
  "Votre Indice de santé financière SuRoute est de {i} sur 100 ({b}) et votre Indice d'ascension, de {a} % du chemin vers le vert.", "Votre Indice de santé financière SuRoute est de {i} sur 100 ({b})."],
"de": ["Ziel: {v} oder mehr", "Ziel: bis {v}", "Ziel: positiv ohne Gebrauchsgüter", "Keine Daten", "{n} % des Wegs zu Grün",
  "Die zehn Kennzahlen deines SuRoute-Index. Jeder Balken zeigt, wie nah sie an Grün ist; die Linie markiert, wo Gelb beginnt.",
  "Deine zehn Vitalzeichen als Grafik", "Warum zwei Zahlen?",
  "Dein SuRoute-Index ({i}) misst deine zehn Vitalzeichen an den Zielen des Buches Cima financiera. Deine Bewertungsmatrix ({r}) ordnet jede deiner fünf Dimensionen einer Stufe zu, um deinen Plan zu bauen. Sie messen Verschiedenes; deshalb müssen sie nicht übereinstimmen.",
  "Dein SuRoute-Index für finanzielle Gesundheit liegt bei {i} von 100 ({b}) und dein Aufstiegsindex bei {a} % des Wegs zu Grün.", "Dein SuRoute-Index für finanzielle Gesundheit liegt bei {i} von 100 ({b})."],
"it": ["Obiettivo: {v} o più", "Obiettivo: fino a {v}", "Obiettivo: positivo senza beni d'uso", "Nessun dato", "{n}% del cammino verso il verde",
  "I dieci indicatori che formano il tuo Indice SuRoute. Ogni barra mostra quanto è vicino al verde; la linea segna dove inizia il giallo.",
  "I tuoi dieci segni vitali in grafico", "Perché due numeri?",
  "Il tuo Indice SuRoute ({i}) misura i tuoi dieci segni vitali rispetto agli obiettivi del libro Cima financiera. La tua rubrica ({r}) colloca ciascuna delle tue cinque dimensioni a un livello per costruire il tuo piano. Misurano cose diverse; per questo possono non coincidere.",
  "Il tuo Indice di salute finanziaria SuRoute è {i} su 100 ({b}) e il tuo Indice di ascesa è al {a}% del cammino verso il verde.", "Il tuo Indice di salute finanziaria SuRoute è {i} su 100 ({b})."],
"zh": ["目标：{v} 或以上", "目标：不超过 {v}", "目标：不计自用资产时为正", "无数据", "通往绿色已走 {n}%",
  "构成你 SuRoute 指数的十项指标。每条横条显示它离绿色有多近；竖线标出黄色的起点。",
  "你的十项生命体征图表", "为什么有两个数字？",
  "你的 SuRoute 指数（{i}）用 Cima financiera 一书的目标衡量你的十项生命体征。你的评估量表（{r}）把你的五个维度各自放到一个等级，用来制定计划。两者衡量的东西不同，所以可能不一致。",
  "你的 SuRoute 财务健康指数是 {i}/100（{b}），你的攀登指数是通往绿色的 {a}%。", "你的 SuRoute 财务健康指数是 {i}/100（{b}）。"],
"ja": ["目標：{v}以上", "目標：{v}まで", "目標：使用資産を除いてもプラス", "データなし", "緑まで{n}%",
  "SuRoute指数を構成する10の指標。各バーは緑にどれだけ近いかを示し、線は黄色の始まりを示します。",
  "10のバイタルサインのグラフ", "なぜ数字が2つあるの？",
  "SuRoute指数（{i}）は、10のバイタルサインをCima financieraの目標と比べて測ります。ルーブリック（{r}）は5つの領域をそれぞれの段階に置き、計画づくりに使います。測るものが違うので、一致しないことがあります。",
  "あなたのSuRoute金融健康指数は100中{i}（{b}）、上昇指数は緑まで{a}%です。", "あなたのSuRoute金融健康指数は100中{i}（{b}）です。"],
"ko": ["목표: {v} 이상", "목표: {v} 이하", "목표: 사용 자산 제외 시에도 플러스", "데이터 없음", "초록까지 {n}%",
  "SuRoute 지수를 이루는 10가지 지표. 각 막대는 초록에 얼마나 가까운지 보여 주고, 선은 노랑이 시작되는 곳을 표시합니다.",
  "10가지 생체 신호 그래프", "왜 숫자가 두 개인가요?",
  "SuRoute 지수({i})는 10가지 생체 신호를 Cima financiera 책의 목표와 비교해 측정합니다. 루브릭({r})은 다섯 가지 영역을 각각 한 단계에 놓아 계획을 세웁니다. 측정하는 것이 달라서 일치하지 않을 수 있습니다.",
  "당신의 SuRoute 재무 건강 지수는 100점 중 {i}점({b})이고, 상승 지수는 초록까지 {a}%입니다.", "당신의 SuRoute 재무 건강 지수는 100점 중 {i}점({b})입니다."],
"ar": ["الهدف: {v} أو أكثر", "الهدف: حتى {v}", "الهدف: موجب دون أصول الاستخدام", "لا بيانات", "{n}٪ من الطريق إلى الأخضر",
  "المؤشرات العشرة التي تكوّن مؤشر SuRoute لديك. يبيّن كل شريط مدى قربه من الأخضر؛ ويحدد الخط بداية الأصفر.",
  "علاماتك الحيوية العشر في رسم بياني", "لماذا رقمان؟",
  "مؤشر SuRoute لديك ({i}) يقيس علاماتك الحيوية العشر مقابل أهداف كتاب Cima financiera. وجدول التقييم ({r}) يضع كل بُعد من أبعادك الخمسة في مستوى لبناء خطتك. يقيسان أشياء مختلفة؛ لذلك قد لا يتطابقان.",
  "مؤشر SuRoute للصحة المالية لديك {i} من 100 ({b})، ومؤشر الصعود {a}٪ من الطريق إلى الأخضر.", "مؤشر SuRoute للصحة المالية لديك {i} من 100 ({b})."],
"hi": ["लक्ष्य: {v} या अधिक", "लक्ष्य: {v} तक", "लक्ष्य: उपयोग की संपत्ति के बिना भी धनात्मक", "डेटा नहीं", "हरे तक {n}% रास्ता",
  "आपके SuRoute सूचकांक को बनाने वाले दस संकेतक। हर पट्टी दिखाती है कि वह हरे के कितने पास है; रेखा बताती है कि पीला कहाँ शुरू होता है।",
  "आपके दस जीवन-संकेत ग्राफ़ में", "दो संख्याएँ क्यों?",
  "आपका SuRoute सूचकांक ({i}) आपके दस जीवन-संकेतों को Cima financiera पुस्तक के लक्ष्यों से मापता है। आपकी रूब्रिक ({r}) आपके पाँच आयामों में से हर एक को एक स्तर पर रखती है ताकि योजना बने। ये अलग चीज़ें मापते हैं; इसलिए मेल न खाना संभव है।",
  "आपका SuRoute वित्तीय स्वास्थ्य सूचकांक 100 में से {i} ({b}) है और आपका आरोहण सूचकांक हरे तक {a}% रास्ता है।", "आपका SuRoute वित्तीय स्वास्थ्य सूचकांक 100 में से {i} ({b}) है।"],
"ru": ["Цель: {v} и больше", "Цель: до {v}", "Цель: плюс без учёта личного имущества", "Нет данных", "{n} % пути к зелёному",
  "Десять показателей, из которых складывается ваш индекс SuRoute. Каждая полоса показывает, насколько он близок к зелёному; линия отмечает начало жёлтой зоны.",
  "Ваши десять жизненных показателей на графике", "Почему два числа?",
  "Индекс SuRoute ({i}) измеряет ваши десять жизненных показателей по целям книги Cima financiera. Рубрика ({r}) ставит каждое из пяти измерений на свой уровень, чтобы составить план. Они измеряют разное, поэтому могут не совпадать.",
  "Ваш индекс финансового здоровья SuRoute — {i} из 100 ({b}), а индекс восхождения — {a} % пути к зелёному.", "Ваш индекс финансового здоровья SuRoute — {i} из 100 ({b})."],
}
if __name__ == "__main__":
    for k, v in T.items():
        assert len(v) == len(K), k
        p = os.path.join(R, k + ".json"); d = json.load(open(p, encoding="utf-8"))
        d["mt"].update(dict(zip(K, v)))
        with open(p, "w", encoding="utf-8") as f: json.dump(d, f, ensure_ascii=False, indent=0)
    print("signos:", len(T), "idiomas")
