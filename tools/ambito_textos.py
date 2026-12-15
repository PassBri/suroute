"""¿De quién son estas finanzas? Solo yo, en pareja o en familia. 12 idiomas.
Una persona anota por todos y marca de quién es cada ingreso o gasto; los indicadores se calculan sobre el total.
Escribe app/src/main/assets/ambito/<idioma>.json (Android e iPhone), web/js/83-ambito-textos.js (web, español) y la
cadena «amb_titulo» de Android. Uso: python3 tools/ambito_textos.py && python3 tools/ios_textos.py
«pares»: los cambios de texto cuando las cuentas son solo de una persona (hogar sano → finanzas sanas). Se comprueba que
cada frase de hogar exista en los textos actuales de las bandas (cu_nivel_excelente, cu_isf_escala, cu_nivel_moderada_d
y mt.isfLibF del informe), para que el cambio no falle en silencio."""
import json, os, re
D = os.path.dirname(__file__)
A = os.path.join(D, "..", "app", "src", "main")
R = os.path.join(A, "assets", "ambito")
W = os.path.join(D, "..", "web", "js", "83-ambito-textos.js")
L = {}
L["es"] = {
 "t": "¿De quién son estas finanzas?", "d": "Lleva tus cuentas solo, en pareja o en familia.",
 "modos": ["Solo yo", "En pareja", "En familia"],
 "modosD": ["Tus cuentas personales.", "Una persona anota por los dos y marca de quién es cada ingreso o gasto.", "Una persona anota por todos: la pareja, los hijos y quien aporte o gaste en la casa."],
 "yo": "Yo", "hogar": "De todos", "quien": "¿De quién?",
 "miembrosT": "Quiénes están en estas cuentas", "miembrosD": "Escribe el nombre de cada persona. Tú ya estás.",
 "nombre": "Nombre (por ejemplo, Ana)", "agregar": "Agregar", "quitar": "Quitar a {n}",
 "pareja1": "En pareja se lleva a una persona más.",
 "repartoT": "Este mes, por persona", "repartoD": "Lo que entró y salió a nombre de cada uno. Lo marcado «De todos» es compartido.",
 "entro": "Entró", "salio": "Salió", "sinMovs": "Aún no hay movimientos este mes.",
 "nota": "Tu salud financiera, el diagnóstico y el informe se calculan sobre el total de todos.",
 "resumen": ["Solo yo", "En pareja: {n}", "En familia: {n}"],
 "informe": ["", "Cuentas en pareja: {n}. Los indicadores se calculan sobre el total de los dos.", "Cuentas en familia: {n}. Los indicadores se calculan sobre el total de todos."],
 "pares": [["Hogar sano", "Finanzas sanas"], ["hogar sano", "finanzas sanas"], ["tu hogar todavía tiene margen", "tus finanzas todavía tienen margen"]],
}
L["en"] = {
 "t": "Whose finances are these?", "d": "Keep your accounts on your own, as a couple or as a family.",
 "modos": ["Just me", "As a couple", "As a family"],
 "modosD": ["Your personal accounts.", "One person records for both and marks whose each income or expense is.", "One person records for everyone: your partner, the children and anyone who adds to or spends at home."],
 "yo": "Me", "hogar": "Everyone's", "quien": "Whose?",
 "miembrosT": "Who is in these accounts", "miembrosD": "Write each person's name. You're already in.",
 "nombre": "Name (for example, Ana)", "agregar": "Add", "quitar": "Remove {n}",
 "pareja1": "A couple adds one more person.",
 "repartoT": "This month, by person", "repartoD": "What came in and went out under each name. Anything marked «Everyone's» is shared.",
 "entro": "In", "salio": "Out", "sinMovs": "No entries yet this month.",
 "nota": "Your financial health, the diagnosis and the report are calculated on everyone's total.",
 "resumen": ["Just me", "As a couple: {n}", "As a family: {n}"],
 "informe": ["", "Couple's accounts: {n}. The indicators are calculated on the total of both.", "Family accounts: {n}. The indicators are calculated on everyone's total."],
 "pares": [["Healthy household", "Healthy finances"], ["healthy household", "healthy finances"], ["your household still has room", "your finances still have room"]],
}
L["pt"] = {
 "t": "De quem são estas finanças?", "d": "Leve suas contas sozinho, em casal ou em família.",
 "modos": ["Só eu", "Em casal", "Em família"],
 "modosD": ["Suas contas pessoais.", "Uma pessoa anota pelos dois e marca de quem é cada entrada ou gasto.", "Uma pessoa anota por todos: o casal, os filhos e quem contribui ou gasta em casa."],
 "yo": "Eu", "hogar": "De todos", "quien": "De quem?",
 "miembrosT": "Quem está nestas contas", "miembrosD": "Escreva o nome de cada pessoa. Você já está.",
 "nombre": "Nome (por exemplo, Ana)", "agregar": "Adicionar", "quitar": "Remover {n}",
 "pareja1": "Em casal se leva mais uma pessoa.",
 "repartoT": "Este mês, por pessoa", "repartoD": "O que entrou e saiu em nome de cada um. O marcado «De todos» é compartilhado.",
 "entro": "Entrou", "salio": "Saiu", "sinMovs": "Ainda não há movimentos este mês.",
 "nota": "Sua saúde financeira, o diagnóstico e o relatório são calculados sobre o total de todos.",
 "resumen": ["Só eu", "Em casal: {n}", "Em família: {n}"],
 "informe": ["", "Contas em casal: {n}. Os indicadores são calculados sobre o total dos dois.", "Contas em família: {n}. Os indicadores são calculados sobre o total de todos."],
 "pares": [["Lar saudável", "Finanças saudáveis"], ["lar saudável", "finanças saudáveis"], ["seu lar ainda tem margem", "suas finanças ainda têm margem"]],
}
L["fr"] = {
 "t": "À qui sont ces finances ?", "d": "Tiens tes comptes seul, en couple ou en famille.",
 "modos": ["Moi seul", "En couple", "En famille"],
 "modosD": ["Tes comptes personnels.", "Une personne note pour les deux et indique à qui est chaque revenu ou dépense.", "Une personne note pour tous : le couple, les enfants et ceux qui apportent ou dépensent à la maison."],
 "yo": "Moi", "hogar": "À tous", "quien": "À qui ?",
 "miembrosT": "Qui est dans ces comptes", "miembrosD": "Écris le prénom de chaque personne. Tu y es déjà.",
 "nombre": "Prénom (par exemple, Ana)", "agregar": "Ajouter", "quitar": "Retirer {n}",
 "pareja1": "En couple, on ajoute une personne.",
 "repartoT": "Ce mois-ci, par personne", "repartoD": "Ce qui est entré et sorti au nom de chacun. Ce qui est marqué « À tous » est partagé.",
 "entro": "Entré", "salio": "Sorti", "sinMovs": "Pas encore de mouvements ce mois-ci.",
 "nota": "Ta santé financière, le diagnostic et le rapport se calculent sur le total de tous.",
 "resumen": ["Moi seul", "En couple : {n}", "En famille : {n}"],
 "informe": ["", "Comptes en couple : {n}. Les indicateurs se calculent sur le total des deux.", "Comptes en famille : {n}. Les indicateurs se calculent sur le total de tous."],
 "pares": [["Foyer sain", "Finances saines"], ["foyer sain", "finances saines"], ["ton foyer a encore la marge", "tes finances ont encore la marge"]],
}
L["de"] = {
 "t": "Wessen Finanzen sind das?", "d": "Führe deine Konten allein, als Paar oder als Familie.",
 "modos": ["Nur ich", "Als Paar", "Als Familie"],
 "modosD": ["Deine persönlichen Konten.", "Eine Person trägt für beide ein und markiert, wem jede Einnahme oder Ausgabe gehört.", "Eine Person trägt für alle ein: Partner, Kinder und alle, die zu Hause beitragen oder ausgeben."],
 "yo": "Ich", "hogar": "Gemeinsam", "quien": "Wessen?",
 "miembrosT": "Wer zu diesen Konten gehört", "miembrosD": "Schreib den Namen jeder Person. Du bist schon dabei.",
 "nombre": "Name (zum Beispiel Ana)", "agregar": "Hinzufügen", "quitar": "{n} entfernen",
 "pareja1": "Als Paar kommt eine Person dazu.",
 "repartoT": "Dieser Monat, pro Person", "repartoD": "Was auf jeden Namen herein- und hinausging. «Gemeinsam» markierte Posten sind geteilt.",
 "entro": "Rein", "salio": "Raus", "sinMovs": "Diesen Monat noch keine Einträge.",
 "nota": "Deine Finanzgesundheit, die Diagnose und der Bericht werden aus der Summe aller berechnet.",
 "resumen": ["Nur ich", "Als Paar: {n}", "Als Familie: {n}"],
 "informe": ["", "Konten als Paar: {n}. Die Kennzahlen werden aus der Summe beider berechnet.", "Familienkonten: {n}. Die Kennzahlen werden aus der Summe aller berechnet."],
 "pares": [["Gesunder Haushalt", "Gesunde Finanzen"], ["gesunder Haushalt", "gesunde Finanzen"], ["dein Haushalt hat noch Spielraum", "deine Finanzen haben noch Spielraum"]],
}
L["it"] = {
 "t": "Di chi sono queste finanze?", "d": "Tieni i conti da solo, in coppia o in famiglia.",
 "modos": ["Solo io", "In coppia", "In famiglia"],
 "modosD": ["I tuoi conti personali.", "Una persona annota per entrambi e segna di chi è ogni entrata o spesa.", "Una persona annota per tutti: la coppia, i figli e chi contribuisce o spende in casa."],
 "yo": "Io", "hogar": "Di tutti", "quien": "Di chi?",
 "miembrosT": "Chi c'è in questi conti", "miembrosD": "Scrivi il nome di ogni persona. Tu ci sei già.",
 "nombre": "Nome (per esempio, Ana)", "agregar": "Aggiungi", "quitar": "Togli {n}",
 "pareja1": "In coppia si aggiunge una persona.",
 "repartoT": "Questo mese, per persona", "repartoD": "Ciò che è entrato e uscito a nome di ciascuno. Ciò che è segnato «Di tutti» è condiviso.",
 "entro": "Entrato", "salio": "Uscito", "sinMovs": "Ancora nessun movimento questo mese.",
 "nota": "La tua salute finanziaria, la diagnosi e il rapporto si calcolano sul totale di tutti.",
 "resumen": ["Solo io", "In coppia: {n}", "In famiglia: {n}"],
 "informe": ["", "Conti di coppia: {n}. Gli indicatori si calcolano sul totale dei due.", "Conti di famiglia: {n}. Gli indicatori si calcolano sul totale di tutti."],
 "pares": [["Famiglia in salute", "Finanze in salute"], ["famiglia in salute", "finanze in salute"], ["la tua famiglia ha ancora margine", "le tue finanze hanno ancora margine"]],
}
L["zh"] = {
 "t": "这是谁的财务？", "d": "可以只记自己的，也可以和伴侣或全家一起记。",
 "modos": ["只有我", "两人", "全家"],
 "modosD": ["你个人的账目。", "由一人替两人记账，并标明每笔收入或支出属于谁。", "由一人替全家记账：伴侣、孩子以及在家里出钱或花钱的人。"],
 "yo": "我", "hogar": "共同", "quien": "属于谁？",
 "miembrosT": "这些账目里有谁", "miembrosD": "写下每个人的名字。你已经在里面了。",
 "nombre": "名字（例如：安娜）", "agregar": "添加", "quitar": "移除 {n}",
 "pareja1": "两人模式再加一个人。",
 "repartoT": "本月，按人", "repartoD": "每个人名下的收入和支出。标为「共同」的是共享的。",
 "entro": "收入", "salio": "支出", "sinMovs": "本月还没有记录。",
 "nota": "你的财务健康、诊断和报告都按所有人的总额计算。",
 "resumen": ["只有我", "两人：{n}", "全家：{n}"],
 "informe": ["", "两人账目：{n}。指标按两人的总额计算。", "家庭账目：{n}。指标按所有人的总额计算。"],
 "pares": [["家庭健康", "财务健康"], ["你的家庭仍有余地", "你的财务仍有余地"]],
}
L["ja"] = {
 "t": "誰のお金ですか？", "d": "一人で、二人で、または家族で家計をつけられます。",
 "modos": ["自分だけ", "二人で", "家族で"],
 "modosD": ["あなた個人の家計です。", "一人が二人分を記録し、収入や支出がそれぞれ誰のものかを選びます。", "一人が全員分を記録します：パートナー、子ども、家でお金を出したり使ったりする人。"],
 "yo": "自分", "hogar": "共通", "quien": "誰の？",
 "miembrosT": "この家計に入っている人", "miembrosD": "一人ずつ名前を書いてください。あなたはもう入っています。",
 "nombre": "名前（例：アナ）", "agregar": "追加", "quitar": "{n} を外す",
 "pareja1": "二人の場合はもう一人を加えます。",
 "repartoT": "今月の人別", "repartoD": "それぞれの名前で入ったお金と出たお金。「共通」は共有です。",
 "entro": "入", "salio": "出", "sinMovs": "今月はまだ記録がありません。",
 "nota": "家計の健康、診断、レポートは全員の合計で計算されます。",
 "resumen": ["自分だけ", "二人で：{n}", "家族で：{n}"],
 "informe": ["", "二人の家計：{n}。指標は二人の合計で計算します。", "家族の家計：{n}。指標は全員の合計で計算します。"],
 "pares": [["健全な家計", "健全な財務"]],
}
L["ko"] = {
 "t": "누구의 재정인가요?", "d": "혼자, 둘이서, 또는 가족이 함께 가계부를 쓸 수 있어요.",
 "modos": ["나만", "둘이서", "가족"],
 "modosD": ["나의 개인 가계부예요.", "한 사람이 둘의 것을 기록하고 각 수입과 지출이 누구 것인지 표시해요.", "한 사람이 모두의 것을 기록해요: 배우자, 자녀, 집에서 돈을 보태거나 쓰는 사람."],
 "yo": "나", "hogar": "공동", "quien": "누구 것?",
 "miembrosT": "이 가계부에 있는 사람", "miembrosD": "한 사람씩 이름을 쓰세요. 당신은 이미 들어 있어요.",
 "nombre": "이름 (예: 아나)", "agregar": "추가", "quitar": "{n} 빼기",
 "pareja1": "둘이서는 한 사람을 더해요.",
 "repartoT": "이번 달, 사람별", "repartoD": "각자 이름으로 들어오고 나간 돈. «공동»으로 표시한 것은 함께 쓰는 돈이에요.",
 "entro": "들어옴", "salio": "나감", "sinMovs": "이번 달 기록이 아직 없어요.",
 "nota": "재정 건강, 진단, 보고서는 모두의 합계로 계산해요.",
 "resumen": ["나만", "둘이서: {n}", "가족: {n}"],
 "informe": ["", "둘의 가계부: {n}. 지표는 두 사람의 합계로 계산해요.", "가족 가계부: {n}. 지표는 모두의 합계로 계산해요."],
 "pares": [["건강한 가계", "건강한 재정"]],
}
L["ar"] = {
 "t": "لمن هذه الأموال؟", "d": "سجّل حساباتك وحدك أو مع شريكك أو مع العائلة.",
 "modos": ["أنا فقط", "مع الشريك", "مع العائلة"],
 "modosD": ["حساباتك الشخصية.", "يسجّل شخص واحد عن الاثنين ويحدد لمن كل دخل أو مصروف.", "يسجّل شخص واحد عن الجميع: الشريك والأبناء ومن يساهم أو ينفق في البيت."],
 "yo": "أنا", "hogar": "للجميع", "quien": "لمن؟",
 "miembrosT": "من في هذه الحسابات", "miembrosD": "اكتب اسم كل شخص. أنت موجود بالفعل.",
 "nombre": "الاسم (مثلًا: آنا)", "agregar": "إضافة", "quitar": "إزالة {n}",
 "pareja1": "مع الشريك يُضاف شخص واحد.",
 "repartoT": "هذا الشهر، لكل شخص", "repartoD": "ما دخل وخرج باسم كل واحد. ما عُلّم «للجميع» مشترك.",
 "entro": "دخل", "salio": "خرج", "sinMovs": "لا توجد حركات هذا الشهر بعد.",
 "nota": "صحتك المالية والتشخيص والتقرير تُحسب على مجموع الجميع.",
 "resumen": ["أنا فقط", "مع الشريك: {n}", "مع العائلة: {n}"],
 "informe": ["", "حسابات الشريكين: {n}. تُحسب المؤشرات على مجموع الاثنين.", "حسابات العائلة: {n}. تُحسب المؤشرات على مجموع الجميع."],
 "pares": [["أسرة سليمة", "مالية سليمة"], ["أسرتك ما زال لديها هامش", "ما زال لديك هامش"]],
}
L["hi"] = {
 "t": "ये किसके पैसे हैं?", "d": "अपना हिसाब अकेले, जोड़े में या परिवार के साथ रखें।",
 "modos": ["सिर्फ़ मैं", "जोड़े में", "परिवार में"],
 "modosD": ["आपका निजी हिसाब।", "एक व्यक्ति दोनों का हिसाब लिखता है और बताता है कि हर आय या ख़र्च किसका है।", "एक व्यक्ति सबका हिसाब लिखता है: साथी, बच्चे और जो भी घर में पैसा देता या ख़र्च करता है।"],
 "yo": "मैं", "hogar": "सबका", "quien": "किसका?",
 "miembrosT": "इस हिसाब में कौन है", "miembrosD": "हर व्यक्ति का नाम लिखें। आप पहले से शामिल हैं।",
 "nombre": "नाम (जैसे, आना)", "agregar": "जोड़ें", "quitar": "{n} को हटाएँ",
 "pareja1": "जोड़े में एक और व्यक्ति जुड़ता है।",
 "repartoT": "इस महीने, हर व्यक्ति का", "repartoD": "हर नाम पर जो आया और गया। «सबका» चिह्नित साझा है।",
 "entro": "आया", "salio": "गया", "sinMovs": "इस महीने अभी कोई प्रविष्टि नहीं।",
 "nota": "आपका वित्तीय स्वास्थ्य, निदान और रिपोर्ट सबके कुल पर गिने जाते हैं।",
 "resumen": ["सिर्फ़ मैं", "जोड़े में: {n}", "परिवार में: {n}"],
 "informe": ["", "जोड़े का हिसाब: {n}। संकेतक दोनों के कुल पर गिने जाते हैं।", "परिवार का हिसाब: {n}। संकेतक सबके कुल पर गिने जाते हैं।"],
 "pares": [["स्वस्थ परिवार", "स्वस्थ वित्त"], ["आपके परिवार के पास", "आपके पास"]],
}
L["ru"] = {
 "t": "Чьи это финансы?", "d": "Ведите учёт одни, вдвоём или всей семьёй.",
 "modos": ["Только я", "Вдвоём", "Всей семьёй"],
 "modosD": ["Ваши личные финансы.", "Один человек записывает за двоих и отмечает, чей каждый доход или расход.", "Один человек записывает за всех: партнёр, дети и все, кто вносит или тратит в доме."],
 "yo": "Я", "hogar": "Общее", "quien": "Чьё?",
 "miembrosT": "Кто в этом учёте", "miembrosD": "Впишите имя каждого. Вы уже здесь.",
 "nombre": "Имя (например, Ана)", "agregar": "Добавить", "quitar": "Убрать {n}",
 "pareja1": "Вдвоём добавляется ещё один человек.",
 "repartoT": "Этот месяц, по людям", "repartoD": "Что пришло и ушло на имя каждого. Отмеченное «Общее» — совместное.",
 "entro": "Пришло", "salio": "Ушло", "sinMovs": "В этом месяце пока нет записей.",
 "nota": "Финансовое здоровье, диагноз и отчёт считаются по общей сумме всех.",
 "resumen": ["Только я", "Вдвоём: {n}", "Всей семьёй: {n}"],
 "informe": ["", "Финансы пары: {n}. Показатели считаются по сумме двоих.", "Семейные финансы: {n}. Показатели считаются по сумме всех."],
 "pares": [["Здоровый бюджет", "Здоровые финансы"], ["здоровый бюджет", "здоровые финансы"], ["у вашей семьи ещё есть запас", "у вас ещё есть запас"]],
}

def actuales(k):
    """Los textos de las bandas en ese idioma, donde deben aparecer las frases de hogar."""
    p = os.path.join(A, "res", "values" if k == "es" else f"values-{k}", "strings.xml")
    x = open(p, encoding="utf-8").read()
    t = [re.search(rf'<string name="{n}">(.*?)</string>', x).group(1) for n in ("cu_nivel_excelente", "cu_isf_escala", "cu_nivel_moderada_d")]
    t.append(json.load(open(os.path.join(A, "assets", "informe", k + ".json"), encoding="utf-8"))["mt"]["isfLibF"])
    return " ".join(t)

if __name__ == "__main__":
    os.makedirs(R, exist_ok=True)
    base = L["es"]
    for k, d in L.items():
        assert set(base) == set(d), (k, set(base) ^ set(d))
        assert len(d["modos"]) == 3 and len(d["modosD"]) == 3 and len(d["resumen"]) == 3 and len(d["informe"]) == 3, k
        todo = actuales(k)
        for h, p in d["pares"]: assert h in todo, (k, h)
        with open(os.path.join(R, k + ".json"), "w", encoding="utf-8") as f: json.dump(d, f, ensure_ascii=False, indent=0)
        if k == "es":
            with open(W, "w", encoding="utf-8") as f: f.write("/* Generado por tools/ambito_textos.py: no editar a mano. */\nwindow.AMBITO = " + json.dumps(d, ensure_ascii=False) + ";\n")
        p = os.path.join(A, "res", "values" if k == "es" else f"values-{k}", "strings.xml")
        x = open(p, encoding="utf-8").read(); v = d["t"].replace("'", "\\'").replace("?", "\\?")
        linea = f'    <string name="amb_titulo">{v}</string>'
        x = re.sub(r'    <string name="amb_titulo">.*?</string>', lambda _: linea, x) if 'name="amb_titulo"' in x else x.replace("</resources>", linea + "\n</resources>", 1)
        open(p, "w", encoding="utf-8").write(x)
    print("ambito:", len(L), "idiomas")
