"""Biblioteca de SuRoute: convierte los .docx de las obras (libros, guías, bonos y planificadores) en el paquete
privado que se sube al depósito «biblioteca» de Supabase, y en el catálogo y las muestras que sí son públicos.

Uso:
  python3 tools/obras.py <carpeta_docx> <carpeta_paquete>

<carpeta_docx> tiene los .docx con el nombre que dice CATALOGO (columna «archivo»). Salen:
  <carpeta_paquete>/obras/<id>.json     → la obra completa (PRIVADA: nunca va al repositorio)
  <carpeta_paquete>/pdf/<id>.pdf        → la versión para descargar: la sube Brian desde el panel con su propio PDF
                                          (exportado de Word); aquí solo se copia si se pasa --pdf-libreoffice
  app/src/main/assets/content/index.json → el catálogo (público): títulos, colecciones, número de secciones y campos
  app/src/main/assets/content/muestras/<id>.json → la primera sección de cada obra (pública: la muestra gratis)

Las respuestas que la gente ya escribió se guardan por el id de cada campo. Al cambiar de versión, cada campo y cada
sección nueva toma el id del campo o la sección de la versión anterior con el mismo texto (mismo tipo y misma
etiqueta), así que lo ya escrito sigue en su lugar; solo lo de verdad nuevo recibe un id nuevo.
"""
import json, os, re, sys, glob, subprocess, shutil, unicodedata
sys.path.insert(0, os.path.dirname(__file__))
from convert import convert   # noqa: E402

RAIZ = os.path.join(os.path.dirname(__file__), "..")
CONTENIDO = os.path.join(RAIZ, "app", "src", "main", "assets", "content")

# id, archivo, título, subtítulo, colección, orden, tipo ("obra" se lee en la app; "imprimible" se descarga en PDF)
CATALOGO = [
    # Libros del Viaje Transformativo
    ("viaje_senderista", "L_viaje_senderista", "El viaje del senderista", "Deja de ponerte metas. Elige tu cumbre", "lecturas", 1, "obra"),
    ("mochila", "L_mochila", "Mochila", "Lo que cargas para subir tu propia montaña", "lecturas", 2, "obra"),
    ("cumbres", "L_cumbres", "Cumbres conquistadas", "Dieciséis vidas leídas con el Viaje Transformativo", "lecturas", 3, "obra"),
    ("propositivismo", "L_propositivismo", "Propositivismo episistémico", "Fundamentos filosóficos y pedagógicos de una educación con propósito", "lecturas", 4, "obra"),
    ("gota", "L_gota", "¿Qué habrá allá arriba?", "La gran aventura de una pequeña gota, del mar a la cumbre", "lecturas", 5, "obra"),
    # Serie Ascenso financiero
    ("fin_base", "F_base", "Base financiera", "Libro 1 · Fundamentos financieros", "finanzas", 11, "obra"),
    ("fin_camino", "F_camino", "Camino financiero", "Libro 2 · Generación de ingresos", "finanzas", 12, "obra"),
    ("fin_cargas", "F_cargas", "Cargas financieras", "Libro 3 · Transforma pasivos en activos", "finanzas", 13, "obra"),
    ("fin_brujula", "F_brujula", "Brújula financiera", "Libro 4 · Mentalidad financiera", "finanzas", 14, "obra"),
    ("fin_supervivencia", "F_supervivencia", "Supervivencia financiera", "Libro 5 · Estrategias de protección financiera", "finanzas", 15, "obra"),
    ("fin_cima", "F_cima", "Cima financiera", "Libro 6 · Indicadores financieros", "finanzas", 16, "obra"),
    ("fin_ascenso", "F_ascenso", "Ascenso financiero", "Libro 7 · Tu viaje financiero paso a paso", "finanzas", 17, "obra"),
    # Guías del método
    ("descubre", "G01_descubre", "Descubre tu Cumbre Personal", "Secuencia didáctica · 7 pasos", "ruta", 21, "obra"),
    ("seis_ejes", "G02_seis_ejes", "Los 6 Ejes de tu Cumbre", "Workbook didáctico", "ruta", 22, "obra"),
    ("viaje", "G02_viaje", "El Viaje Transformativo", "Guía de reflexión para las 7 fases", "ruta", 23, "obra"),
    ("diagnostico", "G03_diagnostico", "Diagnóstico Personal", "Antes de ascender, conócete a ti mismo", "ruta", 24, "obra"),
    ("confluencia", "G04_confluencia", "Confluencia", "Cómo integrar los 6 ejes", "ruta", 25, "obra"),
    ("portales", "G05_portales", "Portales y Transiciones", "Rituales para cruzar de fase", "ruta", 26, "obra"),
    ("proposito_valor", "G06_proposito", "Del Propósito al Valor", "Monetización ética de tu cumbre", "ruta", 27, "obra"),
    ("campamento", "G07_campamento", "Campamento Base", "Mentores, accountability y red de apoyo", "ruta", 28, "obra"),
    ("desde_cima", "G09_desde_cima", "Desde la Cima", "Celebrar, integrar y descender", "ruta", 29, "obra"),
    ("companero", "G11_companero", "Compañero de Ascenso", "Relaciones desde la plenitud", "ruta", 31, "obra"),
    ("caidas", "G12_caidas", "Guía de Caídas", "Aprender a leer la montaña", "ruta", 32, "obra"),
    ("kit", "G10_kit", "Kit de Emergencia", "7 herramientas de uso diario", "herramientas", 33, "obra"),
    ("niebla", "G13_niebla", "Cuando te pierdes en la niebla", "8 protocolos de reorientación", "herramientas", 34, "obra"),
    ("facilitadores", "G08_facilitadores", "Manual para Facilitadores", "Talleres, dinámicas y certificación", "facilitador", 40, "obra"),
    # Bonos
    ("bono_indicadores", "B_bono1", "Banco de Indicadores", "Bono 1 · 150 indicadores por eje", "bonos", 51, "obra"),
    ("bono_metas", "B_bono2", "Banco de Metas", "Bono 2 · 80+ metas para adaptar", "bonos", 52, "obra"),
    ("bono_confluencia", "B_bono3", "Plantillas de Confluencia", "Bono 3 · 10 proyectos multi-eje", "bonos", 53, "obra"),
    ("bono_cierre", "B_bono4", "Checklist de Cierre Mensual", "Bono 4 · 20-30 minutos al mes", "bonos", 54, "obra"),
    ("bono_acciones", "B_boom5", "Banco de Acciones Multi-Eje", "Bono 5 · 200+ acciones que activan varios ejes", "bonos", 55, "obra"),
    ("bono_anti_abandono", "B_boom6", "Sistema Anti-Abandono", "Bono 6 · Protocolos de recuperación", "bonos", 56, "obra"),
    ("bono_evidencias", "B_boom7", "Kit de Evidencias", "Bono 7 · Sistema de progreso visible", "bonos", 57, "obra"),
    ("reto_7_dias", "B_boom1", "Reto de 7 días: recupera el control", "De caos a claridad en una semana", "bonos", 58, "obra"),
    ("diagnostico_6_ejes", "B_boom2b", "Diagnóstico 6 Ejes", "Ubícate en el camino en 10 minutos", "bonos", 59, "obra"),
    ("biblioteca_rutas", "B_boom3", "Biblioteca de Rutas", "12 rutas listas para usar", "bonos", 60, "obra"),
    ("bloques_impacto", "B_boom4", "Bloques de Alto Impacto", "Time-blocking y regla 3×3", "bonos", 61, "obra"),
    # Planificadores para imprimir (carta, 21,59 × 27,94 cm)
    ("plan_5_anos", "P1_cinco_anos", "Planificador 5 años", "Para imprimir · tamaño carta", "planificadores", 71, "imprimible"),
    ("plan_anual", "P2_plan_anual", "Planificador anual", "Para imprimir · tamaño carta", "planificadores", 72, "imprimible"),
    ("plan_diario", "P3_diario", "Planificador diario", "Para imprimir · tamaño carta", "planificadores", 73, "imprimible"),
    ("plan_caminos", "P4_caminos", "Caminos: hábitos", "Para imprimir · tamaño carta", "planificadores", 74, "imprimible"),
    ("plan_terreno", "P5_terreno", "Terreno económico", "Para imprimir · tamaño carta", "planificadores", 75, "imprimible"),
    ("plan_racion", "P6_racion", "Ración de marcha", "Para imprimir · tamaño carta", "planificadores", 76, "imprimible"),
]
# Obras que ya estaban en la app y no llegaron en .docx nuevo: se conservan tal cual (pasan al paquete privado).
# «0. Planificador 5 años» llegó con el mismo contenido de «Descubre tu Cumbre Personal»: el cierre del planificador
# que ya estaba (curado a mano) se conserva.
CONSERVADAS = {"ebook": ("lecturas", 6), "teoria": ("lecturas", 7), "planificador_cierre": ("herramientas", 30)}
CON_ID = ("prompt", "scale", "check", "choice", "inputTable")


def norm(s):
    s = unicodedata.normalize("NFKD", str(s or "")).encode("ascii", "ignore").decode().lower()
    return re.sub(r"[^a-z0-9]+", " ", s).strip()


def campos(bloques):
    for b in bloques:
        if b["type"] == "callout":
            yield from campos(b.get("blocks", []))
        elif b["type"] in CON_ID:
            yield b


def clave(b):
    return b["type"] + "|" + norm(b.get("title", "")) + "|" + norm(b.get("label") or " ".join(b.get("headers", [])) + " ".join(b.get("rowLabels", [])))


def conservar_ids(nueva, vieja):
    """Da a cada campo y sección de la versión nueva el id que tenía en la vieja (mismo texto); el resto, uno nuevo."""
    if not vieja:
        return 0
    usados = set()
    viejos = {}
    for b in (x for s in vieja.get("sections", []) for x in campos(s["blocks"])):
        viejos.setdefault(clave(b), []).append(b["id"])
    sec_viejas = {}
    for s in vieja.get("sections", []):
        sec_viejas.setdefault(norm(s["title"]), []).append(s["id"])
    conservados = 0
    todos = [b for s in nueva["sections"] for b in campos(s["blocks"])]
    for b in todos:
        l = viejos.get(clave(b))
        if l:
            b["id"] = l.pop(0); usados.add(b["id"]); conservados += 1
    # los que no coinciden: un id que no choque con ninguno de antes (lo escrito en un campo que ya no existe no se cruza)
    antes = {x["id"] for s in vieja.get("sections", []) for x in campos(s["blocks"])}
    n = 0
    for b in todos:
        if b["id"] in usados:
            continue
        while True:
            n += 1
            nid = f'{nueva["id"]}.v{n}'
            if nid not in antes and nid not in usados:
                break
        b["id"] = nid; usados.add(nid)
    secs_usadas, antes_s = set(), {s["id"] for s in vieja.get("sections", [])}
    for s in nueva["sections"]:
        l = sec_viejas.get(norm(s["title"]))
        if l:
            s["id"] = l.pop(0); secs_usadas.add(s["id"])
    n = 0
    for s in nueva["sections"]:
        if s["id"] in secs_usadas:
            continue
        while True:
            n += 1
            nid = f'{nueva["id"]}.s{n}'
            if nid not in antes_s and nid not in secs_usadas:
                break
        s["id"] = nid; secs_usadas.add(nid)
    return conservados


def firma(d):
    """Por ahora el título «Doctor en Educación» no se muestra en nada público: se quita de las líneas de firma del
    autor (no de lo que cuenta la historia). Brian lo puede volver a poner con el editor de la biblioteca."""
    def limpiar(t):
        t = re.sub(r"^Doctor en Educación\.\s*", "", t)
        return re.sub(r"Doctor en Educación,\s*(m)", lambda m: m.group(1).upper(), t)
    for s in d["sections"]:
        for b in s["blocks"]:
            if b.get("type") in ("paragraph", "quote") and b.get("text", "").strip() != "Doctor en Educación.":
                b["text"] = limpiar(b["text"])
        s["blocks"] = [b for b in s["blocks"] if not (b.get("type") == "paragraph" and b.get("text", "").strip() == "Doctor en Educación.")]


def contar(bloques):
    return sum(1 for _ in campos(bloques))


def muestra(d):
    """La parte gratis: las primeras secciones hasta unas 6.000 letras (la portada y los créditos casi no cuentan),
    como mucho 3 y nunca la obra entera (si tiene más de una sección)."""
    secs = d["sections"]
    tomar, letras = 0, 0
    while tomar < len(secs) and tomar < 3 and letras < 6000:
        letras += sum(len(b.get("text", "") or b.get("label", "")) for b in secs[tomar]["blocks"]); tomar += 1
    tomar = min(tomar, max(1, -(-len(secs) // 3)))   # como mucho un tercio de las secciones
    if len(secs) == 1:   # obra de una sola sección: solo su primer tercio
        s0 = dict(secs[0]); s0["blocks"] = s0["blocks"][:max(3, len(s0["blocks"]) // 3)]
        return {k: v for k, v in d.items() if k != "sections"} | {"sections": [s0], "muestra": True, "total": 1}
    return {k: v for k, v in d.items() if k != "sections"} | {"sections": secs[:tomar], "muestra": True, "total": len(secs)}


def sin_marcadores(docx, destino):
    """Quita el texto de muestra de los controles de contenido de Word («Espacio para el texto»): en Word no se
    imprime, pero LibreOffice sí lo pinta."""
    import zipfile
    W = "{http://schemas.openxmlformats.org/wordprocessingml/2006/main}"
    from lxml import etree
    with zipfile.ZipFile(docx) as zi, zipfile.ZipFile(destino, "w", zipfile.ZIP_DEFLATED) as zo:
        for item in zi.infolist():
            data = zi.read(item.filename)
            if item.filename.startswith("word/") and item.filename.endswith(".xml") and b"showingPlcHdr" in data:
                raiz = etree.fromstring(data)
                for sdt in raiz.iter(W + "sdt"):
                    if sdt.find(W + "sdtPr/" + W + "showingPlcHdr") is not None:
                        for t in sdt.iter(W + "t"):
                            t.text = ""
                data = etree.tostring(raiz, xml_declaration=True, encoding="UTF-8", standalone=True)
            zo.writestr(item, data)


def pdf(docx, salida):
    """Los planificadores: el .docx a PDF con LibreOffice. Es una versión de respaldo: la mejor es la que Brian
    exporta desde Word (Archivo › Guardar como › PDF) y sube con «Reemplazar PDF» en el editor de la biblioteca."""
    tmp = os.path.join(os.path.dirname(salida), "_tmp")
    os.makedirs(tmp, exist_ok=True)
    limpio = os.path.join(tmp, os.path.basename(docx))
    sin_marcadores(docx, limpio)
    docx = limpio
    subprocess.run(["soffice", "--headless", "--convert-to", "pdf", "--outdir", tmp, docx], check=True, capture_output=True, timeout=900)
    shutil.move(os.path.join(tmp, os.path.splitext(os.path.basename(docx))[0] + ".pdf"), salida)
    shutil.rmtree(tmp, ignore_errors=True)


if __name__ == "__main__":
    src, out = sys.argv[1], sys.argv[2]
    solo = set(sys.argv[3].split(",")) if len(sys.argv) > 3 and not sys.argv[3].startswith("--") else None
    os.makedirs(os.path.join(out, "obras"), exist_ok=True)
    os.makedirs(os.path.join(out, "pdf"), exist_ok=True)
    os.makedirs(os.path.join(CONTENIDO, "muestras"), exist_ok=True)
    indice = []
    for wid, archivo, titulo, sub, col, orden, tipo in CATALOGO:
        meta = {"id": wid, "title": titulo, "subtitle": sub, "category": col, "order": orden, "kind": tipo}
        ruta = os.path.join(src, archivo + ".docx")
        if tipo == "imprimible":
            destino = os.path.join(out, "pdf", wid + ".pdf")
            if "--pdf-libreoffice" in sys.argv and (solo is None or wid in solo) and os.path.exists(ruta):
                pdf(ruta, destino)
            mb = round(os.path.getsize(destino) / 1e6, 1) if os.path.exists(destino) else None
            indice.append(meta | {"sections": 0, "inputs": 0, "mb": mb, "pdf": mb is not None, "lectura": False})
            print(f"{wid:20s} PDF {mb if mb else 'pendiente: Brian lo sube desde el panel'}")
            continue
        destino = os.path.join(out, "obras", wid + ".json")
        if solo is None or wid in solo:
            d = convert(ruta, meta, negritas=True)
            d.update(meta)
            vieja_p = os.path.join(CONTENIDO, wid + ".json")
            vieja = json.load(open(vieja_p, encoding="utf-8")) if os.path.exists(vieja_p) else None
            # «Tu práctica» (los ejercicios con la app que se escribieron a mano para la versión anterior) se conserva
            # al final si la versión nueva no la trae, con sus mismos ids: lo que la gente escribió sigue ahí.
            for s_v in (vieja or {}).get("sections", []):
                if norm(s_v["title"]) == "tu practica" and not any(norm(x["title"]) == "tu practica" for x in d["sections"]):
                    d["sections"].append(json.loads(json.dumps(s_v)))
            n = conservar_ids(d, vieja)
            firma(d)
            d["version"] = (vieja or {}).get("version", 1) + (1 if vieja else 0)
            json.dump(d, open(destino, "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
            print(f"{wid:20s} secciones={len(d['sections']):3d} campos={sum(contar(s['blocks']) for s in d['sections']):4d} ids conservados={n} {round(os.path.getsize(destino)/1e3)} KB")
        d = json.load(open(destino, encoding="utf-8"))
        json.dump(muestra(d), open(os.path.join(CONTENIDO, "muestras", wid + ".json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
        tiene_pdf = os.path.exists(os.path.join(out, "pdf", wid + ".pdf"))
        indice.append(meta | {"sections": len(d["sections"]), "inputs": sum(contar(s["blocks"]) for s in d["sections"]), "pdf": tiene_pdf, "lectura": True})
    for wid, (col, orden) in CONSERVADAS.items():
        d = json.load(open(os.path.join(CONTENIDO, wid + ".json"), encoding="utf-8"))
        d.update({"category": col, "order": orden, "kind": "obra"})
        firma(d)
        json.dump(d, open(os.path.join(out, "obras", wid + ".json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
        json.dump(muestra(d), open(os.path.join(CONTENIDO, "muestras", wid + ".json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
        indice.append({k: d[k] for k in ("id", "title", "subtitle")} | {"category": col, "order": orden, "kind": "obra", "lectura": True,
                      "pdf": os.path.exists(os.path.join(out, "pdf", wid + ".pdf")),
                      "sections": len(d["sections"]), "inputs": sum(contar(s["blocks"]) for s in d["sections"])})
    # «enApp»: la obra completa todavía viene dentro de la app (transición, hasta subir el paquete al depósito privado)
    for i in indice:
        i["enApp"] = os.path.exists(os.path.join(CONTENIDO, i["id"] + ".json"))
    indice.sort(key=lambda i: i["order"])
    json.dump(indice, open(os.path.join(out, "index.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    print(len(indice), "obras en el catálogo →", out)
