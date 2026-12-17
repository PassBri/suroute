"""Textos de la meta en tarjetas (la meta, sub-metas con su plan, seguimiento y meses) en 12 idiomas.
Uso: python3 tools/meta_tarjetas_textos.py && python3 tools/ios_textos.py"""
import os, re, importlib.util
spec = importlib.util.spec_from_file_location("bt", os.path.join(os.path.dirname(__file__), "biblioteca_textos.py"))
bt = importlib.util.module_from_spec(spec); spec.loader.exec_module(bt)
CLAVES = ["mc_la_meta", "mc_mas_datos", "mc_menos_datos", "mc_indicador", "mc_evidencia", "mc_meses", "mc_meses_vacio", "mc_mes_dias", "plan_corto"]
T = {
 "es": ["La meta", "Más datos: propósito, estado, prioridad y decisión", "Menos datos", "Indicador", "Evidencia observable", "Meses", "Aún no la trabajas en ningún mes. Elígela en el mes desde Mi ruta.", "%1$d de %2$d días", "Plan"],
 "en": ["The goal", "More: purpose, status, priority and decision", "Less", "Indicator", "Observable evidence", "Months", "You haven't worked on it in any month yet. Pick it in the month from My route.", "%1$d of %2$d days", "Plan"],
 "pt": ["A meta", "Mais dados: propósito, estado, prioridade e decisão", "Menos dados", "Indicador", "Evidência observável", "Meses", "Você ainda não a trabalha em nenhum mês. Escolha-a no mês em Minha rota.", "%1$d de %2$d dias", "Plano"],
 "fr": ["L'objectif", "Plus : raison d'être, état, priorité et décision", "Moins", "Indicateur", "Preuve observable", "Mois", "Vous ne l'avez encore travaillé dans aucun mois. Choisissez-le dans le mois depuis Ma route.", "%1$d sur %2$d jours", "Plan"],
 "de": ["Das Ziel", "Mehr: Sinn, Status, Priorität und Entscheidung", "Weniger", "Indikator", "Beobachtbarer Nachweis", "Monate", "Du arbeitest noch in keinem Monat daran. Wähle es im Monat unter Meine Route.", "%1$d von %2$d Tagen", "Plan"],
 "it": ["L'obiettivo", "Altro: scopo, stato, priorità e decisione", "Meno", "Indicatore", "Evidenza osservabile", "Mesi", "Non ci lavori ancora in nessun mese. Sceglilo nel mese da Il mio percorso.", "%1$d di %2$d giorni", "Piano"],
 "zh": ["目标", "更多：使命、状态、优先级和决定", "收起", "指标", "可观察的证据", "月份", "你还没有在任何月份推进它。请在「我的路线」的月份中选择它。", "%2$d 天中的 %1$d 天", "计划"],
 "ja": ["目標", "詳細：目的・状態・優先度・判断", "閉じる", "指標", "観察できる証拠", "月", "まだどの月でも取り組んでいません。「マイルート」の月で選んでください。", "%2$d 日中 %1$d 日", "計画"],
 "ko": ["목표", "더 보기: 목적, 상태, 우선순위, 결정", "접기", "지표", "관찰 가능한 증거", "월", "아직 어느 달에도 진행하지 않았습니다. 내 경로의 달에서 선택하세요.", "%2$d일 중 %1$d일", "계획"],
 "ar": ["الهدف", "المزيد: الغاية والحالة والأولوية والقرار", "أقل", "المؤشر", "دليل ملموس", "الأشهر", "لم تعمل عليه في أي شهر بعد. اختره في الشهر من مساري.", "%1$d من %2$d يومًا", "الخطة"],
 "hi": ["लक्ष्य", "और: उद्देश्य, स्थिति, प्राथमिकता और निर्णय", "कम", "संकेतक", "दिखाई देने वाला प्रमाण", "महीने", "आपने अभी किसी महीने में इस पर काम नहीं किया है। मेरा मार्ग में महीने में इसे चुनें।", "%2$d में से %1$d दिन", "योजना"],
 "ru": ["Цель", "Ещё: предназначение, статус, приоритет и решение", "Свернуть", "Показатель", "Наблюдаемое подтверждение", "Месяцы", "Вы ещё не работали над ней ни в одном месяце. Выберите её в месяце в разделе «Мой путь».", "%1$d из %2$d дней", "План"],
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
    print("meta en tarjetas:", len(T), "idiomas")
