"""Textos de los widgets «Mi Brújula» y «Ascenso financiero» en 12 idiomas.
Uso: python3 tools/widgets_textos.py && python3 tools/ios_textos.py"""
import os, re, importlib.util
spec = importlib.util.spec_from_file_location("bt", os.path.join(os.path.dirname(__file__), "biblioteca_textos.py"))
bt = importlib.util.module_from_spec(spec); spec.loader.exec_module(bt)
CLAVES = ["widget_br_nombre", "widget_br_desc", "widget_br_vacia", "widget_br_ganada", "widget_br_hoy", "widget_br_sumar",
          "widget_anterior", "widget_siguiente",
          "widget_fin_nombre", "widget_fin_desc", "widget_fin_libre", "widget_fin_ver", "widget_fin_ocultar", "widget_fin_protegido", "widget_fin_anotar"]
T = {
 "es": ["Mi Brújula", "Tus metas y sub-metas: suma la jornada de hoy con un toque", "Escribe tus sub-metas en la Brújula para verlas aquí", "ganada", "hoy", "Sumar la jornada de hoy", "Meta anterior", "Meta siguiente",
        "Ascenso financiero", "Lo del mes en ingresos, gastos, ahorro, inversión y Dar; anota con un toque", "Libre del mes", "Ver", "Ocultar", "Tus finanzas tienen PIN: las cifras se ven en la app", "Anotar"],
 "en": ["My Compass", "Your goals and sub-goals: add today's session with one tap", "Write your sub-goals in the Compass to see them here", "won", "today", "Add today's session", "Previous goal", "Next goal",
        "Financial ascent", "This month's income, spending, savings, investing and giving; log with one tap", "Left this month", "Show", "Hide", "Your finances have a PIN: amounts show in the app", "Log"],
 "pt": ["Minha Bússola", "Suas metas e submetas: some a jornada de hoje com um toque", "Escreva suas submetas na Bússola para vê-las aqui", "conquistada", "hoje", "Somar a jornada de hoje", "Meta anterior", "Próxima meta",
        "Ascensão financeira", "O mês em receitas, gastos, poupança, investimento e Doar; anote com um toque", "Livre no mês", "Ver", "Ocultar", "Suas finanças têm PIN: os valores aparecem no app", "Anotar"],
 "fr": ["Ma Boussole", "Vos objectifs et sous-objectifs : ajoutez la journée d'aujourd'hui d'un toucher", "Écrivez vos sous-objectifs dans la Boussole pour les voir ici", "atteint", "aujourd'hui", "Ajouter la journée d'aujourd'hui", "Objectif précédent", "Objectif suivant",
        "Ascension financière", "Le mois en revenus, dépenses, épargne, investissement et dons ; notez d'un toucher", "Reste du mois", "Voir", "Masquer", "Vos finances ont un code : les montants s'affichent dans l'app", "Noter"],
 "de": ["Mein Kompass", "Deine Ziele und Teilziele: den heutigen Tag mit einem Tipp eintragen", "Schreibe deine Teilziele in den Kompass, um sie hier zu sehen", "erreicht", "heute", "Heutigen Tag eintragen", "Vorheriges Ziel", "Nächstes Ziel",
        "Finanzaufstieg", "Der Monat in Einnahmen, Ausgaben, Sparen, Investieren und Geben; mit einem Tipp eintragen", "Frei im Monat", "Zeigen", "Verbergen", "Deine Finanzen haben eine PIN: Beträge siehst du in der App", "Eintragen"],
 "it": ["La mia Bussola", "I tuoi obiettivi e sotto-obiettivi: aggiungi la giornata di oggi con un tocco", "Scrivi i sotto-obiettivi nella Bussola per vederli qui", "raggiunto", "oggi", "Aggiungi la giornata di oggi", "Obiettivo precedente", "Obiettivo successivo",
        "Ascesa finanziaria", "Il mese in entrate, spese, risparmio, investimento e Dare; annota con un tocco", "Libero nel mese", "Mostra", "Nascondi", "Le tue finanze hanno un PIN: gli importi si vedono nell'app", "Annota"],
 "zh": ["我的指南针", "你的目标和子目标：轻点一下记录今天的进展", "在指南针中写下子目标即可在此看到", "已达成", "今天", "记录今天的进展", "上一个目标", "下一个目标",
        "财务攀登", "本月收入、支出、储蓄、投资和捐赠；轻点即可记录", "本月结余", "显示", "隐藏", "你的财务设有 PIN：金额请在应用中查看", "记录"],
 "ja": ["マイコンパス", "目標とサブ目標：ワンタップで今日の取り組みを記録", "コンパスにサブ目標を書くとここに表示されます", "達成", "今日", "今日の取り組みを記録", "前の目標", "次の目標",
        "ファイナンスの登頂", "今月の収入・支出・貯蓄・投資・寄付。ワンタップで記録", "今月の残り", "表示", "隠す", "家計に PIN があります。金額はアプリで確認できます", "記録"],
 "ko": ["나의 나침반", "목표와 하위 목표: 한 번 탭으로 오늘의 진행을 기록", "나침반에 하위 목표를 쓰면 여기에 보입니다", "달성", "오늘", "오늘의 진행 기록", "이전 목표", "다음 목표",
        "재정 등반", "이번 달 수입, 지출, 저축, 투자, 나눔. 한 번 탭으로 기록", "이번 달 남은 돈", "보기", "숨기기", "재정에 PIN이 있어 금액은 앱에서 볼 수 있습니다", "기록"],
 "ar": ["بوصلتي", "أهدافك وأهدافك الفرعية: سجّل جلسة اليوم بلمسة", "اكتب أهدافك الفرعية في البوصلة لتراها هنا", "تحقق", "اليوم", "سجّل جلسة اليوم", "الهدف السابق", "الهدف التالي",
        "الصعود المالي", "الدخل والمصروف والادخار والاستثمار والعطاء هذا الشهر؛ سجّل بلمسة", "المتبقي هذا الشهر", "إظهار", "إخفاء", "لماليتك رمز PIN: تظهر المبالغ داخل التطبيق", "سجّل"],
 "hi": ["मेरा कंपास", "आपके लक्ष्य और उप-लक्ष्य: एक टैप में आज का प्रयास जोड़ें", "उन्हें यहाँ देखने के लिए कंपास में उप-लक्ष्य लिखें", "पूरा", "आज", "आज का प्रयास जोड़ें", "पिछला लक्ष्य", "अगला लक्ष्य",
        "वित्तीय चढ़ाई", "इस महीने की आय, खर्च, बचत, निवेश और दान; एक टैप में दर्ज करें", "महीने में बचा", "दिखाएँ", "छिपाएँ", "आपके वित्त पर PIN है: राशियाँ ऐप में दिखती हैं", "दर्ज करें"],
 "ru": ["Мой компас", "Ваши цели и подцели: отметьте сегодняшний день одним касанием", "Запишите подцели в Компасе, чтобы видеть их здесь", "достигнута", "сегодня", "Отметить сегодняшний день", "Предыдущая цель", "Следующая цель",
        "Финансовое восхождение", "Доходы, расходы, сбережения, инвестиции и помощь за месяц; записывайте одним касанием", "Свободно в месяце", "Показать", "Скрыть", "У ваших финансов есть PIN: суммы видны в приложении", "Записать"],
}
if __name__ == "__main__":
    for k, l in T.items():
        assert len(l) == len(CLAVES), (k, len(l))
        p = os.path.join(bt.RES, "values" if k == "es" else f"values-{k}", "strings.xml")
        x = open(p, encoding="utf-8").read()
        for c, v in zip(CLAVES, l):
            linea = f'    <string name="{c}">{bt.esc(v)}</string>'
            if f'name="{c}"' in x: x = re.sub(rf'    <string name="{c}">.*?</string>', lambda _: linea, x)
            else: x = x.replace("</resources>", linea + "\n</resources>", 1)
        open(p, "w", encoding="utf-8").write(x)
    print("widgets:", len(T), "idiomas")
