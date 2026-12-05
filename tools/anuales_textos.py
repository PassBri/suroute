#!/usr/bin/env python3
"""Gastos de una vez al año (Reserva del año) en los 12 idiomas (res/values*/strings.xml).
Uso: python3 tools/anuales_textos.py && python3 tools/ios_textos.py"""
import os, re
RES = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res")
K = ["bo_anu_tit", "bo_anu_intro", "bo_anu_nombre", "bo_anu_valor", "bo_anu_mes", "bo_anu_agregar", "bo_anu_este_mes", "bo_anu_falta", "bo_anu_falta1",
     "bo_anu_cuota", "bo_anu_total", "bo_anu_quitado", "bo_anu_listo", "bo_anu_quitar"]
T = {
"es": ["Gastos de una vez al año", "SOAT, tecnomecánica, matrícula, predial… La app los divide en 12 y te dice cuánto apartar cada mes en la Reserva del año. Así, cuando llegan, la plata ya está.",
  "SOAT, matrícula, predial…", "Valor al año", "Mes en que se paga", "Agregar gasto del año", "Se paga este mes", "Se paga en %1$s · faltan %2$d meses", "Se paga en %1$s · falta 1 mes",
  "aparta %1$s al mes", "Al año: %1$s · aparta %2$s cada mes en la Reserva del año", "Quitaste «%1$s»", "%1$s: aparta %2$s cada mes en la Reserva del año", "Quitar"],
"en": ["Once-a-year expenses", "Car insurance, inspection, tuition, property tax… The app splits them into 12 and tells you how much to set aside each month in the Yearly reserve. That way, when they arrive, the money is there.",
  "Car insurance, tuition, property tax…", "Yearly amount", "Month it's paid", "Add yearly expense", "Due this month", "Due in %1$s · %2$d months to go", "Due in %1$s · 1 month to go",
  "set aside %1$s a month", "Per year: %1$s · set aside %2$s every month in the Yearly reserve", "You removed “%1$s”", "%1$s: set aside %2$s every month in the Yearly reserve", "Remove"],
"pt": ["Gastos de uma vez por ano", "Seguro do carro, vistoria, matrícula, IPTU… O app divide em 12 e diz quanto separar por mês na Reserva do ano. Assim, quando chegam, o dinheiro já está lá.",
  "Seguro do carro, matrícula, IPTU…", "Valor por ano", "Mês do pagamento", "Adicionar gasto do ano", "Vence este mês", "Vence em %1$s · faltam %2$d meses", "Vence em %1$s · falta 1 mês",
  "separe %1$s por mês", "Por ano: %1$s · separe %2$s todo mês na Reserva do ano", "Você removeu “%1$s”", "%1$s: separe %2$s todo mês na Reserva do ano", "Remover"],
"fr": ["Dépenses annuelles", "Assurance auto, contrôle technique, inscription, taxe foncière… L’app les divise en 12 et te dit combien mettre de côté chaque mois dans la Réserve de l’année. Ainsi, quand elles arrivent, l’argent est là.",
  "Assurance auto, inscription, taxe foncière…", "Montant annuel", "Mois du paiement", "Ajouter une dépense annuelle", "À payer ce mois-ci", "À payer en %1$s · encore %2$d mois", "À payer en %1$s · encore 1 mois",
  "mets de côté %1$s par mois", "Par an : %1$s · mets de côté %2$s chaque mois dans la Réserve de l’année", "Tu as retiré « %1$s »", "%1$s : mets de côté %2$s chaque mois dans la Réserve de l’année", "Retirer"],
"de": ["Einmal im Jahr", "Kfz-Versicherung, TÜV, Schulgeld, Grundsteuer… Die App teilt sie durch 12 und sagt dir, wie viel du jeden Monat in die Jahresrücklage legen solltest. So ist das Geld da, wenn sie fällig werden.",
  "Kfz-Versicherung, Schulgeld, Grundsteuer…", "Betrag pro Jahr", "Fälligkeitsmonat", "Jahresausgabe hinzufügen", "Diesen Monat fällig", "Fällig im %1$s · noch %2$d Monate", "Fällig im %1$s · noch 1 Monat",
  "leg %1$s im Monat zurück", "Pro Jahr: %1$s · leg jeden Monat %2$s in die Jahresrücklage", "Du hast „%1$s“ entfernt", "%1$s: leg jeden Monat %2$s in die Jahresrücklage", "Entfernen"],
"it": ["Spese di una volta l’anno", "Assicurazione auto, revisione, iscrizione, IMU… L’app le divide per 12 e ti dice quanto mettere da parte ogni mese nella Riserva dell’anno. Così, quando arrivano, i soldi ci sono già.",
  "Assicurazione auto, iscrizione, IMU…", "Importo annuo", "Mese del pagamento", "Aggiungi spesa annuale", "Si paga questo mese", "Si paga a %1$s · mancano %2$d mesi", "Si paga a %1$s · manca 1 mese",
  "metti da parte %1$s al mese", "All’anno: %1$s · metti da parte %2$s ogni mese nella Riserva dell’anno", "Hai tolto «%1$s»", "%1$s: metti da parte %2$s ogni mese nella Riserva dell’anno", "Togli"],
"zh": ["每年一次的支出", "车险、年检、学费、房产税……应用会把它们分成 12 份，告诉你每月该往「年度储备」里存多少。这样到期时，钱已经准备好了。",
  "车险、学费、房产税……", "每年金额", "付款月份", "添加年度支出", "本月到期", "%1$s到期 · 还有 %2$d 个月", "%1$s到期 · 还有 1 个月",
  "每月存 %1$s", "每年：%1$s · 每月往年度储备存 %2$s", "已删除「%1$s」", "%1$s：每月往年度储备存 %2$s", "删除"],
"ja": ["年に一度の支出", "自賠責、車検、授業料、固定資産税…アプリが12で割り、毎月「年間の備え」にいくら積み立てればよいかを教えます。支払いの時には、お金がもう用意できています。",
  "自賠責、授業料、固定資産税…", "年額", "支払う月", "年間の支出を追加", "今月が支払い月", "%1$sに支払い · あと%2$dか月", "%1$sに支払い · あと1か月",
  "毎月 %1$s を積み立て", "年額：%1$s · 毎月 %2$s を年間の備えに", "「%1$s」を削除しました", "%1$s：毎月 %2$s を年間の備えに", "削除"],
"ko": ["1년에 한 번 나가는 돈", "자동차 보험, 정기 검사, 등록금, 재산세… 앱이 12로 나눠 매달 ‘연간 적립금’에 얼마를 모아야 하는지 알려 줘요. 그러면 낼 때가 됐을 때 돈이 이미 준비돼 있어요.",
  "자동차 보험, 등록금, 재산세…", "연간 금액", "내는 달", "연간 지출 추가", "이번 달에 내요", "%1$s에 내요 · %2$d개월 남음", "%1$s에 내요 · 1개월 남음",
  "매달 %1$s 모으기", "1년: %1$s · 매달 %2$s을(를) 연간 적립금에", "‘%1$s’을(를) 삭제했어요", "%1$s: 매달 %2$s을(를) 연간 적립금에", "삭제"],
"ar": ["مصروفات مرة في السنة", "تأمين السيارة، الفحص الدوري، الرسوم الدراسية، ضريبة العقار… يقسمها التطبيق على 12 ويخبرك بما تدّخره كل شهر في احتياطي العام. هكذا، حين يحين موعدها، يكون المال جاهزًا.",
  "تأمين السيارة، الرسوم الدراسية، ضريبة العقار…", "المبلغ السنوي", "شهر الدفع", "إضافة مصروف سنوي", "تُدفع هذا الشهر", "تُدفع في %1$s · بقي %2$d أشهر", "تُدفع في %1$s · بقي شهر واحد",
  "ادّخر %1$s شهريًا", "في السنة: %1$s · ادّخر %2$s كل شهر في احتياطي العام", "أزلت «%1$s»", "%1$s: ادّخر %2$s كل شهر في احتياطي العام", "إزالة"],
"hi": ["साल में एक बार के खर्च", "वाहन बीमा, फ़िटनेस जाँच, फ़ीस, संपत्ति कर… ऐप इन्हें 12 में बाँटकर बताता है कि हर महीने ‘साल का रिज़र्व’ में कितना अलग रखें। इस तरह जब भुगतान आए, पैसा पहले से तैयार हो।",
  "वाहन बीमा, फ़ीस, संपत्ति कर…", "सालाना राशि", "भुगतान का महीना", "सालाना खर्च जोड़ें", "इस महीने देना है", "%1$s में देना है · %2$d महीने बाकी", "%1$s में देना है · 1 महीना बाकी",
  "हर महीने %1$s अलग रखें", "सालाना: %1$s · हर महीने %2$s साल के रिज़र्व में रखें", "आपने “%1$s” हटाया", "%1$s: हर महीने %2$s साल के रिज़र्व में रखें", "हटाएँ"],
"ru": ["Ежегодные расходы", "ОСАГО, техосмотр, оплата учёбы, налог на имущество… Приложение делит их на 12 и подсказывает, сколько откладывать каждый месяц в резерв на год. Так, когда придёт срок, деньги уже будут.",
  "ОСАГО, учёба, налог на имущество…", "Сумма в год", "Месяц оплаты", "Добавить ежегодный расход", "Оплата в этом месяце", "Оплата: %1$s · осталось месяцев: %2$d", "Оплата: %1$s · остался 1 месяц",
  "откладывайте %1$s в месяц", "В год: %1$s · откладывайте %2$s каждый месяц в резерв на год", "Вы удалили «%1$s»", "%1$s: откладывайте %2$s каждый месяц в резерв на год", "Удалить"],
}
def esc(t): return t.replace("&", "&amp;").replace("<", "&lt;").replace("'", "\\'").replace('"', '\\"')
for lang, vals in T.items():
    assert len(vals) == len(K), (lang, len(vals))
    p = os.path.join(RES, "values" if lang == "es" else f"values-{lang}", "strings.xml")
    x = open(p, encoding="utf-8").read()
    for k, v in zip(K, vals):
        linea = f'    <string name="{k}">{esc(v)}</string>'
        if f'name="{k}"' in x: x = re.sub(rf'    <string name="{k}">.*?</string>', lambda _: linea, x)
        else: x = x.replace("</resources>", linea + "\n</resources>", 1)
    open(p, "w", encoding="utf-8").write(x)
print("ok")
