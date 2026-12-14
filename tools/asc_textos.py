#!/usr/bin/env python3
"""Índice de Ascenso (12 idiomas). Cada línea: clave|es|en|pt|fr|de|it|zh|ja|ko|ar|hi|ru
Uso: python3 tools/asc_textos.py && python3 tools/ios_textos.py"""
import os, re
RAIZ = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main")
IDIOMAS = ["es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru"]
T = r"""
asc_nom|Índice de Ascenso|Ascent Index|Índice de Ascensão|Indice d'ascension|Aufstiegsindex|Indice di Ascesa|攀登指数|登頂指数|등정 지수|مؤشر الصعود|आरोहण सूचकांक|Индекс восхождения
asc_barra|%1$d %% del camino a las metas ideales|%1$d%% of the way to the ideal targets|%1$d %% do caminho até as metas ideais|%1$d %% du chemin vers les objectifs idéaux|%1$d %% des Weges zu den Idealzielen|%1$d %% del cammino verso gli obiettivi ideali|距理想目标的 %1$d%%|理想の目標までの %1$d%%|이상적인 목표까지 %1$d%%|%1$d%% من الطريق إلى الأهداف المثالية|आदर्श लक्ष्यों तक %1$d%% रास्ता|%1$d %% пути к идеальным целям
asc_ayuda|Qué tan cerca estás de las metas ideales de tus indicadores. Mide contra lo ideal, no contra tu nivel.|How close you are to the ideal targets of your indicators. It measures against the ideal, not against your level.|Quão perto você está das metas ideais dos seus indicadores. Mede contra o ideal, não contra o seu nível.|À quel point tu es proche des objectifs idéaux de tes indicateurs. Il mesure par rapport à l'idéal, pas à ton niveau.|Wie nah du den Idealzielen deiner Kennzahlen bist. Er misst am Ideal, nicht an deiner Stufe.|Quanto sei vicino agli obiettivi ideali dei tuoi indicatori. Misura rispetto all'ideale, non al tuo livello.|你的各项指标距离理想目标有多近。它以理想为标准，而不是你的等级。|指標が理想の目標にどれだけ近いか。あなたのレベルではなく理想と比べます。|지표가 이상적인 목표에 얼마나 가까운지. 수준이 아니라 이상과 비교해요.|مدى قربك من الأهداف المثالية لمؤشراتك. يقيس مقابل المثالي لا مقابل مستواك.|आपके संकेतक अपने आदर्श लक्ष्यों के कितने करीब हैं। यह स्तर से नहीं, आदर्श से तुलना करता है।|Насколько ваши показатели близки к идеальным целям. Сравнивает с идеалом, а не с вашим уровнем.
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
