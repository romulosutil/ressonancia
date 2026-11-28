"""T.3-candidato: metas do D1 (secao 2) e guardas, calculadas dos CSV do harness PT3.

Uso: python -I -X utf8 metas.py <dir-csv> <variante[,variante...]> [--noise-dir <dir-ruido>] [--probe <dir-sonda>] [--baseline T2] [--json saida.json]
     [--regua antiga|revisada]

- --regua antiga (padrao): 29 metas, P6 = G1-G6 e >= 21 de 29.
- --regua revisada: 23 metas (sem A2, A4, B2, B3, D3, D4, retiradas por decisao do autor: nao responderam a numero em nenhum braco medido),
  P6 = G1-G6 e >= 17 de 23. As faixas de cada meta nao mudam. As 6 retiradas continuam na tabela (marcadas "(fora)") como informacao.
  A contagem da outra regua tambem e impressa, para comparacao.

- <dir-csv>/combats_<v>.csv e adventures_<v>.csv: matriz padrao (14 pares, 2 rotas, 2 fogueiras) + opcionalmente o par `coopnb+coopnb`
  (so usado em C6; fora das agregacoes "todos os pares").
- --noise-dir: mesmo formato com sufixo `_noise0.2` (C3).
- --probe: <dir>/probe_<v>.json escrito pelo EnemyPressureProbeTest (B4, D1-D4). Sem ele essas metas ficam "n/m" (nao medidas).
Tudo e calculado aqui; nada e estimado. Intervalos: Wilson 95% para proporcoes, +-1,96*EP para medias pareadas.
"""
import csv, sys, os, json, math, statistics as st, collections

sys.stdout.reconfigure(encoding="utf-8")

PAIRS14 = ['bot+bot', 'nov+nov', 'nov+bot', 'bot+nov', 'coop+coop', 'ego+ego', 'coop+ego', 'ego+coop', 'caut+caut', 'coop+bot', 'bot+coop', 'nov+coop', 'caut+nov', 'ego+bot']
COMP = ['bot+bot', 'coop+coop', 'caut+caut', 'coop+bot', 'bot+coop']
EGO = ['ego+ego', 'ego+bot', 'coop+ego', 'ego+coop']
CARE = ['nov+nov', 'nov+bot', 'nov+coop', 'caut+nov']
INT_COLS = ('turns', 'hpLossR', 'hpLossI', 'dmgR', 'dmgI', 'resDmg', 'falls', 'uUsedR', 'bossCancels', 'bossLockMax', 'attempt', 'endHpR', 'endHpI',
            'juizoAnn', 'juizoExec', 'juizoCan', 't1Alive', 't1NoDmg', 't4Alive', 't4NoDmg', 'kaelP1Exec', 'kaelP2Exec', 'furiaExec', 'rawRecvR', 'rawRecvI', 'tgtRepeat', 'tgtPairs')
NEW_COLS = ('impetoR', 'promoFromSilver', 'guardRemoved', 'investidaPlayed', 'promoInvalid', 'promos', 'elo')   # T.3-cand2; ausentes nos CSV antigos -> 0


def heal_of(v):
    """Cura da Ponte do braco (para F2): 10 nos bracos com M8a/b (e nos derivados do candidato), 20 nos demais."""
    return 10 if (v.startswith('T3') or v.startswith('V2') or v.startswith('V3') or v.startswith('V4') or v.startswith('RES') or v.startswith('LAD') or v in ('OAT-M8ab', 'OAT-M8')) else 20


def load(d, v, tag=''):
    C = list(csv.DictReader(open(os.path.join(d, f'combats_{v}{tag}.csv'), encoding='utf-8')))
    A = list(csv.DictReader(open(os.path.join(d, f'adventures_{v}{tag}.csv'), encoding='utf-8')))
    for c in C:
        for k in INT_COLS:
            c[k] = int(c[k])
        for k in NEW_COLS:
            c[k] = int(c.get(k) or 0)
        c['firstUsedR'] = int(c['firstUsedR']) if c.get('firstUsedR') else None
        c['hp'] = c['hpLossR'] + c['hpLossI']
    for a in A:
        for k in ('encAttempts', 'kaelAttempts', 'totalTurns', 'hpRAfterEnc', 'hpIAfterEnc'):
            a[k] = int(a[k])
    return C, A


def wilson(k, n, z=1.96):
    if n == 0:
        return (float('nan'), float('nan'))
    p = k / n
    den = 1 + z * z / n
    c = (p + z * z / (2 * n)) / den
    h = z * math.sqrt(p * (1 - p) / n + z * z / (4 * n * n)) / den
    return (100 * (c - h), 100 * (c + h))


def pc(k, n, ci=False):
    if n == 0:
        return 'n/d'
    s = f'{100 * k / n:.2f}%'
    if ci:
        lo, hi = wilson(k, n)
        s += f' [{lo:.2f}; {hi:.2f}]'
    return s


def q(xs, p):
    s = sorted(xs)
    return s[int((len(s) - 1) * p)] if s else float('nan')


def pair_delta(C, a, b):
    """Kael, 1a tentativa, mesmas (seed, rota, fogueira): media/EP de turnos e de Vida perdida de A-B, e % de seeds mais rapido/lento."""
    ka = {(c['seed'], c['route'], c['camp']): c for c in C if c['pair'] == a and c['node'] == 'kael' and c['attempt'] == 1}
    kb = {(c['seed'], c['route'], c['camp']): c for c in C if c['pair'] == b and c['node'] == 'kael' and c['attempt'] == 1}
    ks = sorted(ka.keys() & kb.keys())
    if not ks:
        return None
    dt = [ka[k]['turns'] - kb[k]['turns'] for k in ks]
    dh = [ka[k]['hp'] - kb[k]['hp'] for k in ks]
    se = lambda xs: (st.stdev(xs) / math.sqrt(len(xs))) if len(xs) > 1 else float('nan')
    return dict(n=len(ks), dt=st.mean(dt), dt_se=se(dt), faster=sum(x < 0 for x in dt) / len(ks), slower=sum(x > 0 for x in dt) / len(ks), dh=st.mean(dh), dh_se=se(dh))


def metrics(d, v, noise_dir=None, probe_dir=None):
    C, A = load(d, v)
    Cm = [c for c in C if c['pair'] in PAIRS14]
    Am = [a for a in A if a['pair'] in PAIRS14]
    e1 = [c for c in Cm if c['node'] == 'enc' and c['attempt'] == 1]
    k1 = [c for c in Cm if c['node'] == 'kael' and c['attempt'] == 1]
    by = lambda rows, pairs: [c for c in rows if c['pair'] in pairs]
    one = lambda rows, p: [c for c in rows if c['pair'] == p]
    loss = lambda rows: sum(c['outcome'] != 'V' for c in rows)
    M = {'v': v, 'nAdv': len(Am), 'nK1': len(k1), 'nE1': len(e1)}
    # ---- A ----
    nn = one(k1, 'nov+nov')
    M['A1'] = (loss(nn), len(nn))
    M['A2'] = {p: (loss(one(k1, p)), len(one(k1, p))) for p in ('nov+coop', 'nov+bot', 'caut+nov')}
    M['A3'] = (loss(by(k1, COMP)), len(by(k1, COMP)))
    eg = by(k1, EGO)
    M['A4'] = dict(fall=(sum(c['falls'] > 0 for c in eg), len(eg)), loss=(loss(eg), len(eg)))
    M['A5'] = (sum(c['falls'] > 0 for c in k1), len(k1))
    M['A5comp'] = (sum(c['falls'] > 0 for c in by(k1, COMP)), len(by(k1, COMP)))
    hp = lambda p: st.mean(c['hp'] for c in one(k1, p))
    M['A6'] = {p: hp(p) for p in ('bot+bot', 'coop+coop', 'ego+ego', 'nov+nov')}
    M['A7'] = (sum(a['completed'] != 'true' for a in Am), len(Am))
    M['A8'] = dict(defeats=sum(c['outcome'] == 'D' for c in Cm if c['node'] == 'enc'), fall=(sum(c['falls'] > 0 for c in e1), len(e1)),
                   hp_bot=st.mean(c['hp'] for c in one(e1, 'bot+bot')), hp_nov=st.mean(c['hp'] for c in one(e1, 'nov+nov')))
    # ---- B ----
    tm = lambda rows: [c['turns'] for c in rows]
    cp = by(k1, COMP)
    M['B1'] = dict(comp_med=st.median(tm(cp)), comp_p10=q(tm(cp), .1), comp_p90=q(tm(cp), .9), nov_med=st.median(tm(nn)), nov_p90=q(tm(nn), .9),
                   all_med=st.median(tm(k1)))
    M['B2'] = dict(all=(sum(c['furiaExec'] > 0 for c in k1), len(k1)), comp=(sum(c['furiaExec'] > 0 for c in cp), len(cp)),
                   slow=(sum(c['furiaExec'] > 0 for c in by(k1, ['nov+nov', 'nov+coop', 'caut+nov', 'nov+bot', 'bot+nov'])), len(by(k1, ['nov+nov', 'nov+coop', 'caut+nov', 'nov+bot', 'bot+nov']))))
    M['B3'] = (sum(c['kaelP2Exec'] >= 2 for c in k1), len(k1))
    M['B4h'] = (sum(c['t4NoDmg'] for c in k1), sum(c['t4Alive'] for c in k1))      # harness: todos os pares
    M['B4h_bot'] = (sum(c['t4NoDmg'] for c in one(k1, 'bot+bot')), sum(c['t4Alive'] for c in one(k1, 'bot+bot')))
    M['Juizo'] = dict(ann=sum(c['juizoAnn'] for c in k1), exe=sum(c['juizoExec'] for c in k1), can=sum(c['juizoCan'] for c in k1))
    M['B5'] = (sum(c['bossCancels'] for c in k1), sum(c['turns'] for c in k1))
    M['B6'] = hp('ego+ego') - hp('caut+caut')
    M['B7'] = sum(c['bossLockMax'] >= 3 for c in k1)
    # ---- C ----
    M['C1'] = pair_delta(Cm, 'coop+coop', 'ego+ego')
    M['C4'] = M['C1']['dh']
    M['C5'] = {p: pair_delta(Cm, p, 'ego+ego') for p in ('coop+ego', 'ego+coop')}
    nb = [c for c in C if c['pair'] == 'coopnb+coopnb']
    M['C6'] = pair_delta(C, 'coopnb+coopnb', 'coop+coop') if nb else None
    resfrac = lambda rows: sum(c['resDmg'] for c in rows) / max(1, sum(c['dmgR'] + c['dmgI'] + c['resDmg'] for c in rows))
    M['C7'] = dict(coop=resfrac(one(k1, 'coop+coop')), all=resfrac(k1))
    M['res_use'] = {p: (sum(c['resonance'] == 'true' for c in one(k1, p)), len(one(k1, p))) for p in ('coop+coop', 'ego+ego', 'nov+nov')}
    if noise_dir and os.path.exists(os.path.join(noise_dir, f'combats_{v}_noise0.2.csv')):
        Cn, An = load(noise_dir, v, '_noise0.2')
        Cn = [c for c in Cn if c['pair'] in PAIRS14]
        M['C3'] = pair_delta(Cn, 'coop+coop', 'ego+ego')
        kn = [c for c in Cn if c['node'] == 'kael' and c['attempt'] == 1]
        M['noise'] = dict(nov_loss=(loss(one(kn, 'nov+nov')), len(one(kn, 'nov+nov'))), nov_fall=(sum(c['falls'] > 0 for c in one(kn, 'nov+nov')), len(one(kn, 'nov+nov'))),
                          comp_loss=(loss(by(kn, COMP)), len(by(kn, COMP))), all_fall=(sum(c['falls'] > 0 for c in kn), len(kn)),
                          incomplete=(sum(a['completed'] != 'true' for a in An if a['pair'] in PAIRS14), len([a for a in An if a['pair'] in PAIRS14])))
    # ---- E (T.3-cand2; fora da contagem das 29 metas) ----
    cc = [c for c in C if c['pair'] == 'coop+coop']
    nnall = [c for c in Cm if c['pair'] == 'nov+nov']
    bbk = one(k1, 'bot+bot')
    fu = [c['firstUsedR'] for c in bbk if c['firstUsedR'] is not None]
    fu_enc = [c['firstUsedR'] for c in one(e1, 'bot+bot') if c['firstUsedR'] is not None]
    M['E1'] = dict(nov=(sum(c['uUsedR'] > 0 for c in nn), len(nn)), nov_enc=(sum(c['uUsedR'] > 0 for c in one(e1, 'nov+nov')), len(one(e1, 'nov+nov'))),
                   bot=(sum(c['uUsedR'] > 0 for c in bbk), len(bbk)), fu_n=len(fu), fu_mean=(st.mean(fu) if fu else float('nan')), fu_min=(min(fu) if fu else None),
                   fu_lt4=sum(x < 4 for x in fu), fu_enc_mean=(st.mean(fu_enc) if fu_enc else float('nan')),
                   impeto_per_fight=(sum(c['impetoR'] for c in bbk) / len(bbk) if bbk else 0))
    M['E2'] = dict(dt=pair_delta(C, 'coopne+coopne', 'coop+coop'), inv_kael=(sum(c['promoInvalid'] for c in cc if c['node'] == 'kael'), len([c for c in cc if c['node'] == 'kael'])),
                   inv_all=(sum(c['promoInvalid'] for c in cc), len(cc)), promos=sum(c['promos'] for c in cc) / max(1, len(cc)), elo=sum(c['elo'] for c in cc) / max(1, len(cc)),
                   from_silver=sum(c['promoFromSilver'] for c in cc) / max(1, len(cc)))
    M['E3'] = dict(dt=pair_delta(C, 'coopni+coopni', 'coop+coop'), inv_played=sum(c['investidaPlayed'] for c in cc) / max(1, len(cc)),
                   guard_removed=sum(c['guardRemoved'] for c in cc) / max(1, len(cc)))
    # ---- F ----
    heal = heal_of(v)
    ok = [a for a in Am if a['hpRAfterEnc'] >= 0]
    M['F2'] = (sum(80 - a['hpRAfterEnc'] <= heal and 60 - a['hpIAfterEnc'] <= heal for a in ok), len(ok))
    kk = {(c['pair'], c['seed'], c['route'], c['camp']): c for c in k1}
    dt, dh = [], []
    for (p, s, r, cm), c in kk.items():
        if cm == 'descansar' and (p, s, r, 'ponte') in kk:
            o = kk[(p, s, r, 'ponte')]
            dt.append(o['turns'] - c['turns']); dh.append(o['hp'] - c['hp'])
    M['F1'] = dict(n=len(dt), dt=st.mean(dt), se=st.stdev(dt) / math.sqrt(len(dt)), faster=sum(x < 0 for x in dt) / len(dt), slower=sum(x > 0 for x in dt) / len(dt), dh=st.mean(dh))
    M['F3'] = {cm: sum(c['outcome'] != 'V' for c in Cm if c['node'] == 'kael' and c['camp'] == cm) for cm in ('descansar', 'ponte')}
    bb = one(k1, 'bot+bot')
    M['F4'] = st.mean(c['hp'] for c in bb if c['route'] == 'rastros') - st.mean(c['hp'] for c in bb if c['route'] == 'vila')
    # ---- G ----
    M['G1'] = (loss(by(k1, COMP)), len(by(k1, COMP)), sum(c['outcome'] == 'D' for c in by(Cm, COMP)))
    M['G2'] = dict(timeouts=sum(c['outcome'] == 'T' for c in Cm), lock3=M['B7'])
    M['G4'] = dict(res=M['C7']['coop'], u=(sum(c['uUsedR'] > 0 for c in one(k1, 'bot+bot')), len(one(k1, 'bot+bot'))))
    M['G6'] = dict(fall=M['A8']['fall'], t34=(sum(3 <= c['turns'] <= 4 for c in e1), len(e1)))
    M['enc'] = dict(med=st.median(tm(e1)), dist=dict(sorted(collections.Counter(tm(e1)).items())))
    M['kdist'] = dict(sorted(collections.Counter(tm(k1)).items()))
    M['retries'] = dict(ge1=sum((a['encAttempts'] - 1) + max(0, a['kaelAttempts'] - 1) >= 1 for a in Am), ge2=sum((a['encAttempts'] - 1) + max(0, a['kaelAttempts'] - 1) >= 2 for a in Am))
    if probe_dir and os.path.exists(os.path.join(probe_dir, f'probe_{v}.json')):
        M['probe'] = json.load(open(os.path.join(probe_dir, f'probe_{v}.json'), encoding='utf-8'))
    return M


def frac(t):
    return t[0] / t[1] if t[1] else float('nan')


def evaluate(M, base=None):
    """Cada meta -> (ok|None, texto medido, alvo). None = nao medido."""
    R = {}
    p = lambda t: 100 * frac(t)
    R['A1'] = (2 <= p(M['A1']) <= 8, f"nov+nov {pc(*M['A1'], ci=True)} (n={M['A1'][1]})", '2-8%')
    a2 = {k: p(v) for k, v in M['A2'].items()}
    R['A2'] = (all(0.3 <= x <= 3 for x in a2.values()), ' / '.join(f"{k} {x:.2f}%" for k, x in a2.items()), 'cada 0,3-3%')
    R['A3'] = (p(M['A3']) <= 0.3, f"competentes {pc(*M['A3'], ci=True)} (n={M['A3'][1]})", '<= 0,3%')
    R['A4'] = (p(M['A4']['fall']) >= 0.5, f"Caído egoístas {pc(*M['A4']['fall'], ci=True)}; derrota egoístas {pc(*M['A4']['loss'], ci=True)} (n={M['A4']['fall'][1]})", 'Caído >= 0,5%')
    R['A5'] = (1 <= p(M['A5']) <= 4, f"{pc(*M['A5'], ci=True)} (competentes {pc(*M['A5comp'])}; n={M['A5'][1]})", '1-4%')
    a6 = M['A6']
    R['A6'] = (33 <= a6['bot+bot'] <= 45 and 45 <= a6['coop+coop'] <= 60 and 32 <= a6['ego+ego'] <= 48 and 75 <= a6['nov+nov'] <= 100,
               ' / '.join(f"{k} {v:.1f}" for k, v in a6.items()), 'bot 33-45; coop 45-60; ego 32-48; nov 75-100')
    R['A7'] = (p(M['A7']) <= 0.05, f"{M['A7'][0]} de {M['A7'][1]} ({p(M['A7']):.3f}%)", '<= 0,05%')
    a8 = M['A8']
    R['A8'] = (a8['defeats'] == 0 and a8['fall'][0] == 0 and 6 <= a8['hp_bot'] <= 9 and 14 <= a8['hp_nov'] <= 20,
               f"derrotas {a8['defeats']}; Caído {a8['fall'][0]}; Vida perdida bot {a8['hp_bot']:.1f}, nov {a8['hp_nov']:.1f}", '0/0%; bot 6-9; nov 14-20')
    b1 = M['B1']
    R['B1'] = (b1['comp_med'] == 6 and b1['comp_p90'] <= 8 and b1['nov_med'] <= 8, f"competentes mediana {b1['comp_med']:g} (p10 {b1['comp_p10']}, p90 {b1['comp_p90']}); nov+nov mediana {b1['nov_med']:g}", 'med 6, p90<=8; nov<=8')
    b2 = M['B2']
    R['B2'] = (5 <= p(b2['all']) <= 12 and p(b2['comp']) <= 1, f"todos {pc(*b2['all'], ci=True)}; competentes {pc(*b2['comp'])}; pares lentos {pc(*b2['slow'])}", '5-12%; comp <= 1%')
    R['B3'] = (p(M['B3']) >= 80, pc(*M['B3'], ci=True), '>= 80%')
    pr = M.get('probe')
    if pr:
        b4 = pr['B4']
        R['B4'] = (100 * b4 <= 35, f"sonda bot+bot, Kael T4 sem dano {100 * b4:.1f}% (harness todos os pares: {pc(*M['B4h'])}; bot+bot {pc(*M['B4h_bot'])})", '<= 35%')
    else:
        R['B4'] = (None, f"n/m (sonda não rodada; harness todos os pares {pc(*M['B4h'])}, bot+bot {pc(*M['B4h_bot'])})", '<= 35%')
    R['B5'] = (p(M['B5']) <= 31, f"{pc(*M['B5'])} dos turnos (n={M['B5'][1]})", '<= 31%')
    R['B6'] = (M['B6'] >= 18, f"{M['B6']:+.1f}", '>= +18')
    R['B7'] = (M['B7'] == 0, f"{M['B7']} lutas", '0')
    c1 = M['C1']
    R['C1'] = (c1['dt'] <= -0.5, f"{c1['dt']:+.2f} +- {1.96 * c1['dt_se']:.2f} (n={c1['n']})", '<= -0,50')
    R['C2'] = (100 * c1['faster'] >= 50 and 100 * c1['slower'] <= 15, f"mais rápido {100 * c1['faster']:.1f}% / mais lento {100 * c1['slower']:.1f}%", '>= 50% / <= 15%')
    if 'C3' in M:
        c3 = M['C3']
        R['C3'] = (c3['dt'] <= -0.3, f"{c3['dt']:+.2f} +- {1.96 * c3['dt_se']:.2f} (n={c3['n']})", '<= -0,30')
    else:
        R['C3'] = (None, 'n/m (sem rodada com ruído 20% para este braço)', '<= -0,30')
    R['C4'] = (M['C4'] <= 15, f"{M['C4']:+.1f}", '<= +15')
    if M['C6']:
        R['C6'] = (M['C6']['dt'] >= 0, f"coopnb - coop+coop {M['C6']['dt']:+.2f} +- {1.96 * M['C6']['dt_se']:.2f} (n={M['C6']['n']})", '>= 0')
    else:
        R['C6'] = (None, 'n/m (par coopnb+coopnb ausente)', '>= 0')
    R['C7'] = (100 * M['C7']['coop'] <= 25 and 100 * M['C7']['all'] <= 12, f"coop+coop {100 * M['C7']['coop']:.1f}%; todos {100 * M['C7']['all']:.1f}%", '<= 25% / <= 12%')
    if pr:
        d1 = pr['D1']
        R['D1'] = (100 * d1['vila'] <= 5 and 100 * d1['rastros'] <= 30 and 100 * d1['kael'] <= 35, f"vila {100 * d1['vila']:.1f}% / rastros {100 * d1['rastros']:.1f}% / Kael {100 * d1['kael']:.1f}%", '<= 5 / 30 / 35%')
        R['D2'] = (pr['D2'] == 0, f"{pr['D2']} turnos (de {pr['D2n']} com 2 lobos vivos)", '0')
        d3 = pr['D3']
        okd3 = all(25 <= 100 * d3[k] <= 75 for k in ('vila', 'rastros', 'kael')) and 50 <= 100 * d3['kael'] <= 62
        R['D3'] = (okd3, f"parcela Rhen vila {100 * d3['vila']:.1f}% / rastros {100 * d3['rastros']:.1f}% / Kael {100 * d3['kael']:.1f}%", '25-75% por luta; Kael 50-62%')
        if base and 'probe' in base:
            drop = 100 * (base['probe']['D4'] - pr['D4'])
            R['D4'] = (drop >= 10, f"repete {100 * pr['D4']:.1f}% (T.2: {100 * base['probe']['D4']:.1f}%; queda {drop:+.1f} pp)", 'queda >= 10 pp')
        else:
            R['D4'] = (None, f"repete {100 * pr['D4']:.1f}% (sem linha de base)", 'queda >= 10 pp')
    else:
        for k, t in (('D1', '<= 5 / 30 / 35%'), ('D2', '0'), ('D3', '25-75%; Kael 50-62%'), ('D4', 'queda >= 10 pp')):
            R[k] = (None, 'n/m (sonda não rodada)', t)
    f1 = M['F1']
    R['F1'] = (abs(f1['dt']) <= 0.12 and 100 * f1['faster'] >= 25 and 100 * f1['slower'] >= 25,
               f"Ponte-Descansar {f1['dt']:+.2f} +- {1.96 * f1['se']:.2f} (n={f1['n']}); Ponte mais rápida {100 * f1['faster']:.1f}% / mais lenta {100 * f1['slower']:.1f}%", '|d|<=0,12; cada >= 25%')
    R['F2'] = (p(M['F2']) <= 60, f"{pc(*M['F2'])} (cura {heal_of(M['v'])})", '<= 60%')
    f3 = M['F3']
    R['F3'] = (f3['descansar'] <= 2 * f3['ponte'], f"Descansar : Ponte = {f3['descansar']} : {f3['ponte']}", '<= 2 : 1')
    R['F4'] = (6 <= M['F4'] <= 15, f"{M['F4']:+.1f}", '6-15')
    # ---- E (fora da contagem) ----
    E = {}
    e1 = M['E1']
    E['E1'] = (55 <= p(e1['nov']) <= 80 and e1['fu_lt4'] == 0,
               f"Supremo do Rhen em nov+nov (Kael 1ª) {pc(*e1['nov'], ci=True)}; no Encontro {pc(*e1['nov_enc'])}; bot+bot Kael {pc(*e1['bot'])}; 1º U do bot+bot: média T{e1['fu_mean']:.2f}, mínimo T{e1['fu_min']}, antes do T4 em {e1['fu_lt4']} de {e1['fu_n']}; Ímpeto/luta bot+bot {e1['impeto_per_fight']:.2f}",
               'nov+nov 55-80%; 1º U do bot >= T4')
    e2 = M['E2']
    if e2['dt']:
        E['E2'] = (e2['dt']['dt'] >= 0.15 and p(e2['inv_all']) / 100 <= 0.5,
                   f"coopne - coop {e2['dt']['dt']:+.2f} +- {1.96 * e2['dt']['dt_se']:.2f} (n={e2['dt']['n']}); promoções inválidas/luta (coop+coop, todas as lutas) {frac(e2['inv_all']):.2f} (Kael {frac(e2['inv_kael']):.2f}); Elo/luta {e2['elo']:.2f}; promoções/luta {e2['promos']:.2f}; Prata->Ouro pelo Elo Prata/luta {e2['from_silver']:.2f}",
                   'dTurnos >= +0,15; inválidas <= 0,5/luta')
    else:
        E['E2'] = (None, 'n/m (par coopne+coopne ausente)', 'dTurnos >= +0,15')
    e3 = M['E3']
    if e3['dt']:
        E['E3'] = (e3['dt']['dt'] >= 0.10 or e3['dt']['dh'] >= 3,
                   f"coopni - coop: dTurnos {e3['dt']['dt']:+.2f} +- {1.96 * e3['dt']['dt_se']:.2f}; dVida perdida {e3['dt']['dh']:+.1f} +- {1.96 * e3['dt']['dh_se']:.1f} (n={e3['dt']['n']}); Investidas/luta no coop {e3['inv_played']:.2f}; Guardas removidas/luta {e3['guard_removed']:.2f}",
                   'dTurnos >= +0,10 ou dVida >= +3')
    else:
        E['E3'] = (None, 'n/m (par coopni+coopni ausente)', 'dTurnos >= +0,10 ou dVida >= +3')
    R['E'] = E
    # ---- guardas ----
    G = {}
    G['G1'] = (p(M['G1'][:2]) <= 0.3, f"competentes Kael 1ª {pc(*M['G1'][:2])}; derrotas (todas as tentativas) {M['G1'][2]}")
    G['G2'] = (M['G2']['timeouts'] == 0 and M['G2']['lock3'] == 0, f"lutas no teto {M['G2']['timeouts']}; Kael travado 3 seguidos {M['G2']['lock3']}")
    G['G3'] = (M['B1']['comp_med'] == 6 and M['B1']['comp_p90'] <= 8, f"mediana {M['B1']['comp_med']:g}, p90 {M['B1']['comp_p90']}")
    G['G4'] = (100 * M['G4']['res'] <= 25 and p(M['G4']['u']) >= 75, f"Ressonância coop+coop {100 * M['G4']['res']:.1f}%; bot+bot com U do Rhen em {pc(*M['G4']['u'])} das lutas")
    G['G6'] = (M['G6']['fall'][0] == 0 and p(M['G6']['t34']) >= 70, f"Caído no encontro {M['G6']['fall'][0]}; 3-4 turnos {pc(*M['G6']['t34'])}")
    return R, G


IDS29 = ['A1', 'A2', 'A3', 'A4', 'A5', 'A6', 'A7', 'A8', 'B1', 'B2', 'B3', 'B4', 'B5', 'B6', 'B7', 'C1', 'C2', 'C3', 'C4', 'C6', 'C7', 'D1', 'D2', 'D3', 'D4', 'F1', 'F2', 'F3', 'F4']
RETIRED = ['A2', 'A4', 'B2', 'B3', 'D3', 'D4']                      # regua revisada: fora da contagem (informativas)
IDS23 = [i for i in IDS29 if i not in RETIRED]                      # 23 metas
NEED = {'antiga': (IDS29, 21), 'revisada': (IDS23, 17)}


def p6(ev, regua):
    """P6: todas as guardas calculadas aqui (G1-G4, G6; G5 e manual: 0 violacoes na dupla local + digests) e >= N metas da regua."""
    ids, need = NEED[regua]
    n = sum(1 for i in ids if ev[0][i][0] is True)
    guards_ok = all(g[0] for g in ev[1].values())
    return n, len(ids), need, guards_ok, (guards_ok and n >= need)


def render(variants, Ms, baseline=None, regua='antiga'):
    out = []
    P = out.append
    evals = {v: evaluate(Ms[v], Ms.get(baseline)) for v in variants}
    ids = IDS29
    P('| meta | alvo T.3-mín | ' + ' | '.join(variants) + ' |')
    P('|---|---|' + '---|' * len(variants))
    for i in ids:
        tgt = evals[variants[0]][0][i][2]
        if regua == 'revisada' and i in RETIRED:
            i_label = f'{i} (fora)'
        else:
            i_label = i
        cells = []
        for v in variants:
            ok, txt, _ = evals[v][0][i]
            cells.append(('OK ' if ok else ('' if ok is None else 'FALHA ')) + txt)
        P(f'| {i_label} | {tgt} | ' + ' | '.join(cells) + ' |')
    P('')
    P('| guarda | ' + ' | '.join(variants) + ' |')
    P('|---|' + '---|' * len(variants))
    for g in ('G1', 'G2', 'G3', 'G4', 'G6'):
        P(f'| {g} | ' + ' | '.join(('OK ' if evals[v][1][g][0] else 'FALHA ') + evals[v][1][g][1] for v in variants) + ' |')
    P('')
    P('| E (fora da contagem) | alvo | ' + ' | '.join(variants) + ' |')
    P('|---|---|' + '---|' * len(variants))
    for i in ('E1', 'E2', 'E3'):
        P(f'| {i} | {evals[variants[0]][0]["E"][i][2]} | ' + ' | '.join(('OK ' if evals[v][0]['E'][i][0] else ('' if evals[v][0]['E'][i][0] is None else 'FALHA ')) + evals[v][0]['E'][i][1] for v in variants) + ' |')
    P('')
    P('| contagem | ' + ' | '.join(variants) + ' |')
    P('|---|' + '---|' * len(variants))
    for rg in (['revisada', 'antiga'] if regua == 'revisada' else ['antiga']):
        rids, need = NEED[rg]
        P(f'| metas dentro da faixa / medidas (régua {rg}, de {len(rids)}; exigido {need}) | ' + ' | '.join(
            f"{sum(1 for i in rids if evals[v][0][i][0] is True)} / {sum(1 for i in rids if evals[v][0][i][0] is not None)}" for v in variants) + ' |')
    if regua == 'revisada':
        P('| metas retiradas dentro da faixa (informativo, de 6) | ' + ' | '.join(
            str(sum(1 for i in RETIRED if evals[v][0][i][0] is True)) + ' (' + ','.join(i for i in RETIRED if evals[v][0][i][0] is True) + ')' for v in variants) + ' |')
    P('| guardas violadas (G1-G4, G6; G5 manual) | ' + ' | '.join(str(sum(1 for g in evals[v][1].values() if not g[0])) for v in variants) + ' |')
    P(f'| P6 (régua {regua}; G5 a confirmar à parte) | ' + ' | '.join(('passa' if p6(evals[v], regua)[4] else 'NÃO passa') for v in variants) + ' |')
    return '\n'.join(out)


if __name__ == '__main__':
    args = sys.argv[1:]
    d, variants = args[0], args[1].split(',')
    nd = args[args.index('--noise-dir') + 1] if '--noise-dir' in args else None
    pd = args[args.index('--probe') + 1] if '--probe' in args else None
    base = args[args.index('--baseline') + 1] if '--baseline' in args else None
    Ms = {v: metrics(d, v, nd, pd) for v in dict.fromkeys(variants + ([base] if base else []))}
    regua = args[args.index('--regua') + 1] if '--regua' in args else 'antiga'
    assert regua in NEED, 'use --regua antiga|revisada'
    print(render(variants, Ms, base, regua))
    if '--json' in args:
        json.dump({v: Ms[v] for v in variants}, open(args[args.index('--json') + 1], 'w', encoding='utf-8'), indent=1, default=str)
