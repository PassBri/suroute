"""Textos para que la persona elija su nivel en la montaña y su etapa del ascenso (12 idiomas).
Van en los textos compartidos de Android y el iPhone: assets/informe/<idioma>.json (nivel) y assets/diagnostico/<idioma>.json → ui (etapa).
Uso: python3 tools/elegir_nivel_textos.py"""
import json, os
BASE = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "assets")
NIVEL = ["mtElegido", "mtEligio", "mtUsarDatos", "mtToca", "mtInfElegido"]
ETAPA = ["etapaToca", "etapaEligio", "etapaUsar", "etapaSegun", "etapaCampN", "etapaCumbre"]
T = {
 "es": (["Elegido por ti", "Tú elegiste el nivel {n}. Según tus datos serías el nivel {m} ({x}).", "Usar el de mis datos", "Tu nivel sale de tus datos. Si sientes que estás en otro, toca ese nivel: el que elijas manda.", "Nivel elegido por ti."],
        ["Tu etapa sale de tus datos. Si sientes que vas en otra, tócala: la que elijas manda.", "Tú elegiste la etapa {n}. Según tus datos irías en {x}.", "Usar la de mis datos", "Según tus datos", "el campamento {n}", "la cumbre"]),
 "en": (["Chosen by you", "You chose level {n}. Based on your data you'd be at level {m} ({x}).", "Use my data's level", "Your level comes from your data. If you feel you're somewhere else, tap that level: your choice wins.", "Level chosen by you."],
        ["Your stage comes from your data. If you feel you're at another one, tap it: your choice wins.", "You chose stage {n}. Based on your data you'd be at {x}.", "Use my data's stage", "Based on your data", "camp {n}", "the summit"]),
 "pt": (["Escolhido por você", "Você escolheu o nível {n}. Pelos seus dados, seria o nível {m} ({x}).", "Usar o dos meus dados", "Seu nível vem dos seus dados. Se sente que está em outro, toque nele: o que você escolher vale.", "Nível escolhido por você."],
        ["Sua etapa vem dos seus dados. Se sente que está em outra, toque nela: a que você escolher vale.", "Você escolheu a etapa {n}. Pelos seus dados, estaria em {x}.", "Usar a dos meus dados", "Pelos seus dados", "o acampamento {n}", "o cume"]),
 "fr": (["Choisi par vous", "Vous avez choisi le niveau {n}. D'après vos données, vous seriez au niveau {m} ({x}).", "Utiliser celui de mes données", "Votre niveau vient de vos données. Si vous sentez que vous êtes ailleurs, touchez ce niveau : votre choix l'emporte.", "Niveau choisi par vous."],
        ["Votre étape vient de vos données. Si vous sentez que vous êtes à une autre, touchez-la : votre choix l'emporte.", "Vous avez choisi l'étape {n}. D'après vos données, vous seriez à {x}.", "Utiliser celle de mes données", "D'après vos données", "le camp {n}", "le sommet"]),
 "de": (["Von dir gewählt", "Du hast Stufe {n} gewählt. Nach deinen Daten wärst du auf Stufe {m} ({x}).", "Stufe aus meinen Daten nutzen", "Deine Stufe ergibt sich aus deinen Daten. Wenn du dich woanders siehst, tippe diese Stufe an: deine Wahl gilt.", "Von dir gewählte Stufe."],
        ["Deine Etappe ergibt sich aus deinen Daten. Wenn du dich woanders siehst, tippe sie an: deine Wahl gilt.", "Du hast Etappe {n} gewählt. Nach deinen Daten wärst du bei {x}.", "Etappe aus meinen Daten nutzen", "Nach deinen Daten", "Lager {n}", "dem Gipfel"]),
 "it": (["Scelto da te", "Hai scelto il livello {n}. Secondo i tuoi dati saresti al livello {m} ({x}).", "Usa quello dei miei dati", "Il tuo livello viene dai tuoi dati. Se senti di essere altrove, tocca quel livello: vale la tua scelta.", "Livello scelto da te."],
        ["La tua tappa viene dai tuoi dati. Se senti di essere in un'altra, toccala: vale la tua scelta.", "Hai scelto la tappa {n}. Secondo i tuoi dati saresti a {x}.", "Usa quella dei miei dati", "Secondo i tuoi dati", "il campo {n}", "la vetta"]),
 "zh": (["由你选择", "你选择了第 {n} 级。根据你的数据，你应在第 {m} 级（{x}）。", "使用数据中的级别", "你的级别来自你的数据。如果你觉得自己在别处，点按该级别：以你的选择为准。", "级别由你选择。"],
        ["你的阶段来自你的数据。如果你觉得自己在另一阶段，点按它：以你的选择为准。", "你选择了第 {n} 阶段。根据你的数据，你应在{x}。", "使用数据中的阶段", "根据你的数据", "第 {n} 营地", "顶峰"]),
 "ja": (["あなたが選択", "あなたはレベル {n} を選びました。データではレベル {m}（{x}）です。", "データのレベルを使う", "レベルはデータから決まります。別の場所にいると感じたら、そのレベルをタップしてください。選んだものが優先されます。", "あなたが選んだレベル。"],
        ["段階はデータから決まります。別の段階だと感じたら、タップしてください。選んだものが優先されます。", "あなたは段階 {n} を選びました。データでは{x}です。", "データの段階を使う", "データでは", "キャンプ {n}", "山頂"]),
 "ko": (["직접 선택", "레벨 {n}을(를) 선택했습니다. 데이터상으로는 레벨 {m}({x})입니다.", "데이터의 레벨 사용", "레벨은 데이터로 정해집니다. 다른 곳에 있다고 느끼면 그 레벨을 탭하세요. 선택한 것이 우선합니다.", "직접 선택한 레벨."],
        ["단계는 데이터로 정해집니다. 다른 단계라고 느끼면 탭하세요. 선택한 것이 우선합니다.", "단계 {n}을(를) 선택했습니다. 데이터상으로는 {x}입니다.", "데이터의 단계 사용", "데이터상으로는", "캠프 {n}", "정상"]),
 "ar": (["اخترته أنت", "اخترت المستوى {n}. وفق بياناتك أنت في المستوى {m} ({x}).", "استخدم مستوى بياناتي", "يأتي مستواك من بياناتك. إن شعرت أنك في مستوى آخر فالمسه: اختيارك هو المعتمد.", "مستوى اخترته أنت."],
        ["تأتي مرحلتك من بياناتك. إن شعرت أنك في مرحلة أخرى فالمسها: اختيارك هو المعتمد.", "اخترت المرحلة {n}. وفق بياناتك أنت في {x}.", "استخدم مرحلة بياناتي", "وفق بياناتك", "المخيم {n}", "القمة"]),
 "hi": (["आपने चुना", "आपने स्तर {n} चुना। आपके आँकड़ों के अनुसार आप स्तर {m} ({x}) पर हैं।", "मेरे आँकड़ों वाला स्तर", "आपका स्तर आपके आँकड़ों से आता है। अगर लगे कि आप कहीं और हैं, तो उस स्तर को छुएँ: आपकी पसंद मान्य होगी।", "स्तर आपने चुना।"],
        ["आपका चरण आपके आँकड़ों से आता है। अगर लगे कि आप किसी और चरण में हैं, तो उसे छुएँ: आपकी पसंद मान्य होगी।", "आपने चरण {n} चुना। आपके आँकड़ों के अनुसार आप {x} पर हैं।", "मेरे आँकड़ों वाला चरण", "आपके आँकड़ों के अनुसार", "शिविर {n}", "शिखर"]),
 "ru": (["Выбрано вами", "Вы выбрали уровень {n}. По вашим данным вы на уровне {m} ({x}).", "Взять уровень из данных", "Уровень берётся из ваших данных. Если чувствуете, что вы на другом, коснитесь его: решает ваш выбор.", "Уровень выбран вами."],
        ["Этап берётся из ваших данных. Если чувствуете, что вы на другом, коснитесь его: решает ваш выбор.", "Вы выбрали этап {n}. По вашим данным вы на этапе «{x}».", "Взять этап из данных", "По вашим данным", "лагерь {n}", "вершина"]),
}
if __name__ == "__main__":
    for k, (niv, eta) in T.items():
        assert len(niv) == len(NIVEL) and len(eta) == len(ETAPA), k
        p = os.path.join(BASE, "informe", k + ".json"); s = open(p, encoding="utf-8").read(); d = json.loads(s)
        assert json.dumps(d, ensure_ascii=False, indent=0) == s.rstrip("\n"), "formato " + p
        d.update(dict(zip(NIVEL, niv)))
        open(p, "w", encoding="utf-8").write(json.dumps(d, ensure_ascii=False, indent=0) + ("\n" if s.endswith("\n") else ""))
        p = os.path.join(BASE, "diagnostico", k + ".json"); s = open(p, encoding="utf-8").read(); d = json.loads(s)
        assert json.dumps(d, ensure_ascii=False, indent=1) == s.rstrip("\n"), "formato " + p
        d["ui"].update(dict(zip(ETAPA, eta)))
        open(p, "w", encoding="utf-8").write(json.dumps(d, ensure_ascii=False, indent=1) + ("\n" if s.endswith("\n") else ""))
    print("elegir nivel y etapa:", len(T), "idiomas")
