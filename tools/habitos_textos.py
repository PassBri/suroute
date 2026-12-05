#!/usr/bin/env python3
"""Costo de vida y hábitos (análisis financiero) en los 12 idiomas (res/values*/strings.xml) y la sección del informe (assets/informe).
Uso: python3 tools/habitos_textos.py && python3 tools/ios_textos.py"""
import os, re, json
RAIZ = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main")
K = ["hb_vacio", "hb_costo_t", "hb_basico", "hb_completo", "hb_anual", "hb_real", "hb_pct", "hb_fondo", "hb_div_t", "hb_div_d",
     "hb_c_bolsillo", "hb_c_real", "hb_c_pct", "hb_c_sano", "hb_c_tope", "hb_demas_t", "hb_demas_item", "hb_demas_no", "hb_plan_t",
     "hb_sem1", "hb_sem2", "hb_sem3", "hb_sem4", "hb_habitos_t", "hb_h_pagate", "hb_h_72", "hb_h_revision", "hb_h_anuales", "hb_h_sin_anuales",
     "hb_consejos_t", "hb_k_deficit", "hb_k_verde", "hb_k_amarilla", "hb_k_construye", "hb_k_fondo", "hb_k_deudas", "hb_k_topes", "hb_k_bien"]
T = {
"es": ["Anota tus ingresos y gastos de cada día para ver tu costo de vida y tu plan de hábitos.", "Tu costo de vida", "Básico (lo esencial)", "Completo (esencial + variable)", "Gastos del año, por mes", "Costo de vida real", "Es el %1$d %% de lo que entra",
  "Tu fondo de emergencia cubre %1$s meses de lo esencial (meta: de 3 a 6).", "Cómo dividir tus gastos", "Cada bolsillo frente a lo sano para tu ingreso, y el tope que te sugerimos.",
  "Bolsillo", "Al mes", "De tu ingreso", "Sano", "Tope sugerido", "En qué gastas de más", "%1$s: %2$s de más al mes (%3$s al año).", "Ningún bolsillo pasa de lo sano. ¡Bien!", "Plan de 4 semanas para ajustar tus hábitos",
  "Semana 1 · Observa: anota cada gasto sin cambiar nada (unos %1$s por semana).", "Semana 2 · Baja 10 %%: no pases de %1$s.", "Semana 3 · Baja 20 %%: no pases de %1$s.", "Semana 4 · Fija tu tope: %1$s por semana, %2$s al mes.",
  "Hábitos que te sostienen", "Págate primero: el día que recibes tu ingreso aparta %1$s para ahorro e inversión.", "Regla de las 72 horas: espera tres días antes de cualquier compra que no sea esencial.",
  "Revisión del domingo: 10 minutos para mirar tu montaña y ajustar los topes de la semana.", "Gastos del año: aparta %1$s al mes en la Reserva del año.", "Gastos del año: registra el SOAT, la matrícula o el predial para que no te tomen por sorpresa.",
  "Consejos para ti", "Tu vida cuesta %1$s más de lo que entra cada mes. Empieza por la mochila amarilla y por un fijo que puedas negociar.",
  "Lo esencial se lleva el %1$d %% (sano: hasta 50 %%). Renegocia un fijo: arriendo, plan de celular o una deuda.", "Lo variable se lleva el %1$d %% (sano: hasta 30 %%). Pon topes a Diversión, Compras y Gastos hormiga.",
  "Construyes el %1$d %% de lo que entra (meta: 20 %%). Aparta %2$s más cada mes.", "Llena tu fondo de emergencia: te faltan %1$s para cubrir 3 meses de lo esencial.",
  "Las deudas se llevan el %1$d %% (sano: hasta 30 %%). Revisa tu plan en Salir de deudas.", "Ponle tope a cada bolsillo de gastos: así sabes si te alcanza antes de gastar.", "Vas muy bien: mantén tus topes y sube tu inversión poco a poco."],
"en": ["Log your income and spending each day to see your cost of living and your habits plan.", "Your cost of living", "Basic (essentials)", "Full (essentials + variable)", "Yearly expenses, per month", "Real cost of living", "That's %1$d %% of what comes in",
  "Your emergency fund covers %1$s months of essentials (goal: 3 to 6).", "How to split your spending", "Each pocket against what's healthy for your income, and the cap we suggest.",
  "Pocket", "Per month", "Of your income", "Healthy", "Suggested cap", "Where you overspend", "%1$s: %2$s too much a month (%3$s a year).", "No pocket goes over the healthy level. Well done!", "4-week plan to adjust your habits",
  "Week 1 · Observe: log every expense without changing anything (about %1$s a week).", "Week 2 · Cut 10 %%: don't go over %1$s.", "Week 3 · Cut 20 %%: don't go over %1$s.", "Week 4 · Set your cap: %1$s a week, %2$s a month.",
  "Habits that keep you going", "Pay yourself first: on payday, set aside %1$s for savings and investment.", "72-hour rule: wait three days before any non-essential purchase.",
  "Sunday review: 10 minutes to look at your mountain and adjust the week's caps.", "Yearly expenses: set aside %1$s a month in the Yearly reserve.", "Yearly expenses: log car insurance, tuition or property tax so they don't catch you off guard.",
  "Tips for you", "Your life costs %1$s more than what comes in each month. Start with the yellow backpack and a fixed cost you can negotiate.",
  "Essentials take %1$d %% (healthy: up to 50 %%). Renegotiate a fixed cost: rent, phone plan or a debt.", "Variable spending takes %1$d %% (healthy: up to 30 %%). Set caps on Fun, Shopping and Small daily spends.",
  "You build %1$d %% of what comes in (goal: 20 %%). Set aside %2$s more each month.", "Fill your emergency fund: you need %1$s more to cover 3 months of essentials.",
  "Debts take %1$d %% (healthy: up to 30 %%). Check your plan in Get out of debt.", "Give every spending pocket a cap: you'll know if you can afford it before you spend.", "You're doing great: keep your caps and raise your investment little by little."],
"pt": ["Anote suas receitas e gastos de cada dia para ver seu custo de vida e seu plano de hábitos.", "Seu custo de vida", "Básico (o essencial)", "Completo (essencial + variável)", "Gastos do ano, por mês", "Custo de vida real", "É %1$d %% do que entra",
  "Seu fundo de emergência cobre %1$s meses do essencial (meta: de 3 a 6).", "Como dividir seus gastos", "Cada bolso frente ao que é saudável para sua renda, e o teto que sugerimos.",
  "Bolso", "Por mês", "Da sua renda", "Saudável", "Teto sugerido", "Onde você gasta demais", "%1$s: %2$s a mais por mês (%3$s por ano).", "Nenhum bolso passa do saudável. Muito bem!", "Plano de 4 semanas para ajustar seus hábitos",
  "Semana 1 · Observe: anote cada gasto sem mudar nada (cerca de %1$s por semana).", "Semana 2 · Reduza 10 %%: não passe de %1$s.", "Semana 3 · Reduza 20 %%: não passe de %1$s.", "Semana 4 · Fixe seu teto: %1$s por semana, %2$s por mês.",
  "Hábitos que te sustentam", "Pague-se primeiro: no dia em que recebe, separe %1$s para poupança e investimento.", "Regra das 72 horas: espere três dias antes de qualquer compra não essencial.",
  "Revisão de domingo: 10 minutos para olhar sua montanha e ajustar os tetos da semana.", "Gastos do ano: separe %1$s por mês na Reserva do ano.", "Gastos do ano: registre o seguro do carro, a matrícula ou o IPTU para não ser pego de surpresa.",
  "Conselhos para você", "Sua vida custa %1$s a mais do que entra por mês. Comece pela mochila amarela e por um gasto fixo que possa negociar.",
  "O essencial leva %1$d %% (saudável: até 50 %%). Renegocie um fixo: aluguel, plano de celular ou uma dívida.", "O variável leva %1$d %% (saudável: até 30 %%). Ponha tetos em Diversão, Compras e Gastos formiga.",
  "Você constrói %1$d %% do que entra (meta: 20 %%). Separe %2$s a mais por mês.", "Complete seu fundo de emergência: faltam %1$s para cobrir 3 meses do essencial.",
  "As dívidas levam %1$d %% (saudável: até 30 %%). Revise seu plano em Sair das dívidas.", "Dê um teto a cada bolso de gastos: assim você sabe se cabe antes de gastar.", "Você vai muito bem: mantenha seus tetos e aumente seu investimento aos poucos."],
"fr": ["Note tes revenus et dépenses de chaque jour pour voir ton coût de la vie et ton plan d’habitudes.", "Ton coût de la vie", "De base (l’essentiel)", "Complet (essentiel + variable)", "Dépenses annuelles, par mois", "Coût de la vie réel", "C’est %1$d %% de ce qui entre",
  "Ton fonds d’urgence couvre %1$s mois d’essentiel (objectif : de 3 à 6).", "Comment répartir tes dépenses", "Chaque poche face à ce qui est sain pour ton revenu, et le plafond que nous suggérons.",
  "Poche", "Par mois", "De ton revenu", "Sain", "Plafond suggéré", "Où tu dépenses trop", "%1$s : %2$s de trop par mois (%3$s par an).", "Aucune poche ne dépasse le niveau sain. Bravo !", "Plan de 4 semaines pour ajuster tes habitudes",
  "Semaine 1 · Observe : note chaque dépense sans rien changer (environ %1$s par semaine).", "Semaine 2 · Baisse de 10 %% : ne dépasse pas %1$s.", "Semaine 3 · Baisse de 20 %% : ne dépasse pas %1$s.", "Semaine 4 · Fixe ton plafond : %1$s par semaine, %2$s par mois.",
  "Les habitudes qui te portent", "Paie-toi d’abord : le jour où tu reçois ton revenu, mets %1$s de côté pour l’épargne et l’investissement.", "Règle des 72 heures : attends trois jours avant tout achat non essentiel.",
  "Bilan du dimanche : 10 minutes pour regarder ta montagne et ajuster les plafonds de la semaine.", "Dépenses annuelles : mets %1$s de côté par mois dans la Réserve de l’année.", "Dépenses annuelles : note l’assurance auto, l’inscription ou la taxe foncière pour ne pas être surpris.",
  "Conseils pour toi", "Ta vie coûte %1$s de plus que ce qui entre chaque mois. Commence par le sac jaune et par une charge fixe que tu peux négocier.",
  "L’essentiel prend %1$d %% (sain : jusqu’à 50 %%). Renégocie une charge fixe : loyer, forfait mobile ou une dette.", "Le variable prend %1$d %% (sain : jusqu’à 30 %%). Mets des plafonds à Loisirs, Achats et Petites dépenses.",
  "Tu construis %1$d %% de ce qui entre (objectif : 20 %%). Mets %2$s de plus de côté chaque mois.", "Remplis ton fonds d’urgence : il te manque %1$s pour couvrir 3 mois d’essentiel.",
  "Les dettes prennent %1$d %% (sain : jusqu’à 30 %%). Revois ton plan dans Sortir des dettes.", "Donne un plafond à chaque poche de dépenses : tu sauras si tu peux te le permettre avant de dépenser.", "Tu t’en sors très bien : garde tes plafonds et augmente ton investissement peu à peu."],
"de": ["Trage jeden Tag deine Einnahmen und Ausgaben ein, um deine Lebenshaltungskosten und deinen Gewohnheitsplan zu sehen.", "Deine Lebenshaltungskosten", "Grundbedarf (das Wesentliche)", "Gesamt (Wesentliches + Variables)", "Jahresausgaben pro Monat", "Echte Lebenshaltungskosten", "Das sind %1$d %% deiner Einnahmen",
  "Dein Notgroschen deckt %1$s Monate Grundbedarf (Ziel: 3 bis 6).", "So teilst du deine Ausgaben auf", "Jedes Fach im Vergleich zum gesunden Anteil deines Einkommens und das vorgeschlagene Limit.",
  "Fach", "Pro Monat", "Vom Einkommen", "Gesund", "Vorgeschlagenes Limit", "Wo du zu viel ausgibst", "%1$s: %2$s zu viel im Monat (%3$s im Jahr).", "Kein Fach liegt über dem gesunden Anteil. Sehr gut!", "4-Wochen-Plan für deine Gewohnheiten",
  "Woche 1 · Beobachten: Trag jede Ausgabe ein, ohne etwas zu ändern (etwa %1$s pro Woche).", "Woche 2 · 10 %% weniger: nicht mehr als %1$s.", "Woche 3 · 20 %% weniger: nicht mehr als %1$s.", "Woche 4 · Limit festlegen: %1$s pro Woche, %2$s im Monat.",
  "Gewohnheiten, die dich tragen", "Bezahl dich zuerst: Leg am Zahltag %1$s für Sparen und Investieren zurück.", "72-Stunden-Regel: Warte drei Tage vor jedem nicht notwendigen Kauf.",
  "Sonntags-Check: 10 Minuten, um deinen Berg anzusehen und die Limits der Woche anzupassen.", "Jahresausgaben: Leg monatlich %1$s in die Jahresrücklage.", "Jahresausgaben: Trag Kfz-Versicherung, Schulgeld oder Grundsteuer ein, damit sie dich nicht überraschen.",
  "Tipps für dich", "Dein Leben kostet %1$s mehr, als monatlich hereinkommt. Fang beim gelben Rucksack und bei einem verhandelbaren Fixkosten-Posten an.",
  "Das Wesentliche nimmt %1$d %% (gesund: bis 50 %%). Verhandle einen Fixposten neu: Miete, Handytarif oder einen Kredit.", "Variables nimmt %1$d %% (gesund: bis 30 %%). Setz Limits für Freizeit, Einkäufe und Kleinausgaben.",
  "Du baust %1$d %% deiner Einnahmen auf (Ziel: 20 %%). Leg jeden Monat %2$s mehr zurück.", "Füll deinen Notgroschen: Dir fehlen %1$s für 3 Monate Grundbedarf.",
  "Schulden nehmen %1$d %% (gesund: bis 30 %%). Prüf deinen Plan unter Raus aus den Schulden.", "Gib jedem Ausgabenfach ein Limit: So weißt du vor dem Ausgeben, ob es reicht.", "Du machst das sehr gut: Halte deine Limits und erhöhe deine Investitionen nach und nach."],
"it": ["Annota entrate e spese di ogni giorno per vedere il tuo costo della vita e il tuo piano di abitudini.", "Il tuo costo della vita", "Di base (l’essenziale)", "Completo (essenziale + variabile)", "Spese annuali, al mese", "Costo della vita reale", "È il %1$d %% di ciò che entra",
  "Il tuo fondo di emergenza copre %1$s mesi di essenziale (obiettivo: da 3 a 6).", "Come dividere le tue spese", "Ogni tasca rispetto a ciò che è sano per il tuo reddito, e il tetto che ti suggeriamo.",
  "Tasca", "Al mese", "Del tuo reddito", "Sano", "Tetto suggerito", "Dove spendi troppo", "%1$s: %2$s in più al mese (%3$s all’anno).", "Nessuna tasca supera il livello sano. Ottimo!", "Piano di 4 settimane per regolare le tue abitudini",
  "Settimana 1 · Osserva: annota ogni spesa senza cambiare nulla (circa %1$s a settimana).", "Settimana 2 · Riduci del 10 %%: non superare %1$s.", "Settimana 3 · Riduci del 20 %%: non superare %1$s.", "Settimana 4 · Fissa il tetto: %1$s a settimana, %2$s al mese.",
  "Abitudini che ti sostengono", "Paga prima te stesso: il giorno in cui ricevi il reddito, metti da parte %1$s per risparmio e investimento.", "Regola delle 72 ore: aspetta tre giorni prima di qualsiasi acquisto non essenziale.",
  "Revisione della domenica: 10 minuti per guardare la tua montagna e regolare i tetti della settimana.", "Spese annuali: metti da parte %1$s al mese nella Riserva dell’anno.", "Spese annuali: registra assicurazione auto, iscrizione o IMU perché non ti colgano di sorpresa.",
  "Consigli per te", "La tua vita costa %1$s in più di ciò che entra ogni mese. Inizia dallo zaino giallo e da una spesa fissa che puoi negoziare.",
  "L’essenziale prende il %1$d %% (sano: fino al 50 %%). Rinegozia una spesa fissa: affitto, piano telefonico o un debito.", "Il variabile prende il %1$d %% (sano: fino al 30 %%). Metti tetti a Svago, Acquisti e Spese formica.",
  "Costruisci il %1$d %% di ciò che entra (obiettivo: 20 %%). Metti da parte %2$s in più ogni mese.", "Riempi il fondo di emergenza: ti mancano %1$s per coprire 3 mesi di essenziale.",
  "I debiti prendono il %1$d %% (sano: fino al 30 %%). Rivedi il piano in Uscire dai debiti.", "Dai un tetto a ogni tasca di spesa: saprai se te lo puoi permettere prima di spendere.", "Vai benissimo: mantieni i tetti e aumenta gli investimenti poco a poco."],
"zh": ["记录每天的收入和支出，就能看到你的生活成本和习惯计划。", "你的生活成本", "基本（必需）", "完整（必需 + 可变）", "年度支出（每月）", "真实生活成本", "占收入的 %1$d%%",
  "你的应急基金可支撑 %1$s 个月的必需开支（目标：3 到 6 个月）。", "如何分配你的支出", "每个口袋与适合你收入的健康比例对比，以及建议上限。",
  "口袋", "每月", "占收入", "健康", "建议上限", "你在哪些方面花太多", "%1$s：每月多花 %2$s（每年 %3$s）。", "没有口袋超出健康比例，做得好！", "4 周习惯调整计划",
  "第 1 周 · 观察：记录每笔支出，什么都不改（每周约 %1$s）。", "第 2 周 · 减少 10%%：不超过 %1$s。", "第 3 周 · 减少 20%%：不超过 %1$s。", "第 4 周 · 定下上限：每周 %1$s，每月 %2$s。",
  "支撑你的习惯", "先付钱给自己：发薪当天就拿出 %1$s 用于储蓄和投资。", "72 小时规则：任何非必需的购买先等三天。",
  "周日回顾：用 10 分钟看看你的山，调整本周上限。", "年度支出：每月往年度储备存 %1$s。", "年度支出：记下车险、学费或房产税，免得措手不及。",
  "给你的建议", "你的生活每月比收入多花 %1$s。先从黄色背包和一项可协商的固定支出开始。",
  "必需开支占 %1$d%%（健康：最多 50%%）。重新协商一项固定支出：房租、手机套餐或一笔债务。", "可变开支占 %1$d%%（健康：最多 30%%）。给娱乐、购物和小额消费设上限。",
  "你积累了收入的 %1$d%%（目标：20%%）。每月多存 %2$s。", "补足应急基金：还差 %1$s 才够 3 个月的必需开支。",
  "债务占 %1$d%%（健康：最多 30%%）。在「摆脱债务」中查看你的计划。", "给每个支出口袋设上限：花钱之前就知道够不够。", "你做得很好：保持上限，逐步增加投资。"],
"ja": ["毎日の収入と支出を記録すると、生活費と習慣プランが見えます。", "あなたの生活費", "基本（必需）", "全体（必需＋変動）", "年間支出（月あたり）", "実際の生活費", "収入の %1$d%%",
  "緊急資金で必需の支出を %1$s か月まかなえます（目標：3〜6か月）。", "支出の分け方", "各ポケットを収入に対する健全な割合と比べ、おすすめの上限を示します。",
  "ポケット", "月あたり", "収入に対して", "健全", "おすすめ上限", "使いすぎているところ", "%1$s：月 %2$s の使いすぎ（年 %3$s）。", "健全な割合を超えるポケットはありません。すばらしい！", "習慣を整える4週間プラン",
  "1週目・観察：何も変えずにすべての支出を記録（週およそ %1$s）。", "2週目・10%%減らす：%1$s を超えない。", "3週目・20%%減らす：%1$s を超えない。", "4週目・上限を決める：週 %1$s、月 %2$s。",
  "あなたを支える習慣", "先に自分に払う：収入を受け取った日に、貯蓄と投資のために %1$s を取り分ける。", "72時間ルール：必需でない買い物は3日待つ。",
  "日曜日の見直し：10分であなたの山を見て、今週の上限を調整する。", "年間の支出：毎月 %1$s を年間の備えに。", "年間の支出：自賠責、授業料、固定資産税を記録して、不意打ちを防ぎましょう。",
  "あなたへのアドバイス", "毎月、収入より %1$s 多くかかっています。黄色いリュックと、交渉できる固定費から始めましょう。",
  "必需が %1$d%%（健全：50%%まで）。家賃、スマホのプラン、借金などの固定費を見直しましょう。", "変動が %1$d%%（健全：30%%まで）。娯楽、買い物、ちょこちょこ出費に上限を。",
  "収入の %1$d%% を積み上げています（目標：20%%）。毎月あと %2$s 取り分けましょう。", "緊急資金を満たしましょう：必需の3か月分まであと %1$s です。",
  "借金が %1$d%%（健全：30%%まで）。「借金から抜け出す」でプランを確認しましょう。", "支出のポケットすべてに上限を：使う前に足りるかがわかります。", "とても順調です：上限を守り、少しずつ投資を増やしましょう。"],
"ko": ["매일 수입과 지출을 기록하면 생활비와 습관 계획을 볼 수 있어요.", "나의 생활비", "기본(필수)", "전체(필수 + 변동)", "연간 지출(월 기준)", "실제 생활비", "수입의 %1$d%%",
  "비상금으로 필수 지출 %1$s개월을 버틸 수 있어요(목표: 3~6개월).", "지출 나누는 법", "각 주머니를 수입 대비 건강한 비율과 비교하고, 권장 한도를 보여 줘요.",
  "주머니", "월", "수입 대비", "건강", "권장 한도", "과하게 쓰는 곳", "%1$s: 매달 %2$s 초과(1년 %3$s).", "건강한 비율을 넘는 주머니가 없어요. 잘하고 있어요!", "습관을 바꾸는 4주 계획",
  "1주 · 관찰: 아무것도 바꾸지 말고 모든 지출을 기록(주당 약 %1$s).", "2주 · 10%% 줄이기: %1$s을(를) 넘지 않기.", "3주 · 20%% 줄이기: %1$s을(를) 넘지 않기.", "4주 · 한도 정하기: 주 %1$s, 월 %2$s.",
  "나를 지탱하는 습관", "나에게 먼저 지급: 수입이 들어온 날 %1$s을(를) 저축과 투자로 떼어 두세요.", "72시간 규칙: 필수가 아닌 구매는 사흘 기다리세요.",
  "일요일 점검: 10분 동안 나의 산을 보고 이번 주 한도를 조정하세요.", "연간 지출: 매달 %1$s을(를) 연간 적립금에.", "연간 지출: 자동차 보험, 등록금, 재산세를 기록해 갑자기 당황하지 않게 하세요.",
  "나를 위한 조언", "매달 들어오는 돈보다 %1$s 더 쓰고 있어요. 노란 배낭과 협상할 수 있는 고정비부터 시작하세요.",
  "필수 지출이 %1$d%%예요(건강: 50%%까지). 월세, 휴대폰 요금제, 대출 같은 고정비를 다시 협상하세요.", "변동 지출이 %1$d%%예요(건강: 30%%까지). 여가, 쇼핑, 소소한 지출에 한도를 정하세요.",
  "수입의 %1$d%%를 쌓고 있어요(목표: 20%%). 매달 %2$s 더 떼어 두세요.", "비상금을 채우세요: 필수 지출 3개월분까지 %1$s 남았어요.",
  "부채가 %1$d%%예요(건강: 30%%까지). ‘빚에서 벗어나기’에서 계획을 확인하세요.", "지출 주머니마다 한도를 정하세요: 쓰기 전에 충분한지 알 수 있어요.", "아주 잘하고 있어요: 한도를 지키고 투자를 조금씩 늘려 보세요."],
"ar": ["سجّل دخلك ومصروفاتك كل يوم لترى تكلفة معيشتك وخطة عاداتك.", "تكلفة معيشتك", "الأساسية (الضروريات)", "الكاملة (الضروري + المتغيّر)", "مصروفات السنة، شهريًا", "تكلفة المعيشة الحقيقية", "إنها %1$d٪ مما يدخل",
  "يغطي صندوق طوارئك %1$s أشهر من الضروريات (الهدف: من 3 إلى 6).", "كيف تقسّم مصروفاتك", "كل جيب مقارنةً بالنسبة الصحية لدخلك، والحد الذي نقترحه.",
  "الجيب", "شهريًا", "من دخلك", "الصحي", "الحد المقترح", "أين تنفق أكثر من اللازم", "%1$s: %2$s زيادة في الشهر (%3$s في السنة).", "لا يتجاوز أي جيب النسبة الصحية. أحسنت!", "خطة 4 أسابيع لضبط عاداتك",
  "الأسبوع 1 · راقب: سجّل كل مصروف دون تغيير شيء (نحو %1$s في الأسبوع).", "الأسبوع 2 · خفّض 10٪: لا تتجاوز %1$s.", "الأسبوع 3 · خفّض 20٪: لا تتجاوز %1$s.", "الأسبوع 4 · ثبّت حدّك: %1$s في الأسبوع، %2$s في الشهر.",
  "عادات تسندك", "ادفع لنفسك أولًا: يوم استلام دخلك، خصّص %1$s للادخار والاستثمار.", "قاعدة 72 ساعة: انتظر ثلاثة أيام قبل أي شراء غير ضروري.",
  "مراجعة الأحد: 10 دقائق لتنظر إلى جبلك وتضبط حدود الأسبوع.", "مصروفات السنة: خصّص %1$s شهريًا في احتياطي العام.", "مصروفات السنة: سجّل تأمين السيارة أو الرسوم الدراسية أو ضريبة العقار كي لا تفاجئك.",
  "نصائح لك", "تكلّفك حياتك %1$s أكثر مما يدخل كل شهر. ابدأ بالحقيبة الصفراء وبمصروف ثابت يمكنك التفاوض عليه.",
  "الضروريات تأخذ %1$d٪ (الصحي: حتى 50٪). أعد التفاوض على مصروف ثابت: الإيجار أو باقة الهاتف أو دين.", "المتغيّر يأخذ %1$d٪ (الصحي: حتى 30٪). ضع حدودًا للترفيه والمشتريات والمصروفات الصغيرة.",
  "تبني %1$d٪ مما يدخل (الهدف: 20٪). خصّص %2$s إضافية كل شهر.", "املأ صندوق الطوارئ: ينقصك %1$s لتغطية 3 أشهر من الضروريات.",
  "الديون تأخذ %1$d٪ (الصحي: حتى 30٪). راجع خطتك في الخروج من الديون.", "ضع حدًّا لكل جيب مصروفات: هكذا تعرف إن كان المال يكفي قبل أن تنفق.", "أنت تُبلي حسنًا: حافظ على حدودك وزِد استثمارك شيئًا فشيئًا."],
"hi": ["अपने रोज़ के आय-व्यय लिखें, ताकि आपकी जीवन-लागत और आदतों की योजना दिख सके।", "आपकी जीवन-लागत", "बुनियादी (ज़रूरी)", "पूरी (ज़रूरी + बदलने वाले)", "सालाना खर्च, हर महीने", "असली जीवन-लागत", "यह आय का %1$d%% है",
  "आपका आपात कोष ज़रूरी खर्चों के %1$s महीने संभालता है (लक्ष्य: 3 से 6)।", "अपने खर्च कैसे बाँटें", "हर जेब आपकी आय के हिसाब से स्वस्थ हिस्से के मुकाबले, और हमारी सुझाई सीमा।",
  "जेब", "हर महीने", "आय का", "स्वस्थ", "सुझाई सीमा", "आप कहाँ ज़्यादा खर्च करते हैं", "%1$s: हर महीने %2$s ज़्यादा (साल में %3$s)।", "कोई जेब स्वस्थ सीमा पार नहीं करती। बहुत बढ़िया!", "आदतें सुधारने की 4 हफ़्ते की योजना",
  "हफ़्ता 1 · देखें: कुछ बदले बिना हर खर्च लिखें (हफ़्ते में लगभग %1$s)।", "हफ़्ता 2 · 10%% घटाएँ: %1$s से ज़्यादा नहीं।", "हफ़्ता 3 · 20%% घटाएँ: %1$s से ज़्यादा नहीं।", "हफ़्ता 4 · सीमा तय करें: हफ़्ते में %1$s, महीने में %2$s।",
  "आदतें जो आपको सँभालती हैं", "पहले खुद को भुगतान करें: आय मिलने वाले दिन %1$s बचत और निवेश के लिए अलग रखें।", "72 घंटे का नियम: गैर-ज़रूरी खरीदारी से पहले तीन दिन रुकें।",
  "रविवार की समीक्षा: 10 मिनट अपना पर्वत देखें और हफ़्ते की सीमाएँ ठीक करें।", "सालाना खर्च: हर महीने %1$s साल के रिज़र्व में रखें।", "सालाना खर्च: वाहन बीमा, फ़ीस या संपत्ति कर लिखें, ताकि ये अचानक न आएँ।",
  "आपके लिए सुझाव", "आपकी ज़िंदगी हर महीने आय से %1$s ज़्यादा खर्च करती है। पीले बैग और किसी ऐसे तय खर्च से शुरू करें जिस पर मोलभाव हो सके।",
  "ज़रूरी खर्च %1$d%% ले रहे हैं (स्वस्थ: 50%% तक)। किसी तय खर्च पर फिर से बात करें: किराया, फ़ोन प्लान या कोई कर्ज़।", "बदलने वाले खर्च %1$d%% ले रहे हैं (स्वस्थ: 30%% तक)। मनोरंजन, खरीदारी और छोटे खर्चों की सीमा तय करें।",
  "आप आय का %1$d%% जोड़ रहे हैं (लक्ष्य: 20%%)। हर महीने %2$s और अलग रखें।", "अपना आपात कोष भरें: ज़रूरी खर्चों के 3 महीनों के लिए %1$s और चाहिए।",
  "कर्ज़ %1$d%% ले रहे हैं (स्वस्थ: 30%% तक)। ‘कर्ज़ से बाहर’ में अपनी योजना देखें।", "खर्च की हर जेब की सीमा तय करें: खर्च करने से पहले पता चलेगा कि पैसा पूरा पड़ेगा या नहीं।", "आप बहुत अच्छा कर रहे हैं: सीमाएँ बनाए रखें और निवेश धीरे-धीरे बढ़ाएँ।"],
"ru": ["Записывайте доходы и расходы каждый день, чтобы увидеть стоимость жизни и план привычек.", "Ваша стоимость жизни", "Базовая (необходимое)", "Полная (необходимое + переменное)", "Ежегодные расходы в месяц", "Реальная стоимость жизни", "Это %1$d %% от доходов",
  "Резервного фонда хватит на %1$s мес. необходимых расходов (цель: от 3 до 6).", "Как распределить расходы", "Каждый карман в сравнении со здоровой долей вашего дохода и предлагаемый лимит.",
  "Карман", "В месяц", "От дохода", "Норма", "Предлагаемый лимит", "Где вы тратите лишнее", "%1$s: на %2$s больше в месяц (%3$s в год).", "Ни один карман не выходит за норму. Отлично!", "4-недельный план по настройке привычек",
  "Неделя 1 · Наблюдайте: записывайте каждый расход, ничего не меняя (около %1$s в неделю).", "Неделя 2 · Минус 10 %%: не больше %1$s.", "Неделя 3 · Минус 20 %%: не больше %1$s.", "Неделя 4 · Задайте лимит: %1$s в неделю, %2$s в месяц.",
  "Привычки, которые поддерживают", "Сначала заплатите себе: в день зарплаты откладывайте %1$s на сбережения и инвестиции.", "Правило 72 часов: ждите три дня перед любой необязательной покупкой.",
  "Воскресный обзор: 10 минут, чтобы посмотреть на свою гору и поправить лимиты недели.", "Ежегодные расходы: откладывайте %1$s в месяц в резерв на год.", "Ежегодные расходы: запишите ОСАГО, оплату учёбы или налог на имущество, чтобы они не застали врасплох.",
  "Советы для вас", "Ваша жизнь обходится на %1$s дороже ваших доходов каждый месяц. Начните с жёлтого рюкзака и с постоянного расхода, который можно пересмотреть.",
  "Необходимое забирает %1$d %% (норма: до 50 %%). Пересмотрите постоянный расход: аренду, тариф связи или долг.", "Переменное забирает %1$d %% (норма: до 30 %%). Задайте лимиты для досуга, покупок и мелких трат.",
  "Вы накапливаете %1$d %% доходов (цель: 20 %%). Откладывайте ещё %2$s в месяц.", "Пополните резервный фонд: до 3 месяцев необходимого не хватает %1$s.",
  "Долги забирают %1$d %% (норма: до 30 %%). Проверьте план в разделе «Выбраться из долгов».", "Задайте лимит каждому карману расходов: так вы узнаете, хватит ли денег, ещё до покупки.", "У вас отлично получается: держите лимиты и понемногу увеличивайте инвестиции."],
}
SEC = {"es": ["Costo de vida y hábitos", "Cuánto cuesta tu vida, cómo dividir tus gastos, en qué gastas de más y un plan de 4 semanas"],
 "en": ["Cost of living and habits", "What your life costs, how to split your spending, where you overspend and a 4-week plan"],
 "pt": ["Custo de vida e hábitos", "Quanto custa sua vida, como dividir seus gastos, onde gasta demais e um plano de 4 semanas"],
 "fr": ["Coût de la vie et habitudes", "Ce que coûte ta vie, comment répartir tes dépenses, où tu dépenses trop et un plan de 4 semaines"],
 "de": ["Lebenshaltungskosten und Gewohnheiten", "Was dein Leben kostet, wie du Ausgaben aufteilst, wo du zu viel ausgibst und ein 4-Wochen-Plan"],
 "it": ["Costo della vita e abitudini", "Quanto costa la tua vita, come dividere le spese, dove spendi troppo e un piano di 4 settimane"],
 "zh": ["生活成本与习惯", "你的生活成本、如何分配支出、哪里花太多，以及 4 周计划"],
 "ja": ["生活費と習慣", "生活費、支出の分け方、使いすぎている所、4週間プラン"],
 "ko": ["생활비와 습관", "생활비, 지출 나누는 법, 과하게 쓰는 곳, 4주 계획"],
 "ar": ["تكلفة المعيشة والعادات", "كم تكلّف حياتك، وكيف تقسّم مصروفاتك، وأين تنفق أكثر، وخطة 4 أسابيع"],
 "hi": ["जीवन-लागत और आदतें", "आपकी ज़िंदगी की लागत, खर्च कैसे बाँटें, कहाँ ज़्यादा खर्च होता है और 4 हफ़्ते की योजना"],
 "ru": ["Стоимость жизни и привычки", "Сколько стоит ваша жизнь, как распределить расходы, где вы тратите лишнее и план на 4 недели"]}
def esc(t): return t.replace("&", "&amp;").replace("<", "&lt;").replace("'", "\\'").replace('"', '\\"')
for lang, vals in T.items():
    assert len(vals) == len(K), (lang, len(vals))
    p = os.path.join(RAIZ, "res", "values" if lang == "es" else f"values-{lang}", "strings.xml")
    x = open(p, encoding="utf-8").read()
    for k, v in zip(K, vals):
        linea = f'    <string name="{k}">{esc(v)}</string>'
        x = re.sub(rf'    <string name="{k}">.*?</string>', lambda _: linea, x) if f'name="{k}"' in x else x.replace("</resources>", linea + "\n</resources>", 1)
    open(p, "w", encoding="utf-8").write(x)
    # la sección del informe (después de la montaña)
    pj = os.path.join(RAIZ, "assets", "informe", f"{lang}.json"); j = json.load(open(pj, encoding="utf-8"))
    def put(o):
        if isinstance(o, dict):
            if isinstance(o.get("secs"), dict) and "montana" in o["secs"]:
                nuevo = {}
                for kk, vv in o["secs"].items():
                    if kk != "habitos": nuevo[kk] = vv
                    if kk == "montana": nuevo["habitos"] = SEC[lang]
                o["secs"] = nuevo; o["habitos"] = SEC[lang][0]; return True
            return any(put(v) for v in o.values())
        return False
    assert put(j), lang
    open(pj, "w", encoding="utf-8").write(json.dumps(j, ensure_ascii=False, indent=0))
print("ok")
