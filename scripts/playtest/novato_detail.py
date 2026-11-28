"""O novato e os extremos (A1, A2, A5, ruido, G1, A7) por braco, com Wilson 95%, sem arredondar demais.

Uso: python -I -X utf8 novato_detail.py <dir-csv> <variante[,variante...]> [--noise-dir <dir-ruido>]

Cada linha vem direto dos CSV do harness (14 pares da matriz; coopnb/coopne/coopni ficam de fora). Nada e estimado.
"""
import importlib.util, os, sys, collections

sys.stdout.reconfigure(encoding="utf-8")
HERE = os.path.dirname(os.path.abspath(__file__))
spec = importlib.util.spec_from_file_location('metas', os.path.join(HERE, 'metas.py'))
metas = importlib.util.module_from_spec(spec)
spec.loader.exec_module(metas)


def pc(k, n):
    lo, hi = metas.wilson(k, n)
    return f'{100 * k / n:.2f}% [{lo:.2f}; {hi:.2f}] ({k}/{n})'


def main():
    a = sys.argv[1:]
    d, variants = a[0], a[1].split(',')
    nd = a[a.index('--noise-dir') + 1] if '--noise-dir' in a else None
    for v in variants:
        C, A = metas.load(d, v)
        C = [c for c in C if c['pair'] in metas.PAIRS14]
        A = [x for x in A if x['pair'] in metas.PAIRS14]
        k1 = [c for c in C if c['node'] == 'kael' and c['attempt'] == 1]
        one = lambda rows, p: [c for c in rows if c['pair'] == p]
        loss = lambda rows: sum(c['outcome'] != 'V' for c in rows)
        fall = lambda rows: sum(c['falls'] > 0 for c in rows)
        nn = one(k1, 'nov+nov')
        print(f'## {v}')
        print(f'- A1 nov+nov derrota na 1a: {pc(loss(nn), len(nn))}; seeds 1-600: {pc(loss([c for c in nn if int(c["seed"]) <= 600]), len([c for c in nn if int(c["seed"]) <= 600]))}; 601-1200: {pc(loss([c for c in nn if int(c["seed"]) > 600]), len([c for c in nn if int(c["seed"]) > 600]))}')
        print(f'- nov+nov Caído na 1a: {pc(fall(nn), len(nn))}')
        for p in ('nov+coop', 'nov+bot', 'caut+nov', 'bot+nov'):
            r = one(k1, p)
            print(f'- {p} derrota na 1a: {pc(loss(r), len(r))}')
        print(f'- A5 Caído em Kael (todos, 1a): {pc(fall(k1), len(k1))}; competentes {pc(fall([c for c in k1 if c["pair"] in metas.COMP]), len([c for c in k1 if c["pair"] in metas.COMP]))}')
        comp = [c for c in C if c['pair'] in metas.COMP and c['node'] == 'kael']
        print(f'- G1 competentes: derrota na 1a {loss([c for c in comp if c["attempt"] == 1])} de {len([c for c in comp if c["attempt"] == 1])}; derrota em qualquer tentativa {sum(c["outcome"] == "D" for c in comp)}' +
              ''.join(f' [{c["pair"]} seed {c["seed"]} {c["route"]}/{c["camp"]} tent. {c["attempt"]}]' for c in comp if c['outcome'] == 'D'))
        nn_adv = [x for x in A if x['pair'] == 'nov+nov']
        print(f'- nov+nov: tentativas em Kael por aventura média {sum(x["kaelAttempts"] for x in nn_adv) / len(nn_adv):.3f}; aventuras com >=1 derrota (Encontro+Kael) {sum((x["encAttempts"] - 1) + max(0, x["kaelAttempts"] - 1) >= 1 for x in nn_adv)} de {len(nn_adv)}')
        inc = [x for x in A if x['completed'] != 'true']
        print(f'- A7 arcos nao concluidos: {len(inc)} de {len(A)}' + ''.join(f' [{x["pair"]} seed {x["seed"]} {x["route"]}/{x["camp"]} enc {x["encAttempts"]} kael {x["kaelAttempts"]}]' for x in inc))
        if nd and os.path.exists(os.path.join(nd, f'combats_{v}_noise0.2.csv')):
            Cn, An = metas.load(nd, v, '_noise0.2')
            Cn = [c for c in Cn if c['pair'] in metas.PAIRS14]
            An = [x for x in An if x['pair'] in metas.PAIRS14]
            kn = [c for c in Cn if c['node'] == 'kael' and c['attempt'] == 1]
            nnn = one(kn, 'nov+nov')
            cn = [c for c in kn if c['pair'] in metas.COMP]
            print(f'- RUIDO 20%: nov+nov derrota na 1a {pc(loss(nnn), len(nnn))}; Caído {pc(fall(nnn), len(nnn))}; competentes derrota {pc(loss(cn), len(cn))}; Caído todos {pc(fall(kn), len(kn))}')
            incn = [x for x in An if x['completed'] != 'true']
            print(f'- RUIDO 20%: arcos nao concluidos {len(incn)} de {len(An)} ({100 * len(incn) / len(An):.4f}%)' + ''.join(f' [{x["pair"]} seed {x["seed"]} {x["route"]}/{x["camp"]}]' for x in incn[:6]))
        print()


main()
