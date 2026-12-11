#!/usr/bin/env python3
"""Metas financieras: ahorrar, pagar deudas, invertir y dar (12 idiomas). Cada línea: clave|es|en|pt|fr|de|it|zh|ja|ko|ar|hi|ru
Uso: python3 tools/metas2_textos.py && python3 tools/ios_textos.py"""
import os, re
RAIZ = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main")
IDIOMAS = ["es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru"]
T = r"""
mf_clase_aho|Ahorrar|Save|Poupar|Épargner|Sparen|Risparmiare|存钱|貯める|저축|الادخار|बचत|Копить
mf_clase_deu|Pagar una deuda|Pay off a debt|Pagar uma dívida|Rembourser une dette|Schuld tilgen|Estinguere un debito|还清债务|借金を返す|빚 갚기|سداد دين|कर्ज़ चुकाना|Погасить долг
mf_clase_inv|Invertir|Invest|Investir|Investir|Investieren|Investire|投资|投資する|투자|الاستثمار|निवेश|Инвестировать
mf_clase_gen|Dar|Give|Doar|Donner|Geben|Donare|给予|与える|나눔|العطاء|देना|Отдавать
mf_t_deuda|Pagar una deuda|Pay off a debt|Pagar uma dívida|Rembourser une dette|Schuld tilgen|Estinguere un debito|还清债务|借金を返す|빚 갚기|سداد دين|कर्ज़ चुकाना|Погасить долг
mf_t_invertir|Fondos o acciones|Funds or stocks|Fundos ou ações|Fonds ou actions|Fonds oder Aktien|Fondi o azioni|基金或股票|ファンドや株式|펀드나 주식|صناديق أو أسهم|फ़ंड या शेयर|Фонды или акции
mf_t_negocio|Tu negocio|Your business|Seu negócio|Ton entreprise|Dein Geschäft|La tua attività|你的生意|あなたの事業|내 사업|مشروعك|आपका व्यवसाय|Ваш бизнес
mf_t_formacion|Tu formación|Your training|Sua formação|Ta formation|Deine Ausbildung|La tua formazione|你的学习|自分への学び|나의 배움|تكوينك|आपकी पढ़ाई|Ваше обучение
mf_t_dar|Una causa o donación|A cause or donation|Uma causa ou doação|Une cause ou un don|Ein Zweck oder eine Spende|Una causa o donazione|公益或捐赠|寄付や支援|기부나 후원|قضية أو تبرع|कोई कार्य या दान|Благое дело или пожертвование
mf_t_ayudar|Ayudar a tu familia|Help your family|Ajudar sua família|Aider ta famille|Deiner Familie helfen|Aiutare la tua famiglia|帮助家人|家族を助ける|가족 돕기|مساعدة عائلتك|परिवार की मदद|Помочь семье
mf_abonar|Abonar|Pay down|Amortizar|Rembourser|Tilgen|Versare|还款|返済する|상환|سداد|चुकाएँ|Внести
mf_invertir|Invertir|Invest|Investir|Investir|Investieren|Investire|投资|投資する|투자|استثمر|निवेश करें|Вложить
mf_dar|Dar|Give|Doar|Donner|Geben|Donare|给予|与える|나누기|أعطِ|दें|Отдать
mf_abonar_a|Abonar a %1$s|Pay down %1$s|Amortizar %1$s|Rembourser %1$s|%1$s tilgen|Versare su %1$s|偿还 %1$s|%1$s に返済|%1$s 상환|سداد %1$s|%1$s चुकाएँ|Внести в %1$s
mf_invertir_en|Invertir en %1$s|Invest in %1$s|Investir em %1$s|Investir dans %1$s|In %1$s investieren|Investire in %1$s|投资 %1$s|%1$s に投資|%1$s에 투자|استثمر في %1$s|%1$s में निवेश|Вложить в %1$s
mf_dar_para|Dar para %1$s|Give to %1$s|Doar para %1$s|Donner pour %1$s|Für %1$s geben|Donare per %1$s|为 %1$s 付出|%1$s のために与える|%1$s에 나누기|أعطِ لـ %1$s|%1$s के लिए दें|Отдать на %1$s
mf_abono_n|Abono a %1$s|Payment to %1$s|Amortização de %1$s|Remboursement de %1$s|Tilgung %1$s|Versamento su %1$s|偿还 %1$s|%1$s への返済|%1$s 상환|سداد لـ %1$s|%1$s का भुगतान|Взнос в %1$s
mf_inversion_n|Inversión en %1$s|Investment in %1$s|Investimento em %1$s|Investissement dans %1$s|Investition in %1$s|Investimento in %1$s|投资 %1$s|%1$s への投資|%1$s 투자|استثمار في %1$s|%1$s में निवेश|Вложение в %1$s
mf_dar_n|Para %1$s|For %1$s|Para %1$s|Pour %1$s|Für %1$s|Per %1$s|给 %1$s|%1$s のために|%1$s 위해|لـ %1$s|%1$s के लिए|На %1$s
mf_abono_d|Se anota hoy en tu libro como abono a capital de la deuda: baja su saldo.|It's recorded today in your book as a principal payment: it lowers the balance.|É anotado hoje no seu livro como amortização do capital: reduz o saldo.|C'est noté aujourd'hui dans ton livre comme remboursement du capital : le solde baisse.|Wird heute als Tilgung in dein Buch eingetragen: Der Saldo sinkt.|Si annota oggi nel tuo libro come rimborso del capitale: il saldo scende.|今天作为本金还款记入账本：余额会减少。|今日、元本返済として帳簿に記録され、残高が減ります。|오늘 원금 상환으로 장부에 기록되어 잔액이 줄어요.|يُسجَّل اليوم في دفترك كسداد لأصل الدين: ينخفض الرصيد.|आज आपकी किताब में मूलधन भुगतान के रूप में दर्ज होगा: बकाया घटेगा।|Сегодня записывается в книгу как погашение основного долга: остаток уменьшается.
mf_inv_d|Se anota hoy en tu libro como inversión para esta meta.|It's recorded today in your book as an investment for this goal.|É anotado hoje no seu livro como investimento para esta meta.|C'est noté aujourd'hui dans ton livre comme investissement pour cet objectif.|Wird heute als Investition für dieses Ziel eingetragen.|Si annota oggi nel tuo libro come investimento per questo obiettivo.|今天作为该目标的投资记入账本。|今日、この目標の投資として帳簿に記録されます。|오늘 이 목표의 투자로 장부에 기록돼요.|يُسجَّل اليوم في دفترك كاستثمار لهذا الهدف.|आज इस लक्ष्य के निवेश के रूप में दर्ज होगा।|Сегодня записывается в книгу как вложение в эту цель.
mf_gen_d|Se anota hoy en tu libro en Dar, para esta meta.|It's recorded today in your book under Give, for this goal.|É anotado hoje no seu livro em Doar, para esta meta.|C'est noté aujourd'hui dans ton livre dans Donner, pour cet objectif.|Wird heute unter Geben für dieses Ziel eingetragen.|Si annota oggi nel tuo libro in Donare, per questo obiettivo.|今天记入账本的“给予”，归于此目标。|今日、「与える」としてこの目標に記録されます。|오늘 나눔 항목으로 이 목표에 기록돼요.|يُسجَّل اليوم في دفترك ضمن العطاء لهذا الهدف.|आज “देना” में इस लक्ष्य के लिए दर्ज होगा।|Сегодня записывается в раздел «Отдавать» для этой цели.
mf_cual_deuda|¿Cuál deuda?|Which debt?|Qual dívida?|Quelle dette ?|Welche Schuld?|Quale debito?|哪笔债务？|どの借金？|어떤 빚?|أي دين؟|कौन-सा कर्ज़?|Какой долг?
mf_ninguna|Ninguna en particular|None in particular|Nenhuma em especial|Aucune en particulier|Keine bestimmte|Nessuno in particolare|不指定|特になし|특정하지 않음|لا شيء محدد|कोई ख़ास नहीं|Никакой конкретно
mf_saldo_hoy|Saldo de hoy: %1$s|Balance today: %1$s|Saldo hoje: %1$s|Solde aujourd'hui : %1$s|Saldo heute: %1$s|Saldo oggi: %1$s|今日余额：%1$s|今日の残高：%1$s|오늘 잔액: %1$s|الرصيد اليوم: %1$s|आज का बकाया: %1$s|Остаток сегодня: %1$s
mf_llevas_total|Llevas en tus metas|You have in your goals|Você tem nas suas metas|Tu as dans tes objectifs|In deinen Zielen|Hai nei tuoi obiettivi|目标已累积|目標に貯まった額|목표에 모은 금액|لديك في أهدافك|लक्ष्यों में जमा|В ваших целях
mf_clase_gan|Ganar más|Earn more|Ganhar mais|Gagner plus|Mehr verdienen|Guadagnare di più|多赚钱|もっと稼ぐ|더 벌기|كسب المزيد|ज़्यादा कमाना|Зарабатывать больше
mf_t_ingreso|Un ingreso extra o un aumento|An extra income or a raise|Uma renda extra ou um aumento|Un revenu en plus ou une augmentation|Ein Zusatzeinkommen oder eine Erhöhung|Un'entrata extra o un aumento|额外收入或加薪|副収入や昇給|부수입이나 인상|دخل إضافي أو زيادة|अतिरिक्त आय या वेतन वृद्धि|Доп. доход или прибавка
mf_t_emprender|Montar un negocio|Start a business|Abrir um negócio|Monter une entreprise|Ein Geschäft gründen|Avviare un'attività|创业|事業を始める|창업하기|بدء مشروع|व्यवसाय शुरू करना|Открыть бизнес
mf_ganar|Anotar ingreso|Log income|Anotar renda|Noter un revenu|Einnahme eintragen|Annota entrata|记录收入|収入を記録|수입 기록|سجّل دخلًا|आय दर्ज करें|Записать доход
mf_ganar_para|Anotar ingreso para %1$s|Log income for %1$s|Anotar renda para %1$s|Noter un revenu pour %1$s|Einnahme für %1$s eintragen|Annota entrata per %1$s|为 %1$s 记录收入|%1$s の収入を記録|%1$s 수입 기록|سجّل دخلًا لـ %1$s|%1$s के लिए आय दर्ज करें|Записать доход для %1$s
mf_ganar_n|Ingreso para %1$s|Income for %1$s|Renda para %1$s|Revenu pour %1$s|Einnahme für %1$s|Entrata per %1$s|%1$s 的收入|%1$s の収入|%1$s 수입|دخل لـ %1$s|%1$s के लिए आय|Доход для %1$s
mf_gan_d|Se anota hoy en tu libro como ingreso para esta meta.|It's recorded today in your book as income for this goal.|É anotado hoje no seu livro como renda para esta meta.|C'est noté aujourd'hui dans ton livre comme revenu pour cet objectif.|Wird heute als Einnahme für dieses Ziel eingetragen.|Si annota oggi nel tuo libro come entrata per questo obiettivo.|今天作为该目标的收入记入账本。|今日、この目標の収入として帳簿に記録されます。|오늘 이 목표의 수입으로 장부에 기록돼요.|يُسجَّل اليوم في دفترك كدخل لهذا الهدف.|आज इस लक्ष्य की आय के रूप में दर्ज होगा।|Сегодня записывается в книгу как доход для этой цели.
mf_que_lograr|¿Qué quieres lograr?|What do you want to achieve?|O que você quer conquistar?|Que veux-tu accomplir ?|Was willst du erreichen?|Cosa vuoi ottenere?|你想实现什么？|何を達成したい？|무엇을 이루고 싶나요?|ماذا تريد أن تحقق؟|आप क्या पाना चाहते हैं?|Чего вы хотите добиться?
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
