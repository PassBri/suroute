"""Textos de los momentos de la ruta (moneda al bolsillo y sello de lacre) para Android e iPhone en 12 idiomas.
Uso: python3 tools/momentos_textos.py && python3 tools/ios_textos.py"""
import os, re, importlib.util
spec = importlib.util.spec_from_file_location("bt", os.path.join(os.path.dirname(__file__), "biblioteca_textos.py"))
bt = importlib.util.module_from_spec(spec); spec.loader.exec_module(bt)
CLAVES = ["mo_moneda_t", "mo_moneda_s", "mo_sello_t", "mo_sello_s", "mo_cumbre_t"]
T = {
 "es": ["Te pagaste primero", "%1$s a tu bolsillo", "Día completo", "Un paso más hacia tu cumbre", "¡Cumbre!"],
 "en": ["You paid yourself first", "%1$s into your pocket", "Day complete", "One more step toward your summit", "Summit!"],
 "pt": ["Você se pagou primeiro", "%1$s no seu bolso", "Dia completo", "Mais um passo rumo ao seu cume", "Cume!"],
 "fr": ["Vous vous êtes payé en premier", "%1$s dans votre poche", "Journée complète", "Un pas de plus vers votre sommet", "Sommet !"],
 "de": ["Du hast dich zuerst bezahlt", "%1$s in deine Tasche", "Tag geschafft", "Ein Schritt näher an deinem Gipfel", "Gipfel!"],
 "it": ["Ti sei pagato per primo", "%1$s nella tua tasca", "Giornata completa", "Un passo in più verso la tua vetta", "Vetta!"],
 "zh": ["你先付给了自己", "%1$s 放进你的口袋", "今天完成了", "离你的巅峰又近了一步", "登顶！"],
 "ja": ["まず自分に払いました", "%1$s をポケットへ", "今日を達成", "頂上へまた一歩", "登頂！"],
 "ko": ["나에게 먼저 지불했어요", "%1$s 주머니로", "오늘 완료", "정상에 한 걸음 더", "정상!"],
 "ar": ["دفعت لنفسك أولاً", "%1$s إلى جيبك", "يوم مكتمل", "خطوة أخرى نحو قمّتك", "القمّة!"],
 "hi": ["आपने पहले खुद को भुगतान किया", "%1$s आपकी जेब में", "दिन पूरा", "आपकी चोटी की ओर एक और कदम", "चोटी!"],
 "ru": ["Вы заплатили себе первым", "%1$s в ваш карман", "День выполнен", "Ещё шаг к вашей вершине", "Вершина!"],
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
    print("momentos:", len(T), "idiomas")
