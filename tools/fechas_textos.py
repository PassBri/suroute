"""Textos de las fechas de inicio y fin (cumbre, meta del año y sub-metas) en 12 idiomas.
Uso: python3 tools/fechas_textos.py && python3 tools/ios_textos.py"""
import os, re, importlib.util
spec = importlib.util.spec_from_file_location("bt", os.path.join(os.path.dirname(__file__), "biblioteca_textos.py"))
bt = importlib.util.module_from_spec(spec); spec.loader.exec_module(bt)
CLAVES = ["fechas_inicio_fin", "fechas_quitar", "fechas_de"]
T = {
 "es": ["Inicio y fin", "Quitar fechas", "Fechas de: %1$s"],
 "en": ["Start and end", "Remove dates", "Dates for: %1$s"],
 "pt": ["Início e fim", "Remover datas", "Datas de: %1$s"],
 "fr": ["Début et fin", "Retirer les dates", "Dates de : %1$s"],
 "de": ["Beginn und Ende", "Daten entfernen", "Daten für: %1$s"],
 "it": ["Inizio e fine", "Rimuovi le date", "Date di: %1$s"],
 "zh": ["开始和结束", "清除日期", "日期：%1$s"],
 "ja": ["開始と終了", "日付を削除", "日付：%1$s"],
 "ko": ["시작과 끝", "날짜 지우기", "날짜: %1$s"],
 "ar": ["البداية والنهاية", "إزالة التواريخ", "تواريخ: %1$s"],
 "hi": ["शुरुआत और अंत", "तारीखें हटाएँ", "तारीखें: %1$s"],
 "ru": ["Начало и конец", "Убрать даты", "Даты: %1$s"],
}
if __name__ == "__main__":
    for k, l in T.items():
        assert len(l) == len(CLAVES), k
        p = os.path.join(bt.RES, "values" if k == "es" else f"values-{k}", "strings.xml")
        x = open(p, encoding="utf-8").read()
        for c, v in zip(CLAVES, l):
            linea = f'    <string name="{c}">{bt.esc(v)}</string>'
            if f'name="{c}"' in x: x = re.sub(rf'    <string name="{c}">.*?</string>', lambda _: linea, x)
            else: x = x.replace("</resources>", linea + "\n</resources>", 1)
        open(p, "w", encoding="utf-8").write(x)
    print("fechas:", len(T), "idiomas")
