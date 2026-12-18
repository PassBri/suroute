"""Textos de «Págate primero» en el momento en que entra la plata (Android e iPhone) en 12 idiomas.
Uso: python3 tools/pagate_ahora_textos.py && python3 tools/ios_textos.py"""
import os, re, importlib.util
spec = importlib.util.spec_from_file_location("bt", os.path.join(os.path.dirname(__file__), "biblioteca_textos.py"))
bt = importlib.util.module_from_spec(spec); spec.loader.exec_module(bt)
CLAVES = ["pa_txt", "pa_anio", "pa_en", "pa_apartar", "pa_no", "pa_ok", "pa_mov"]
T = {
 "es": ["Te entraron %1$s. Antes de gastar, aparta %2$s (tu %3$d %%) para ti.", "Si lo haces cada mes, en un año tendrás %1$s que se iban sin darte cuenta.", "En", "Apartar %1$s", "Ahora no", "Te pagaste primero: %1$s. No se trata de cuánto ganas, sino de cuánto te quedas.", "Págate primero"],
 "en": ["%1$s came in. Before spending, set aside %2$s (your %3$d %%) for yourself.", "Do it every month and in a year you'll have %1$s that used to slip away unnoticed.", "In", "Set aside %1$s", "Not now", "You paid yourself first: %1$s. It's not about how much you earn, it's about how much you keep.", "Pay yourself first"],
 "pt": ["Entraram %1$s. Antes de gastar, separe %2$s (seus %3$d %%) para você.", "Se fizer isso todo mês, em um ano terá %1$s que iam embora sem você perceber.", "Em", "Separar %1$s", "Agora não", "Você se pagou primeiro: %1$s. Não é quanto você ganha, é quanto você guarda.", "Pague-se primeiro"],
 "fr": ["%1$s sont entrés. Avant de dépenser, mettez %2$s de côté (vos %3$d %%) pour vous.", "Faites-le chaque mois et dans un an vous aurez %1$s qui filaient sans que vous le voyiez.", "Dans", "Mettre %1$s de côté", "Pas maintenant", "Vous vous êtes payé en premier : %1$s. Ce n'est pas ce que vous gagnez, c'est ce que vous gardez.", "Payez-vous d'abord"],
 "de": ["%1$s sind eingegangen. Leg vor dem Ausgeben %2$s (deine %3$d %%) für dich zurück.", "Machst du das jeden Monat, hast du in einem Jahr %1$s, die sonst unbemerkt verschwunden wären.", "In", "%1$s zurücklegen", "Jetzt nicht", "Du hast dich zuerst bezahlt: %1$s. Es zählt nicht, wie viel du verdienst, sondern wie viel du behältst.", "Bezahl dich zuerst"],
 "it": ["Sono entrati %1$s. Prima di spendere, metti da parte %2$s (il tuo %3$d %%) per te.", "Se lo fai ogni mese, in un anno avrai %1$s che se ne andavano senza accorgertene.", "In", "Metti da parte %1$s", "Non ora", "Ti sei pagato per primo: %1$s. Non conta quanto guadagni, ma quanto ti tieni.", "Pagati per primo"],
 "zh": ["收入 %1$s。花钱之前，先为自己存下 %2$s（你的 %3$d %%）。", "每月坚持，一年后你会多出 %1$s，原本它们会悄悄溜走。", "存入", "存下 %1$s", "暂不", "你先付给了自己：%1$s。重要的不是赚多少，而是留下多少。", "先付给自己"],
 "ja": ["%1$s が入りました。使う前に %2$s（あなたの %3$d %%）を自分のために取り分けましょう。", "毎月続ければ、1年で気づかず消えていた %1$s が残ります。", "入れ先", "%1$s を取り分ける", "今はしない", "まず自分に払いました：%1$s。大事なのは稼ぐ額ではなく、残す額です。", "まず自分に払う"],
 "ko": ["%1$s 들어왔어요. 쓰기 전에 나를 위해 %2$s(내 %3$d %%)를 떼어 두세요.", "매달 하면 1년 뒤 모르게 새어 나가던 %1$s가 남아요.", "보관", "%1$s 떼어 두기", "나중에", "먼저 나에게 지불했어요: %1$s. 얼마 버는지가 아니라 얼마 남기는지가 중요해요.", "나에게 먼저 지불하기"],
 "ar": ["دخل %1$s. قبل أن تنفق، ادّخر %2$s (نسبتك %3$d %%) لنفسك.", "إن فعلت ذلك كل شهر، سيكون لديك بعد عام %1$s كانت تضيع دون أن تشعر.", "في", "ادّخر %1$s", "ليس الآن", "دفعت لنفسك أولاً: %1$s. ليست المسألة كم تكسب، بل كم تحتفظ.", "ادفع لنفسك أولاً"],
 "hi": ["%1$s आए। खर्च करने से पहले अपने लिए %2$s (आपका %3$d %%) अलग रखें।", "हर महीने ऐसा करेंगे तो एक साल में %1$s होंगे, जो बिना पता चले निकल जाते थे।", "में", "%1$s अलग रखें", "अभी नहीं", "आपने पहले खुद को भुगतान किया: %1$s। बात यह नहीं कि कितना कमाते हैं, बल्कि कितना बचाते हैं।", "पहले खुद को भुगतान करें"],
 "ru": ["Поступило %1$s. Прежде чем тратить, отложите %2$s (ваши %3$d %%) для себя.", "Делайте так каждый месяц — и через год у вас будет %1$s, которые раньше уходили незаметно.", "В", "Отложить %1$s", "Не сейчас", "Вы заплатили себе первым: %1$s. Важно не сколько вы зарабатываете, а сколько оставляете.", "Заплати себе первым"],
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
    print("págate ahora:", len(T), "idiomas")
