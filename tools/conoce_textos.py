#!/usr/bin/env python3
"""La frase de SuRoute y el acceso a «Conoce SuRoute» en los 12 idiomas (res/values*/strings.xml).
Uso: python3 tools/conoce_textos.py && python3 tools/ios_textos.py"""
import os, re
RES = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res")
K = ["marca_frase", "conoce_primera", "conoce_txt", "conoce_boton"]
T = {
"es": ["Planea tu vida y cúmplela, un paso cada día.", "¿Primera vez en SuRoute?", "Mira cómo funciona el método en un minuto.", "Conoce SuRoute"],
"en": ["Plan your life and live it out, one step a day.", "New to SuRoute?", "See how the method works in one minute.", "Discover SuRoute"],
"pt": ["Planeje sua vida e cumpra-a, um passo por dia.", "Primeira vez no SuRoute?", "Veja como o método funciona em um minuto.", "Conheça o SuRoute"],
"fr": ["Planifie ta vie et accomplis-la, un pas chaque jour.", "Première fois sur SuRoute ?", "Découvre comment fonctionne la méthode en une minute.", "Découvrir SuRoute"],
"de": ["Plane dein Leben und setze es um, Schritt für Schritt, jeden Tag.", "Neu bei SuRoute?", "Sieh in einer Minute, wie die Methode funktioniert.", "SuRoute entdecken"],
"it": ["Pianifica la tua vita e realizzala, un passo al giorno.", "Prima volta su SuRoute?", "Scopri in un minuto come funziona il metodo.", "Scopri SuRoute"],
"zh": ["规划你的人生，并每天一步把它实现。", "第一次使用 SuRoute？", "一分钟了解这套方法如何运作。", "了解 SuRoute"],
"ja": ["人生を計画し、毎日一歩ずつ実現しよう。", "SuRoute は初めてですか？", "1分でメソッドの仕組みがわかります。", "SuRoute を知る"],
"ko": ["삶을 계획하고, 하루 한 걸음씩 이뤄 가세요.", "SuRoute가 처음인가요?", "1분 만에 이 방법이 어떻게 작동하는지 보세요.", "SuRoute 알아보기"],
"ar": ["خطِّط لحياتك وحقِّقها، خطوة كل يوم.", "أول مرة في SuRoute؟", "شاهد كيف تعمل الطريقة في دقيقة واحدة.", "تعرّف على SuRoute"],
"hi": ["अपने जीवन की योजना बनाएँ और उसे पूरा करें, हर दिन एक कदम।", "SuRoute पर पहली बार?", "एक मिनट में देखें कि यह तरीका कैसे काम करता है।", "SuRoute को जानें"],
"ru": ["Спланируйте жизнь и воплотите её — шаг за шагом, каждый день.", "Впервые в SuRoute?", "За минуту узнайте, как работает метод.", "Узнать о SuRoute"],
}
def esc(t): return t.replace("&", "&amp;").replace("<", "&lt;").replace("'", "\\'").replace('"', '\\"').replace("?", "\\?") if False else t.replace("&", "&amp;").replace("<", "&lt;").replace("'", "\\'").replace('"', '\\"')
for lang, vals in T.items():
    p = os.path.join(RES, "values" if lang == "es" else f"values-{lang}", "strings.xml")
    x = open(p, encoding="utf-8").read()
    for k, v in zip(K, vals):
        linea = f'    <string name="{k}">{esc(v)}</string>'
        if f'name="{k}"' in x: x = re.sub(rf'    <string name="{k}">.*?</string>', lambda _: linea, x)
        else: x = x.replace("</resources>", linea + "\n</resources>", 1)
    open(p, "w", encoding="utf-8").write(x)
print("ok")
