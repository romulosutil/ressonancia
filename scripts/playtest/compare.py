"""T2-PT3: comparative metrics across variants (restaurado no repositorio). Usage: python -I -X utf8 compare.py <outdir> <variant[,variant...]>
HEAL (cura da Ponte) so conhece T2_heal10; para os bracos do T.3 use scripts/playtest/metas.py (F2 por braco)."""
import csv, sys, os, statistics as st, collections
sys.stdout.reconfigure(encoding="utf-8")

d = sys.argv[1]
variants = sys.argv[2].split(',')
HEAL = collections.defaultdict(lambda: 20, {'T2_heal10': 10, 'T2_heal10_noise0.2': 10})
KEY_PAIRS = ['bot+bot', 'nov+nov', 'nov+bot', 'nov+coop', 'coop+coop', 'ego+ego', 'caut+caut']


ABL = ('coopnb', 'coopne', 'coopnu', 'coopsafe')  # ablation pairs ride along in T.3 runs; kept out of the 14-pair aggregates unless asked
KEEP_ABL = os.environ.get('COMPARE_KEEP_ABLATIONS') == '1'


def load(v):
    C = list(csv.DictReader(open(os.path.join(d, f'combats_{v}.csv'), encoding='utf-8')))
    A = list(csv.DictReader(open(os.path.join(d, f'adventures_{v}.csv'), encoding='utf-8')))
    if not KEEP_ABL:
        isabl = lambda p: any(x in ABL for x in p.split('+'))
        C = [c for c in C if not isabl(c['pair'])]
        A = [a for a in A if not isabl(a['pair'])]
    for c in C:
        for k in ('turns', 'hpLossR', 'hpLossI', 'dmgR', 'dmgI', 'resDmg', 'falls', 'uUsedR', 'bossCancels', 'bossLockMax', 'attempt', 'endHpR', 'endHpI'):
            c[k] = int(c[k])
        c['hp'] = c['hpLossR'] + c['hpLossI']
    for a in A:
        for k in ('encAttempts', 'kaelAttempts', 'totalTurns', 'hpRAfterEnc', 'hpIAfterEnc'):
            a[k] = int(a[k])
    return C, A


def pct(n, m):
    return f'{100 * n / m:.1f}%' if m else '—'


def q(xs, p):
    s = sorted(xs)
    return s[int((len(s) - 1) * p)] if s else '—'


def paired(C, a, b):
    ka = {(c['seed'], c['route'], c['camp']): c for c in C if c['pair'] == a and c['node'] == 'kael' and c['attempt'] == 1}
    kb = {(c['seed'], c['route'], c['camp']): c for c in C if c['pair'] == b and c['node'] == 'kael' and c['attempt'] == 1}
    ks = ka.keys() & kb.keys()
    if not ks:
        return None
    dt = [ka[k]['turns'] - kb[k]['turns'] for k in ks]
    dh = [ka[k]['hp'] - kb[k]['hp'] for k in ks]
    return st.mean(dt), sum(x < 0 for x in dt) / len(ks), sum(x > 0 for x in dt) / len(ks), st.mean(dh)


def camp(C, A, heal):
    ok = [a for a in A if a['hpRAfterEnc'] >= 0]
    cover = sum(80 - a['hpRAfterEnc'] <= heal and 60 - a['hpIAfterEnc'] <= heal for a in ok) / max(1, len(ok))
    k = {(c['pair'], c['seed'], c['route'], c['camp']): c for c in C if c['node'] == 'kael' and c['attempt'] == 1}
    dt, dh = [], []
    for (p, s, r, cm), c in k.items():
        if cm == 'descansar' and (p, s, r, 'ponte') in k:
            o = k[(p, s, r, 'ponte')]
            dt.append(o['turns'] - c['turns']); dh.append(o['hp'] - c['hp'])
    # defeats/attempts by camp choice (Kael)
    defe = {cm: sum(c['outcome'] != 'V' for c in C if c['node'] == 'kael' and c['camp'] == cm) for cm in ('descansar', 'ponte')}
    return cover, (st.mean(dt) if dt else float('nan')), (sum(x < 0 for x in dt) / len(dt) if dt else 0), (sum(x > 0 for x in dt) / len(dt) if dt else 0), (st.mean(dh) if dh else float('nan')), defe


rows = {}
for v in variants:
    C, A = load(v)
    pairs = list(dict.fromkeys(a['pair'] for a in A))
    R = {'pairs': pairs, 'nAdv': len(A), 'nComb': len(C)}
    R['defeats'] = sum(c['outcome'] == 'D' for c in C)
    R['timeouts'] = sum(c['outcome'] == 'T' for c in C)
    R['incomplete'] = sum(a['completed'] != 'true' for a in A)
    R['retryAdv'] = sum((a['encAttempts'] - 1) + max(0, a['kaelAttempts'] - 1) > 0 for a in A)
    R['retry2Adv'] = sum((a['encAttempts'] - 1) + max(0, a['kaelAttempts'] - 1) >= 2 for a in A)
    e1 = [c for c in C if c['node'] == 'enc' and c['attempt'] == 1]
    k1 = [c for c in C if c['node'] == 'kael' and c['attempt'] == 1]
    R['encMed'] = st.median(c['turns'] for c in e1)
    R['encMean'] = st.mean(c['turns'] for c in e1)
    R['enc1t'] = sum(c['turns'] == 1 for c in e1) / len(e1)
    R['enc34'] = sum(3 <= c['turns'] <= 4 for c in e1) / len(e1)
    R['encDist'] = collections.Counter(c['turns'] for c in e1)
    R['encRoute'] = {r: (st.median(c['turns'] for c in e1 if c['route'] == r), st.mean(c['turns'] for c in e1 if c['route'] == r), st.mean(c['hp'] for c in e1 if c['route'] == r)) for r in ('vila', 'rastros')}
    R['encFall'] = sum(c['falls'] > 0 for c in e1) / len(e1)
    R['kaelDist'] = collections.Counter(c['turns'] for c in k1)
    R['kaelFall'] = sum(c['falls'] > 0 for c in k1) / len(k1)
    R['furia'] = sum(c['turns'] >= 10 for c in k1) / len(k1)
    tot = sum(c['dmgR'] + c['dmgI'] + c['resDmg'] for c in k1)
    R['resFrac'] = sum(c['resDmg'] for c in k1) / tot
    R['bossCancel'] = sum(c['bossCancels'] for c in k1) / sum(c['turns'] for c in k1)
    R['lock3'] = sum(c['bossLockMax'] >= 3 for c in k1) / len(k1)
    R['minEnd'] = (min(c['endHpR'] for c in C if c['outcome'] == 'V'), min(c['endHpI'] for c in C if c['outcome'] == 'V'))
    per = {}
    for p in pairs:
        pc = [c for c in C if c['pair'] == p]
        pe = [c for c in e1 if c['pair'] == p]
        pk = [c for c in k1 if c['pair'] == p]
        pa = [a for a in A if a['pair'] == p]
        per[p] = dict(
            defeats=sum(c['outcome'] == 'D' for c in pc), attempts=len(pc),
            defK=sum(c['outcome'] == 'D' for c in pc if c['node'] == 'kael'), defE=sum(c['outcome'] == 'D' for c in pc if c['node'] == 'enc'),
            k1loss=sum(c['outcome'] != 'V' for c in pk) / len(pk),
            e1loss=sum(c['outcome'] != 'V' for c in pe) / len(pe),
            complete=sum(a['completed'] == 'true' for a in pa) / len(pa),
            retryAdv=sum((a['encAttempts'] - 1) + max(0, a['kaelAttempts'] - 1) > 0 for a in pa) / len(pa),
            encMed=st.median(c['turns'] for c in pe), encHp=st.mean(c['hp'] for c in pe),
            kMed=st.median(c['turns'] for c in pk), kP10=q([c['turns'] for c in pk], .1), kP90=q([c['turns'] for c in pk], .9),
            kHp=st.mean(c['hp'] for c in pk), kFall=sum(c['falls'] > 0 for c in pk) / len(pk), eFall=sum(c['falls'] > 0 for c in pe) / len(pe),
            res=sum(c['resonance'] == 'true' for c in pk) / len(pk),
            resFrac=sum(c['resDmg'] for c in pk) / max(1, sum(c['dmgR'] + c['dmgI'] + c['resDmg'] for c in pk)),
            uR=sum(c['uUsedR'] > 0 for c in pk) / len(pk),
        )
    R['per'] = per
    R['coopEgo'] = paired(C, 'coop+coop', 'ego+ego')
    R['novBot'] = paired(C, 'nov+nov', 'bot+bot')
    R['camp'] = camp(C, A, HEAL[v])
    rows[v] = R

f = lambda x: f'{x:.1f}'
out = []
P = out.append
P('## Tabela comparativa principal')
P('')
P('| métrica | ' + ' | '.join(variants) + ' |')
P('|---|' + '---|' * len(variants))
def row(name, fn):
    vals = []
    for v in variants:
        try:
            vals.append(fn(rows[v]))
        except Exception:
            vals.append('—')
    P(f'| {name} | ' + ' | '.join(vals) + ' |')
row('aventuras / tentativas de luta', lambda R: f"{R['nAdv']} / {R['nComb']}")
row('derrotas (todas as tentativas)', lambda R: f"{R['defeats']} ({pct(R['defeats'], R['nComb'])})")
row('lutas no teto de 40 turnos', lambda R: str(R['timeouts']))
row('arco não concluído', lambda R: str(R['incomplete']))
row('aventuras com ≥1 / ≥2 repetições', lambda R: f"{pct(R['retryAdv'], R['nAdv'])} / {pct(R['retry2Adv'], R['nAdv'])}")
row('encontro: mediana / média turnos', lambda R: f"{R['encMed']:g} / {R['encMean']:.2f}")
row('encontro: 1 turno / 3–4 turnos', lambda R: f"{100*R['enc1t']:.1f}% / {100*R['enc34']:.1f}%")
row('encontro vila / rastros (mediana; média)', lambda R: ' / '.join(f"{R['encRoute'][r][0]:g}; {R['encRoute'][r][1]:.2f}" for r in ('vila', 'rastros')))
row('encontro: lutas com Caído', lambda R: pct(R['encFall'] * 1000, 1000))
row('Kael: lutas com Caído (1ª)', lambda R: f"{100*R['kaelFall']:.1f}%")
row('Kael ≥ T10 (Fúria)', lambda R: f"{100*R['furia']:.1f}%")
row('fração do dano no Kael pela Ressonância', lambda R: f"{100*R['resFrac']:.1f}%")
row('Ressonância (% lutas) coop+coop / ego+ego / nov+nov', lambda R: ' / '.join(f"{100*R['per'][p]['res']:.0f}%" for p in ('coop+coop','ego+ego','nov+nov')))
row('fração do dano pela Ressonância coop+coop / ego+ego', lambda R: ' / '.join(f"{100*R['per'][p]['resFrac']:.1f}%" for p in ('coop+coop','ego+ego')))
row('Vida perdida no Kael (de 140) bot+bot / coop+coop / ego+ego / nov+nov', lambda R: ' / '.join(f"{R['per'][p]['kHp']:.1f}" for p in ('bot+bot','coop+coop','ego+ego','nov+nov')))
row('nov+nov: derrotas/tentativas; Kael perdido na 1ª; Caído Kael', lambda R: f"{R['per']['nov+nov']['defeats']}/{R['per']['nov+nov']['attempts']}; {100*R['per']['nov+nov']['k1loss']:.1f}%; {100*R['per']['nov+nov']['kFall']:.1f}%")
row('pior par em derrota (Kael 1ª perdida)', lambda R: max(((100*x['k1loss'], p) for p, x in R['per'].items()), default=(0,'—')).__format__('') if False else (lambda m: f"{m[1]} {m[0]:.1f}%")(max((100*x['k1loss'], p) for p, x in R['per'].items())))
row('Kael cancelado (% turnos) / travado ≥3 seguidos', lambda R: f"{100*R['bossCancel']:.1f}% / {100*R['lock3']:.1f}%")
row('coop+coop − ego+ego: Δ turnos Kael', lambda R: f"{R['coopEgo'][0]:+.2f}")
row('coop mais rápido / mais lento (% seeds)', lambda R: f"{100*R['coopEgo'][1]:.1f}% / {100*R['coopEgo'][2]:.1f}%")
row('coop − ego: Δ Vida perdida Kael', lambda R: f"{R['coopEgo'][3]:+.1f}")
row('nov+nov − bot+bot: Δ turnos / Δ Vida', lambda R: f"{R['novBot'][0]:+.2f} / {R['novBot'][3]:+.1f}")
row('Fogueira: cura da Ponte cobre toda a perda do encontro', lambda R: f"{100*R['camp'][0]:.1f}%")
row('Fogueira: Ponte − Descansar Δ turnos Kael (Ponte + rápida / + lenta)', lambda R: f"{R['camp'][1]:+.2f} ({100*R['camp'][2]:.0f}% / {100*R['camp'][3]:.0f}%)")
row('Fogueira: Ponte − Descansar Δ Vida perdida Kael', lambda R: f"{R['camp'][4]:+.1f}")
row('Fogueira: derrotas no Kael Descansar / Ponte', lambda R: f"{R['camp'][5]['descansar']} / {R['camp'][5]['ponte']}")
row('menor Vida final numa vitória R/I', lambda R: f"{R['minEnd'][0]} / {R['minEnd'][1]}")
P('')
P('## Pares-chave (1ª tentativa salvo indicação)')
P('')
P('| par | ' + ' | '.join(variants) + ' |')
P('|---|' + '---|' * len(variants))
allpairs = list(dict.fromkeys(p for v in variants for p in rows[v]['pairs']))
for p in allpairs:
    def cell(R):
        x = R['per'].get(p)
        if not x:
            return '—'
        return (f"Kael {x['kMed']:g}t ({x['kP10']}–{x['kP90']}), perde {x['kHp']:.1f}; Caído {100*x['kFall']:.1f}%; "
                f"derrotas {x['defeats']}/{x['attempts']} (K {x['defK']}, E {x['defE']}); enc {x['encMed']:g}t/{x['encHp']:.1f}; Res {100*x['res']:.0f}%")
    P(f'| {p} | ' + ' | '.join(cell(rows[v]) for v in variants) + ' |')
P('')
P('## Distribuições (1ª tentativa, todos os pares)')
for v in variants:
    R = rows[v]
    P(f"- `{v}` encontro: {dict(sorted(R['encDist'].items()))}; Kael: {dict(sorted(R['kaelDist'].items()))}")
print('\n'.join(out))
