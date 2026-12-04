#!/usr/bin/env python3
"""Textos del plan de acción de la Brújula en los 12 idiomas:
- en el informe PDF (grupo «bru» de assets/informe/<idioma>.json, se suman a los que ya hay)
- en la tarjeta del campamento (res/values*/strings.xml: bja_plan_sig, bja_plan_vacio, bja_plan_listo, bja_plan_abrir)
Uso: python3 tools/informe/plan_textos.py"""
import json, os, re

BASE = os.path.join(os.path.dirname(__file__), "..", "..", "app", "src", "main")
K = ["planTit", "planIntro", "planTareas", "planHechas", "planPorHacer", "planDe", "planSig", "planVacio"]
A = ["bja_plan_sig", "bja_plan_vacio", "bja_plan_listo", "bja_plan_abrir"]
T = {
"es": (["Plan de acción", "Lo que voy a hacer, tarea por tarea, para ganar cada campamento. Marque cada tarea al cumplirla; los renglones en blanco son para anotar a mano.",
        "Tareas", "Hechas", "Por hacer", "de {n}", "Siguiente", "Aún sin plan de acción: anote aquí sus primeras tareas."],
       ["Siguiente: %1$s", "Escribir la primera tarea", "Plan completo", "Abrir el plan de acción de %1$s"]),
"en": (["Action plan", "What I will do, task by task, to win each camp. Tick each task when it is done; the blank lines are for writing by hand.",
        "Tasks", "Done", "To do", "of {n}", "Next", "No action plan yet: write your first tasks here."],
       ["Next: %1$s", "Write the first task", "Plan complete", "Open the action plan for %1$s"]),
"pt": (["Plano de ação", "O que vou fazer, tarefa por tarefa, para conquistar cada acampamento. Marque cada tarefa ao cumpri-la; as linhas em branco são para anotar à mão.",
        "Tarefas", "Feitas", "A fazer", "de {n}", "Próxima", "Ainda sem plano de ação: anote aqui suas primeiras tarefas."],
       ["Próxima: %1$s", "Escrever a primeira tarefa", "Plano completo", "Abrir o plano de ação de %1$s"]),
"fr": (["Plan d'action", "Ce que je vais faire, tâche par tâche, pour gagner chaque camp. Cochez chaque tâche une fois accomplie ; les lignes vides servent à écrire à la main.",
        "Tâches", "Faites", "À faire", "sur {n}", "Suivante", "Pas encore de plan d'action : notez ici vos premières tâches."],
       ["Suivante : %1$s", "Écrire la première tâche", "Plan terminé", "Ouvrir le plan d'action de %1$s"]),
"de": (["Aktionsplan", "Was ich Schritt für Schritt tun werde, um jedes Lager zu erreichen. Hake jede Aufgabe ab, wenn sie erledigt ist; die leeren Zeilen sind zum Schreiben von Hand.",
        "Aufgaben", "Erledigt", "Offen", "von {n}", "Als Nächstes", "Noch kein Aktionsplan: Schreibe hier deine ersten Aufgaben auf."],
       ["Als Nächstes: %1$s", "Erste Aufgabe schreiben", "Plan erledigt", "Aktionsplan von %1$s öffnen"]),
"it": (["Piano d'azione", "Ciò che farò, compito per compito, per conquistare ogni campo. Spunta ogni compito quando è fatto; le righe vuote servono per scrivere a mano.",
        "Compiti", "Fatti", "Da fare", "di {n}", "Prossimo", "Ancora nessun piano d'azione: scrivi qui i tuoi primi compiti."],
       ["Prossimo: %1$s", "Scrivi il primo compito", "Piano completato", "Apri il piano d'azione di %1$s"]),
"zh": (["行动计划", "为拿下每个营地，我要逐项完成的事。完成一项就打勾；空白行留给手写补充。",
        "任务", "已完成", "待完成", "共 {n} 项", "下一步", "还没有行动计划：在这里写下最初的任务。"],
       ["下一步：%1$s", "写下第一项任务", "计划已完成", "打开%1$s的行动计划"]),
"ja": (["行動計画", "各キャンプを制覇するために、一つずつ取り組むこと。終えたらチェックを入れましょう。空欄の行は手書き用です。",
        "タスク", "完了", "未完了", "/ {n}", "次", "まだ行動計画がありません。最初のタスクをここに書きましょう。"],
       ["次：%1$s", "最初のタスクを書く", "計画完了", "%1$sの行動計画を開く"]),
"ko": (["실행 계획", "각 캠프를 정복하기 위해 하나씩 해 나갈 일들. 마친 일에는 체크하세요. 빈 줄은 손으로 적는 칸입니다.",
        "할 일", "완료", "남은 일", "/ {n}", "다음", "아직 실행 계획이 없습니다. 첫 할 일을 여기에 적어 보세요."],
       ["다음: %1$s", "첫 할 일 쓰기", "계획 완료", "%1$s 실행 계획 열기"]),
"ar": (["خطة العمل", "ما سأفعله، مهمة بعد مهمة، لبلوغ كل مخيم. ضع علامة على كل مهمة عند إنجازها؛ الأسطر الفارغة للكتابة باليد.",
        "المهام", "المنجزة", "المتبقية", "من {n}", "التالية", "لا توجد خطة عمل بعد: اكتب هنا مهامك الأولى."],
       ["التالية: %1$s", "اكتب المهمة الأولى", "اكتملت الخطة", "افتح خطة عمل %1$s"]),
"hi": (["कार्य योजना", "हर शिविर जीतने के लिए, एक-एक करके मैं क्या करूँगा। हर काम पूरा होने पर उस पर निशान लगाएँ; खाली पंक्तियाँ हाथ से लिखने के लिए हैं।",
        "काम", "पूरे", "बाकी", "{n} में से", "अगला", "अभी कोई कार्य योजना नहीं: अपने पहले काम यहाँ लिखें।"],
       ["अगला: %1$s", "पहला काम लिखें", "योजना पूरी", "%1$s की कार्य योजना खोलें"]),
"ru": (["План действий", "Что я сделаю, шаг за шагом, чтобы покорить каждый лагерь. Отмечайте каждую задачу, когда она выполнена; пустые строки — для записей от руки.",
        "Задачи", "Выполнено", "Осталось", "из {n}", "Следующая", "Плана действий пока нет: запишите здесь первые задачи."],
       ["Следующая: %1$s", "Записать первую задачу", "План выполнен", "Открыть план действий: %1$s"]),
}
CARPETA = {"es": "values", "zh": "values-zh"}
def esc_xml(t): return t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("'", "\\'").replace('"', '\\"')
for lang, (inf, app) in T.items():
    assert len(inf) == len(K) and len(app) == len(A), lang
    for k, v in zip(K, inf): assert re.findall(r"\{\w+\}", v) == re.findall(r"\{\w+\}", T["es"][0][K.index(k)]), (lang, k)
    p = os.path.join(BASE, "assets", "informe", f"{lang}.json")
    j = json.load(open(p, encoding="utf-8")); j["bru"].update(dict(zip(K, inf)))
    json.dump(j, open(p, "w", encoding="utf-8"), ensure_ascii=False, indent=0)
    px = os.path.join(BASE, "res", CARPETA.get(lang, f"values-{lang}"), "strings.xml")
    x = open(px, encoding="utf-8").read()
    for k, v in zip(A, app):
        linea = f'    <string name="{k}">{esc_xml(v)}</string>'
        if f'name="{k}"' in x: x = re.sub(rf'    <string name="{k}">.*?</string>', lambda _: linea, x)
        else: x = x.replace('    <string name="bja_plan">', linea + "\n" + '    <string name="bja_plan">', 1)
    open(px, "w", encoding="utf-8").write(x)
print("ok")
