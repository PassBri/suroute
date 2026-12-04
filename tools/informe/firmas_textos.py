#!/usr/bin/env python3
"""Textos de «Firmas y nombre» de los informes («fir») en los 12 idiomas, en assets/informe/<idioma>.json.
Uso: python3 tools/informe/firmas_textos.py"""
import json, os, re

RAIZ = os.path.join(os.path.dirname(__file__), "..", "..", "app", "src", "main", "assets", "informe")
K = ["titulo", "ayuda", "nombre", "nombrePh", "elaboroRuta", "elaboroBru", "elaboroFin", "reviso", "revisoPh", "firmaReviso",
     "subir", "cambiar", "quitar", "sinFirma", "listo", "guardada", "error", "misFirmas", "titularInforme", "mensajeDia", "boton",
     "secRuta", "secBru", "secFin"]
T = {
"es": ["Firmas y nombre · {s}", "Salen en la portada y en el «Control de firmas» de los PDF de {s}. Suba una foto de su firma en papel blanco: el blanco se vuelve transparente.",
       "Su nombre completo (para todos los informes)", "Nombres y apellidos", "El senderista, dueño de Mi ruta", "El senderista, dueño de la Brújula", "El titular de las cuentas",
       "Revisó y acompañó (coach de vida)", "Nombre del coach (opcional)", "Firma de quien revisa", "Subir firma", "Cambiar", "Quitar", "Sin firma", "Listo", "Firma guardada",
       "No se pudo leer la imagen", "Mis firmas", "Titular del informe", "Mensaje del día", "Firmas y nombre", "Mi ruta", "Brújula 1·9·81", "Ascenso financiero"],
"en": ["Signatures and name · {s}", "They appear on the cover and in the «Signature control» of the {s} PDFs. Upload a photo of your signature on white paper: the white becomes transparent.",
       "Your full name (for all reports)", "First and last names", "The hiker, owner of My route", "The hiker, owner of the Compass", "The account holder",
       "Reviewed and supported by (life coach)", "Coach's name (optional)", "Reviewer's signature", "Upload signature", "Change", "Remove", "No signature", "Done", "Signature saved",
       "The image could not be read", "My signatures", "Report holder", "Message of the day", "Signatures and name", "My route", "Compass 1·9·81", "Financial Ascent"],
"pt": ["Assinaturas e nome · {s}", "Aparecem na capa e no «Controle de assinaturas» dos PDF de {s}. Envie uma foto da sua assinatura em papel branco: o branco fica transparente.",
       "Seu nome completo (para todos os relatórios)", "Nomes e sobrenomes", "O caminhante, dono de Minha rota", "O caminhante, dono da Bússola", "O titular das contas",
       "Revisou e acompanhou (coach de vida)", "Nome do coach (opcional)", "Assinatura de quem revisa", "Enviar assinatura", "Trocar", "Remover", "Sem assinatura", "Pronto", "Assinatura salva",
       "Não foi possível ler a imagem", "Minhas assinaturas", "Titular do relatório", "Mensagem do dia", "Assinaturas e nome", "Minha rota", "Bússola 1·9·81", "Ascensão financeira"],
"fr": ["Signatures et nom · {s}", "Elles figurent sur la couverture et dans le « Contrôle des signatures » des PDF de {s}. Téléversez une photo de votre signature sur papier blanc : le blanc devient transparent.",
       "Votre nom complet (pour tous les rapports)", "Prénoms et noms", "Le randonneur, propriétaire de Mon itinéraire", "Le randonneur, propriétaire de la Boussole", "Le titulaire des comptes",
       "Revu et accompagné par (coach de vie)", "Nom du coach (facultatif)", "Signature du réviseur", "Téléverser la signature", "Changer", "Retirer", "Sans signature", "Terminé", "Signature enregistrée",
       "Impossible de lire l'image", "Mes signatures", "Titulaire du rapport", "Message du jour", "Signatures et nom", "Mon itinéraire", "Boussole 1·9·81", "Ascension financière"],
"de": ["Unterschriften und Name · {s}", "Sie erscheinen auf dem Deckblatt und in der «Unterschriftenkontrolle» der PDFs von {s}. Lade ein Foto deiner Unterschrift auf weißem Papier hoch: Das Weiß wird transparent.",
       "Dein vollständiger Name (für alle Berichte)", "Vor- und Nachnamen", "Der Wanderer, Inhaber von Meine Route", "Der Wanderer, Inhaber des Kompasses", "Der Kontoinhaber",
       "Geprüft und begleitet von (Lebenscoach)", "Name des Coaches (optional)", "Unterschrift des Prüfers", "Unterschrift hochladen", "Ändern", "Entfernen", "Keine Unterschrift", "Fertig", "Unterschrift gespeichert",
       "Das Bild konnte nicht gelesen werden", "Meine Unterschriften", "Inhaber des Berichts", "Botschaft des Tages", "Unterschriften und Name", "Meine Route", "Kompass 1·9·81", "Finanzieller Aufstieg"],
"it": ["Firme e nome · {s}", "Compaiono in copertina e nel «Controllo delle firme» dei PDF di {s}. Carica una foto della tua firma su carta bianca: il bianco diventa trasparente.",
       "Il tuo nome completo (per tutti i rapporti)", "Nomi e cognomi", "L'escursionista, proprietario di Il mio percorso", "L'escursionista, proprietario della Bussola", "Il titolare dei conti",
       "Rivisto e accompagnato da (life coach)", "Nome del coach (facoltativo)", "Firma di chi rivede", "Carica la firma", "Cambia", "Rimuovi", "Senza firma", "Fatto", "Firma salvata",
       "Impossibile leggere l'immagine", "Le mie firme", "Titolare del rapporto", "Messaggio del giorno", "Firme e nome", "Il mio percorso", "Bussola 1·9·81", "Ascesa finanziaria"],
"zh": ["签名与姓名 · {s}", "它们会出现在{s}PDF 的封面和“签名控制”中。上传一张写在白纸上的签名照片：白色会变成透明。",
       "你的全名（用于所有报告）", "姓名", "徒步者，我的路线的主人", "徒步者，罗盘的主人", "账户持有人",
       "审核与陪伴（人生教练）", "教练姓名（可选）", "审核人签名", "上传签名", "更换", "移除", "未签名", "完成", "签名已保存",
       "无法读取图片", "我的签名", "报告持有人", "今日寄语", "签名与姓名", "我的路线", "罗盘 1·9·81", "财务攀登"],
"ja": ["署名と氏名 · {s}", "{s}の PDF の表紙と「署名管理」に表示されます。白い紙に書いた署名の写真をアップロードしてください。白い部分は透明になります。",
       "あなたのフルネーム（すべてのレポート用）", "氏名", "ハイカー、マイルートの持ち主", "ハイカー、コンパスの持ち主", "口座の名義人",
       "確認・伴走（ライフコーチ）", "コーチの名前（任意）", "確認者の署名", "署名をアップロード", "変更", "削除", "署名なし", "完了", "署名を保存しました",
       "画像を読み込めませんでした", "わたしの署名", "レポートの名義人", "今日のメッセージ", "署名と氏名", "マイルート", "コンパス 1·9·81", "ファイナンシャル登頂"],
"ko": ["서명과 이름 · {s}", "{s} PDF의 표지와 '서명 관리'에 나옵니다. 흰 종이에 한 서명 사진을 올리세요. 흰색은 투명해집니다.",
       "당신의 전체 이름(모든 보고서용)", "이름과 성", "등반자, 나의 경로의 주인", "등반자, 나침반의 주인", "계정 명의자",
       "검토 및 동행(라이프 코치)", "코치 이름(선택)", "검토자 서명", "서명 올리기", "바꾸기", "삭제", "서명 없음", "완료", "서명을 저장했습니다",
       "이미지를 읽을 수 없습니다", "나의 서명", "보고서 명의자", "오늘의 메시지", "서명과 이름", "나의 경로", "나침반 1·9·81", "재정 등반"],
"ar": ["التوقيعات والاسم · {s}", "تظهر على الغلاف وفي «سجل التوقيعات» في ملفات PDF الخاصة بـ{s}. حمّل صورة لتوقيعك على ورق أبيض: يصبح الأبيض شفافًا.",
       "اسمك الكامل (لكل التقارير)", "الأسماء والألقاب", "المتسلق، صاحب مساري", "المتسلق، صاحب البوصلة", "صاحب الحسابات",
       "راجعه ورافقه (مدرب حياة)", "اسم المدرب (اختياري)", "توقيع المراجع", "تحميل التوقيع", "تغيير", "إزالة", "بلا توقيع", "تم", "تم حفظ التوقيع",
       "تعذرت قراءة الصورة", "توقيعاتي", "صاحب التقرير", "رسالة اليوم", "التوقيعات والاسم", "مساري", "البوصلة 1·9·81", "الصعود المالي"],
"hi": ["हस्ताक्षर और नाम · {s}", "ये {s} के PDF के कवर और «हस्ताक्षर नियंत्रण» में आते हैं। सफ़ेद कागज़ पर किए अपने हस्ताक्षर की फ़ोटो अपलोड करें: सफ़ेद हिस्सा पारदर्शी हो जाता है।",
       "आपका पूरा नाम (सभी रिपोर्टों के लिए)", "नाम और उपनाम", "पर्वतारोही, मेरा मार्ग का मालिक", "पर्वतारोही, कम्पास का मालिक", "खातों का धारक",
       "समीक्षा और साथ (लाइफ़ कोच)", "कोच का नाम (वैकल्पिक)", "समीक्षक के हस्ताक्षर", "हस्ताक्षर अपलोड करें", "बदलें", "हटाएँ", "हस्ताक्षर नहीं", "हो गया", "हस्ताक्षर सहेजे गए",
       "छवि नहीं पढ़ी जा सकी", "मेरे हस्ताक्षर", "रिपोर्ट का धारक", "आज का संदेश", "हस्ताक्षर और नाम", "मेरा मार्ग", "कम्पास 1·9·81", "वित्तीय चढ़ाई"],
"ru": ["Подписи и имя · {s}", "Они появляются на обложке и в «Листе подписей» PDF раздела «{s}». Загрузите фото подписи на белой бумаге: белый фон станет прозрачным.",
       "Ваше полное имя (для всех отчётов)", "Имя и фамилия", "Путник, владелец «Моего маршрута»", "Путник, владелец Компаса", "Владелец счетов",
       "Проверил и сопровождал (лайф-коуч)", "Имя коуча (необязательно)", "Подпись проверяющего", "Загрузить подпись", "Изменить", "Удалить", "Без подписи", "Готово", "Подпись сохранена",
       "Не удалось прочитать изображение", "Мои подписи", "Владелец отчёта", "Послание дня", "Подписи и имя", "Мой маршрут", "Компас 1·9·81", "Финансовое восхождение"],
}
for lang, vals in T.items():
    assert len(vals) == len(K), (lang, len(vals))
    d = dict(zip(K, vals))
    for k in K:
        assert re.findall(r"\{\w+\}", d[k]) == re.findall(r"\{\w+\}", T["es"][K.index(k)]), (lang, k)
    p = os.path.join(RAIZ, f"{lang}.json")
    j = json.load(open(p, encoding="utf-8")); j["fir"] = d
    json.dump(j, open(p, "w", encoding="utf-8"), ensure_ascii=False, indent=0)
print("ok")
