#!/usr/bin/env python3
"""Arma app/src/main/assets/frases-fin/<idioma>.json: las 365 frases financieras (una por día) con el libro de la
serie Ascenso financiero de donde salen. Fuente: tools/frases_fin/es.txt (libro|frase) y <idioma>.txt (misma línea).
Uso: python3 tools/frases_fin/armar.py"""
import json, os
D = os.path.dirname(os.path.abspath(__file__))
SAL = os.path.join(D, "..", "..", "app", "src", "main", "assets", "frases-fin")
LIBROS = {
 "es": ["Base financiera", "Camino financiero", "Cargas financieras", "Brújula financiera", "Supervivencia financiera", "Cima financiera", "Ascenso financiero"],
 "en": ["Financial Base", "Financial Path", "Financial Burdens", "Financial Compass", "Financial Survival", "Financial Summit", "Financial Ascent"],
 "pt": ["Base financeira", "Caminho financeiro", "Cargas financeiras", "Bússola financeira", "Sobrevivência financeira", "Cume financeiro", "Ascensão financeira"],
 "fr": ["Base financière", "Chemin financier", "Charges financières", "Boussole financière", "Survie financière", "Sommet financier", "Ascension financière"],
 "de": ["Finanzielle Basis", "Finanzieller Weg", "Finanzielle Lasten", "Finanzkompass", "Finanzielles Überleben", "Finanzgipfel", "Finanzieller Aufstieg"],
 "it": ["Base finanziaria", "Cammino finanziario", "Pesi finanziari", "Bussola finanziaria", "Sopravvivenza finanziaria", "Vetta finanziaria", "Ascesa finanziaria"],
 "zh": ["财务根基", "财务之路", "财务负担", "财务罗盘", "财务生存", "财务顶峰", "财务攀登"],
 "ja": ["お金の土台", "お金の道", "お金の重荷", "お金のコンパス", "お金のサバイバル", "お金の頂上", "ファイナンシャル登頂"],
 "ko": ["재정의 토대", "재정의 길", "재정의 짐", "재정 나침반", "재정 생존", "재정의 정상", "재정 등반"],
 "ar": ["الأساس المالي", "الطريق المالي", "الأعباء المالية", "البوصلة المالية", "البقاء المالي", "القمة المالية", "الصعود المالي"],
 "hi": ["वित्तीय नींव", "वित्तीय मार्ग", "वित्तीय बोझ", "वित्तीय कम्पास", "वित्तीय अस्तित्व", "वित्तीय शिखर", "वित्तीय चढ़ाई"],
 "ru": ["Финансовая основа", "Финансовый путь", "Финансовая ноша", "Финансовый компас", "Финансовое выживание", "Финансовая вершина", "Финансовое восхождение"],
}
es = [l.rstrip("\n").split("|", 1) for l in open(os.path.join(D, "es.txt"), encoding="utf-8") if l.strip() and not l.startswith("#")]
assert len(es) == 365, len(es)
libros = [int(n) - 1 for n, _ in es]
os.makedirs(SAL, exist_ok=True)
for lang, nombres in LIBROS.items():
    txt = [t for _, t in es] if lang == "es" else [l.rstrip("\n") for l in open(os.path.join(D, f"{lang}.txt"), encoding="utf-8") if l.strip()]
    assert len(txt) == 365, (lang, len(txt))
    datos = [{"t": t.strip(), "libro": nombres[libros[i]]} for i, t in enumerate(txt)]
    with open(os.path.join(SAL, f"{lang}.json"), "w", encoding="utf-8") as f: json.dump(datos, f, ensure_ascii=False, separators=(",", ":"))
print("ok", len(LIBROS))
