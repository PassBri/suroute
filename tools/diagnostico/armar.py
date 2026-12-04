#!/usr/bin/env python3
"""Arma app/src/main/assets/diagnostico/<lang>.json a partir de es.json (estructura)
y tools/diagnostico/<lang>.json (solo textos). Verifica que los {vars} coincidan.
Uso: python3 tools/diagnostico/armar.py en pt fr ..."""
import json, re, sys, copy, pathlib
R = pathlib.Path(__file__).resolve().parents[2]
ASSETS = R / 'app/src/main/assets/diagnostico'
VAR = re.compile(r'\{(\w+)\}')
errores = []

def vars_de(s): return sorted(set(VAR.findall(s))) if isinstance(s, str) else []

def chk(ruta, es, tr):
    if isinstance(es, str):
        if not isinstance(tr, str): errores.append(f'{ruta}: falta texto'); return
        if vars_de(es) != vars_de(tr): errores.append(f'{ruta}: vars {vars_de(es)} != {vars_de(tr)}')
    elif isinstance(es, list):
        if not isinstance(tr, list) or len(es) != len(tr): errores.append(f'{ruta}: largo distinto'); return
        for i, (a, b) in enumerate(zip(es, tr)): chk(f'{ruta}[{i}]', a, b)
    elif isinstance(es, dict):
        if not isinstance(tr, dict): errores.append(f'{ruta}: no es objeto'); return
        for k in es:
            if k not in tr: errores.append(f'{ruta}.{k}: falta'); continue
            chk(f'{ruta}.{k}', es[k], tr[k])

def armar(lang):
    es = json.load(open(ASSETS / 'es.json'))
    t = json.load(open(R / 'tools/diagnostico' / f'{lang}.json'))
    out = copy.deepcopy(es)
    for k in ['niveles','nivelesPlural','dims','etapas','resumenNivel','topes','glosario','metodos','metodosLargo','estados','metasEstado','ui','dimsCorto']:
        chk(f'{lang}.{k}', es[k], t[k]); out[k] = t[k]
    for e in out['estrategias']:
        v = t['estrategias'][e['id']]
        src = [e['titulo'], e['fuente'], e['por'], e['pasos'], e['mide']]
        chk(f"{lang}.estrategias.{e['id']}", src, v)
        e['titulo'], e['fuente'], e['por'], e['pasos'], e['mide'] = v
    for c in out['compromisos']:
        v = t['compromisos'][c['id']]
        chk(f"{lang}.compromisos.{c['id']}", [c['texto'], c['frec'], c['meta']], v)
        c['texto'], c['frec'], c['meta'] = v
    for s in out['estres']:
        v = t['estres'][s['id']]; chk(f"{lang}.estres.{s['id']}", s['titulo'], v); s['titulo'] = v
    for clave, f in out['fichas'].items():
        v = t['fichas'][clave]
        if len(v[3]) != len(f['rub']): errores.append(f'{lang}.fichas.{clave}: rúbrica distinta')
        f['que'], f['para'], f['formula'] = v[0], v[1], v[2]
        f['rub'] = [[r[0], x[0], x[1]] for r, x in zip(f['rub'], v[3])]
        if 'nota' in f:
            if len(v) < 5: errores.append(f'{lang}.fichas.{clave}: falta nota')
            else: f['nota'] = v[4]
    return out

for lang in sys.argv[1:]:
    n = len(errores); out = armar(lang)
    if len(errores) == n:
        json.dump(out, open(ASSETS / f'{lang}.json', 'w'), ensure_ascii=False, separators=(',', ':'))
        print('OK:', lang)
for e in errores: print('ERROR', e)
sys.exit(1 if errores else 0)
