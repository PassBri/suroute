#!/usr/bin/env python3
"""Plan de acción interactivo (12 idiomas). Cada línea: clave|es|en|pt|fr|de|it|zh|ja|ko|ar|hi|ru
Uso: python3 tools/plan_textos.py && python3 tools/ios_textos.py"""
import os, re
RAIZ = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main")
IDIOMAS = ["es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru"]
T = r"""
plan_pasos_de|%1$d de %2$d pasos|%1$d of %2$d steps|%1$d de %2$d passos|%1$d étapes sur %2$d|%1$d von %2$d Schritten|%1$d di %2$d passi|%2$d 步中完成 %1$d 步|%2$d ステップ中 %1$d|%2$d단계 중 %1$d|%1$d من %2$d خطوات|%2$d में से %1$d कदम|%1$d из %2$d шагов
plan_hechos|%1$d de %2$d pasos hechos|%1$d of %2$d steps done|%1$d de %2$d passos feitos|%1$d étapes faites sur %2$d|%1$d von %2$d Schritten erledigt|%1$d di %2$d passi fatti|已完成 %1$d/%2$d 步|%2$d 中 %1$d ステップ完了|%2$d단계 중 %1$d 완료|أنجزت %1$d من %2$d خطوات|%2$d में से %1$d कदम पूरे|Сделано %1$d из %2$d шагов
plan_hecha|¡Hecha! Todos los pasos listos|Done! All steps complete|Feita! Todos os passos prontos|Faite ! Toutes les étapes terminées|Erledigt! Alle Schritte fertig|Fatta! Tutti i passi completati|完成！所有步骤都已完成|完了！すべてのステップが終わりました|완료! 모든 단계를 마쳤어요|أُنجزت! كل الخطوات جاهزة|हो गया! सारे कदम पूरे|Готово! Все шаги выполнены
plan_comprometo|Me comprometo|I commit|Eu me comprometo|Je m'engage|Ich verpflichte mich|Mi impegno|我承诺|約束する|약속할게요|ألتزم|मैं वादा करता हूँ|Я обязуюсь
plan_quitar_comp|Quitar mi compromiso|Remove my commitment|Remover meu compromisso|Retirer mon engagement|Meine Verpflichtung entfernen|Togli il mio impegno|取消我的承诺|約束を取り消す|약속 취소|إلغاء التزامي|मेरा वादा हटाएँ|Убрать обязательство
plan_comp_ok|Te comprometiste el %1$s|You committed on %1$s|Você se comprometeu em %1$s|Tu t'es engagé le %1$s|Verpflichtet am %1$s|Ti sei impegnato il %1$s|你在 %1$s 作出承诺|%1$s に約束しました|%1$s에 약속했어요|التزمت في %1$s|आपने %1$s को वादा किया|Обязательство с %1$s
plan_ayuda|Marca cada paso cuando lo hagas: tu avance se guarda y sale en el informe. Con «Me comprometo» aceptas el compromiso, y el otro botón te lleva a la herramienta para hacerlo.|Check off each step as you do it: your progress is saved and shows in the report. «I commit» accepts the commitment, and the other button takes you to the tool to do it.|Marque cada passo ao fazê-lo: seu avanço é salvo e aparece no relatório. Com «Eu me comprometo» você aceita o compromisso, e o outro botão leva à ferramenta.|Coche chaque étape quand tu la fais : ton avancée est enregistrée et figure dans le rapport. «Je m'engage» accepte l'engagement, et l'autre bouton t'amène à l'outil.|Hake jeden Schritt ab, wenn du ihn machst: Dein Fortschritt wird gespeichert und erscheint im Bericht. Mit «Ich verpflichte mich» nimmst du die Verpflichtung an; der andere Knopf führt zum Werkzeug.|Spunta ogni passo quando lo fai: il tuo avanzamento si salva ed esce nel report. Con «Mi impegno» accetti l'impegno, e l'altro pulsante ti porta allo strumento.|每完成一步就勾选：进度会保存并出现在报告中。点“我承诺”接受承诺，另一个按钮带你去相应工具。|やったステップにチェックを入れると、進み具合が保存されレポートに出ます。「約束する」で約束を受け入れ、もう一つのボタンでツールへ移動します。|단계를 할 때마다 체크하세요. 진행 상황이 저장되고 보고서에 나와요. «약속할게요»로 약속을 받아들이고, 다른 버튼은 도구로 데려가요.|علّم كل خطوة عندما تنجزها: يُحفظ تقدمك ويظهر في التقرير. بزر «ألتزم» تقبل الالتزام، والزر الآخر يأخذك إلى الأداة.|हर कदम करते ही उस पर निशान लगाएँ: आपकी प्रगति सहेजी जाती है और रिपोर्ट में आती है। «मैं वादा करता हूँ» से वादा स्वीकार करें, दूसरा बटन आपको टूल तक ले जाता है।|Отмечайте каждый шаг, когда его сделаете: прогресс сохраняется и попадает в отчёт. «Я обязуюсь» — принять обязательство, другая кнопка ведёт к нужному инструменту.
plan_ir_topes|Programar mis topes|Set my limits|Programar meus limites|Programmer mes plafonds|Meine Grenzen festlegen|Imposta i miei tetti|设定我的上限|上限を設定する|한도 정하기|ضبط حدودي|मेरी सीमाएँ तय करें|Задать лимиты
plan_ir_metas|Ir a mis metas|Go to my goals|Ir às minhas metas|Aller à mes objectifs|Zu meinen Zielen|Vai ai miei obiettivi|前往我的目标|目標へ|내 목표로|إلى أهدافي|मेरे लक्ष्य|К моим целям
plan_ir_deudas|Ir a Salir de deudas|Go to Get out of debt|Ir a Sair das dívidas|Aller à Sortir des dettes|Zu Raus aus den Schulden|Vai a Uscire dai debiti|前往“摆脱债务”|借金から抜け出すへ|빚 탈출로|إلى الخروج من الديون|कर्ज़ से निकलें पर जाएँ|К выходу из долгов
plan_hecho_toast|Paso hecho. ¡Un paso más hacia la cumbre!|Step done. One more step toward the summit!|Passo feito. Mais um passo rumo ao cume!|Étape faite. Un pas de plus vers le sommet !|Schritt erledigt. Ein Schritt näher am Gipfel!|Passo fatto. Un passo in più verso la vetta!|完成一步，离山顶又近一步！|ステップ完了。頂上へまた一歩！|한 단계 완료. 정상에 한 걸음 더!|أُنجزت خطوة. خطوة أخرى نحو القمة!|कदम पूरा। शिखर की ओर एक कदम और!|Шаг сделан. Ещё ближе к вершине!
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
