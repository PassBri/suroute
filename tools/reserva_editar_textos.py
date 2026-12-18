"""Textos para editar los gastos de la Reserva del año (Android e iPhone) en 12 idiomas.
Uso: python3 tools/reserva_editar_textos.py && python3 tools/ios_textos.py"""
import os, re, importlib.util
spec = importlib.util.spec_from_file_location("bt", os.path.join(os.path.dirname(__file__), "biblioteca_textos.py"))
bt = importlib.util.module_from_spec(spec); spec.loader.exec_module(bt)
CLAVES = ["pv_editar", "pv_editar_t", "pv_guardar", "pv_otro", "pv_ej", "pv_info_mes", "pv_info", "pv_info_sin", "pv_v_mes", "pv_v_rep", "pv_v_sin", "pv_v_ok", "pv_guardado"]
T = {
 "es": ["Editar", "Editar %1$s", "Guardar", "Otro (%1$s)…", "Por ejemplo: SOAT del carro", "%1$s: cuesta %2$s, llevas %3$s · se paga este mes: por eso toca todo ahora.", "%1$s: cuesta %2$s, llevas %3$s · se paga en %4$s · %5$s al mes durante %6$d meses.", "%1$s: cuesta %2$s, llevas %3$s · sin fecha.",
        "Se paga este mes: toca tener %1$s ya. Si lo pagas más adelante, cambia el mes del próximo pago y queda repartido.", "Aparta %1$s al mes durante %2$d meses (hasta %3$s).", "Aparta %1$s al mes hasta tener %2$s.", "Ya está completo.", "%1$s: guardado · aparta %2$s este mes"],
 "en": ["Edit", "Edit %1$s", "Save", "Other (%1$s)…", "For example: car insurance", "%1$s: costs %2$s, you have %3$s · due this month, so it's all needed now.", "%1$s: costs %2$s, you have %3$s · due in %4$s · %5$s a month for %6$d months.", "%1$s: costs %2$s, you have %3$s · no date.",
        "Due this month: you need %1$s now. If you'll pay it later, change the month of the next payment and it gets spread out.", "Set aside %1$s a month for %2$d months (until %3$s).", "Set aside %1$s a month until you have %2$s.", "It's complete.", "%1$s: saved · set aside %2$s this month"],
 "pt": ["Editar", "Editar %1$s", "Salvar", "Outro (%1$s)…", "Por exemplo: seguro do carro", "%1$s: custa %2$s, você tem %3$s · vence este mês: por isso precisa de tudo agora.", "%1$s: custa %2$s, você tem %3$s · vence em %4$s · %5$s por mês durante %6$d meses.", "%1$s: custa %2$s, você tem %3$s · sem data.",
        "Vence este mês: precisa ter %1$s já. Se for pagar depois, mude o mês do próximo pagamento e fica dividido.", "Separe %1$s por mês durante %2$d meses (até %3$s).", "Separe %1$s por mês até ter %2$s.", "Já está completo.", "%1$s: salvo · separe %2$s este mês"],
 "fr": ["Modifier", "Modifier %1$s", "Enregistrer", "Autre (%1$s)…", "Par exemple : assurance de la voiture", "%1$s : coûte %2$s, vous avez %3$s · à payer ce mois-ci, donc tout est nécessaire maintenant.", "%1$s : coûte %2$s, vous avez %3$s · à payer en %4$s · %5$s par mois pendant %6$d mois.", "%1$s : coûte %2$s, vous avez %3$s · sans date.",
        "À payer ce mois-ci : il faut %1$s dès maintenant. Si vous payez plus tard, changez le mois du prochain paiement et ce sera réparti.", "Mettez %1$s de côté par mois pendant %2$d mois (jusqu'en %3$s).", "Mettez %1$s de côté par mois jusqu'à avoir %2$s.", "C'est complet.", "%1$s : enregistré · mettez %2$s de côté ce mois-ci"],
 "de": ["Bearbeiten", "%1$s bearbeiten", "Speichern", "Andere (%1$s)…", "Zum Beispiel: Kfz-Versicherung", "%1$s: kostet %2$s, du hast %3$s · diesen Monat fällig, darum wird jetzt alles gebraucht.", "%1$s: kostet %2$s, du hast %3$s · fällig im %4$s · %5$s im Monat für %6$d Monate.", "%1$s: kostet %2$s, du hast %3$s · ohne Datum.",
        "Diesen Monat fällig: du brauchst %1$s jetzt. Zahlst du später, ändere den Monat der nächsten Zahlung, dann wird es verteilt.", "Leg %1$s im Monat für %2$d Monate zurück (bis %3$s).", "Leg %1$s im Monat zurück, bis du %2$s hast.", "Vollständig.", "%1$s: gespeichert · leg diesen Monat %2$s zurück"],
 "it": ["Modifica", "Modifica %1$s", "Salva", "Altro (%1$s)…", "Per esempio: assicurazione dell'auto", "%1$s: costa %2$s, hai %3$s · si paga questo mese: per questo serve tutto ora.", "%1$s: costa %2$s, hai %3$s · si paga a %4$s · %5$s al mese per %6$d mesi.", "%1$s: costa %2$s, hai %3$s · senza data.",
        "Si paga questo mese: servono %1$s subito. Se lo paghi più avanti, cambia il mese del prossimo pagamento e resta suddiviso.", "Metti da parte %1$s al mese per %2$d mesi (fino a %3$s).", "Metti da parte %1$s al mese fino ad avere %2$s.", "È completo.", "%1$s: salvato · metti da parte %2$s questo mese"],
 "zh": ["编辑", "编辑 %1$s", "保存", "其他（%1$s）…", "例如：汽车保险", "%1$s：费用 %2$s，已存 %3$s · 本月到期，所以现在就需要全部。", "%1$s：费用 %2$s，已存 %3$s · %4$s到期 · 每月 %5$s，共 %6$d 个月。", "%1$s：费用 %2$s，已存 %3$s · 无日期。",
        "本月到期：现在就需要 %1$s。如果以后才付，改一下下次付款月份就能分摊。", "每月存 %1$s，共 %2$d 个月（到%3$s）。", "每月存 %1$s，直到存够 %2$s。", "已存满。", "%1$s：已保存 · 本月存 %2$s"],
 "ja": ["編集", "%1$sを編集", "保存", "その他（%1$s）…", "例：自動車保険", "%1$s：%2$s、取り分け済み %3$s · 今月支払いなので今すべて必要です。", "%1$s：%2$s、取り分け済み %3$s · %4$sに支払い · 毎月 %5$s を %6$dか月。", "%1$s：%2$s、取り分け済み %3$s · 日付なし。",
        "今月支払い：今すぐ %1$s 必要です。後で払うなら次の支払い月を変えると分割されます。", "毎月 %1$s を %2$dか月取り分け（%3$sまで）。", "%2$s になるまで毎月 %1$s 取り分け。", "完了しています。", "%1$s：保存しました · 今月 %2$s 取り分け"],
 "ko": ["수정", "%1$s 수정", "저장", "기타(%1$s)…", "예: 자동차 보험", "%1$s: 비용 %2$s, 모은 금액 %3$s · 이번 달 납부라서 지금 전부 필요해요.", "%1$s: 비용 %2$s, 모은 금액 %3$s · %4$s 납부 · 매달 %5$s씩 %6$d개월.", "%1$s: 비용 %2$s, 모은 금액 %3$s · 날짜 없음.",
        "이번 달 납부: 지금 %1$s 필요해요. 나중에 낼 거라면 다음 납부 월을 바꾸면 나눠져요.", "매달 %1$s씩 %2$d개월 떼어 두기(%3$s까지).", "%2$s 될 때까지 매달 %1$s 떼어 두기.", "완료됐어요.", "%1$s: 저장됨 · 이번 달 %2$s 떼어 두기"],
 "ar": ["تعديل", "تعديل %1$s", "حفظ", "آخر (%1$s)…", "مثلاً: تأمين السيارة", "%1$s: يكلّف %2$s، لديك %3$s · يُدفع هذا الشهر، لذلك يلزم المبلغ كله الآن.", "%1$s: يكلّف %2$s، لديك %3$s · يُدفع في %4$s · %5$s شهرياً لمدة %6$d أشهر.", "%1$s: يكلّف %2$s، لديك %3$s · بلا تاريخ.",
        "يُدفع هذا الشهر: تحتاج %1$s الآن. إن كنت ستدفعه لاحقاً فغيّر شهر الدفعة القادمة ليتوزّع.", "ادّخر %1$s شهرياً لمدة %2$d أشهر (حتى %3$s).", "ادّخر %1$s شهرياً حتى يصبح لديك %2$s.", "مكتمل.", "%1$s: حُفظ · ادّخر %2$s هذا الشهر"],
 "hi": ["संपादित करें", "%1$s संपादित करें", "सहेजें", "अन्य (%1$s)…", "उदाहरण: कार का बीमा", "%1$s: लागत %2$s, आपके पास %3$s · इस महीने भुगतान, इसलिए अभी पूरा चाहिए।", "%1$s: लागत %2$s, आपके पास %3$s · %4$s में भुगतान · %6$d महीने तक हर महीने %5$s।", "%1$s: लागत %2$s, आपके पास %3$s · बिना तारीख।",
        "इस महीने भुगतान: अभी %1$s चाहिए। बाद में चुकाएँगे तो अगले भुगतान का महीना बदलें, राशि बँट जाएगी।", "%2$d महीने तक हर महीने %1$s अलग रखें (%3$s तक)।", "%2$s होने तक हर महीने %1$s अलग रखें।", "पूरा हो गया।", "%1$s: सहेजा गया · इस महीने %2$s अलग रखें"],
 "ru": ["Изменить", "Изменить %1$s", "Сохранить", "Другое (%1$s)…", "Например: страховка машины", "%1$s: стоит %2$s, отложено %3$s · оплата в этом месяце, поэтому нужна вся сумма сейчас.", "%1$s: стоит %2$s, отложено %3$s · оплата в %4$s · по %5$s в месяц, месяцев: %6$d.", "%1$s: стоит %2$s, отложено %3$s · без даты.",
        "Оплата в этом месяце: нужно %1$s уже сейчас. Если заплатите позже, измените месяц следующей оплаты — и сумма распределится.", "Откладывайте %1$s в месяц, месяцев: %2$d (до: %3$s).", "Откладывайте %1$s в месяц, пока не будет %2$s.", "Собрано.", "%1$s: сохранено · отложите %2$s в этом месяце"],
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
    print("reserva editar:", len(T), "idiomas")
