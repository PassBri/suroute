"""Textos del widget «Marcar el día» en 12 idiomas.
Uso: python3 tools/widget_dia_textos.py && python3 tools/ios_textos.py"""
import os, re, importlib.util
spec = importlib.util.spec_from_file_location("bt", os.path.join(os.path.dirname(__file__), "biblioteca_textos.py"))
bt = importlib.util.module_from_spec(spec); spec.loader.exec_module(bt)
CLAVES = ["widget_dia_nombre", "widget_dia_desc", "widget_dia_completo", "widget_vence_hoy", "widget_vence_manana", "widget_vence_en", "widget_abrir"]
T = {
 "es": ["Marcar el día", "Marca tus hábitos sin abrir la app y mira lo que vence pronto", "Día completo: %1$d de %1$d", "vence hoy", "vence mañana", "en %1$d días", "Abre SuRoute para ver tus hábitos"],
 "en": ["Mark your day", "Check off your habits without opening the app and see what's due soon", "Day complete: %1$d of %1$d", "due today", "due tomorrow", "in %1$d days", "Open SuRoute to see your habits"],
 "pt": ["Marcar o dia", "Marque seus hábitos sem abrir o app e veja o que vence em breve", "Dia completo: %1$d de %1$d", "vence hoje", "vence amanhã", "em %1$d dias", "Abra o SuRoute para ver seus hábitos"],
 "fr": ["Cocher la journée", "Cochez vos habitudes sans ouvrir l'app et voyez ce qui arrive à échéance", "Journée complète : %1$d sur %1$d", "échéance aujourd'hui", "échéance demain", "dans %1$d jours", "Ouvrez SuRoute pour voir vos habitudes"],
 "de": ["Tag abhaken", "Gewohnheiten abhaken, ohne die App zu öffnen, und sehen, was bald fällig ist", "Tag geschafft: %1$d von %1$d", "heute fällig", "morgen fällig", "in %1$d Tagen", "Öffne SuRoute, um deine Gewohnheiten zu sehen"],
 "it": ["Segna la giornata", "Segna le tue abitudini senza aprire l'app e guarda cosa scade presto", "Giornata completa: %1$d su %1$d", "scade oggi", "scade domani", "tra %1$d giorni", "Apri SuRoute per vedere le tue abitudini"],
 "zh": ["打卡今天", "无需打开应用即可勾选习惯，并查看即将到期的目标", "今日完成：%1$d/%1$d", "今天到期", "明天到期", "%1$d 天后", "打开 SuRoute 查看你的习惯"],
 "ja": ["今日をチェック", "アプリを開かずに習慣をチェックし、もうすぐ期限のものを確認", "今日は完了：%1$d / %1$d", "今日が期限", "明日が期限", "あと %1$d 日", "SuRoute を開いて習慣を確認"],
 "ko": ["오늘 체크", "앱을 열지 않고 습관을 체크하고 곧 마감되는 것을 확인하세요", "오늘 완료: %1$d / %1$d", "오늘 마감", "내일 마감", "%1$d일 남음", "SuRoute를 열어 습관을 확인하세요"],
 "ar": ["سجّل يومك", "علّم عاداتك دون فتح التطبيق وشاهد ما يقترب موعده", "يوم مكتمل: %1$d من %1$d", "ينتهي اليوم", "ينتهي غدًا", "بعد %1$d أيام", "افتح SuRoute لترى عاداتك"],
 "hi": ["आज का दिन चिह्नित करें", "ऐप खोले बिना आदतें चिह्नित करें और देखें कि जल्द क्या पूरा होना है", "दिन पूरा: %1$d में से %1$d", "आज अंतिम दिन", "कल अंतिम दिन", "%1$d दिन बाद", "अपनी आदतें देखने के लिए SuRoute खोलें"],
 "ru": ["Отметить день", "Отмечайте привычки, не открывая приложение, и смотрите ближайшие сроки", "День выполнен: %1$d из %1$d", "срок сегодня", "срок завтра", "через %1$d дн.", "Откройте SuRoute, чтобы увидеть привычки"],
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
    print("widget día:", len(T), "idiomas")
