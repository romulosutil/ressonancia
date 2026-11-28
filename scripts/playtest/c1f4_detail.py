"""C1, F4 (e C3) sem arredondamento, com intervalo, na amostra inteira e por faixa de seeds (a margem e o ponto da pergunta).

Uso: python -I -X utf8 c1f4_detail.py <dir-csv> <variante[,variante...]> [--noise-dir <dir-ruido>] [--split 600]

- C1: coop+coop - ego+ego, delta de turnos em Kael (1a tentativa, mesmas seed/rota/fogueira, 14 pares); faixa <= -0,50. Media +- 1,96*EP.
- F4: bot+bot, Vida perdida em Kael (1a tentativa), rastros - vila; faixa 6-15. Diferenca de medias (Welch, 1,96*EP); tambem pareada por (seed, fogueira).
- C3: o mesmo C1 nos CSV com ruido de 20%.
- --split N: alem da amostra inteira, mostra as seeds 1..N e N+1..fim, sozinhas.
"""
import csv, importlib.util, math, os, statistics as st, sys

sys.stdout.reconfigure(encoding="utf-8")
HERE = os.path.dirname(os.path.abspath(__file__))
spec = importlib.util.spec_from_file_location('metas', os.path.join(HERE, 'metas.py'))
metas = importlib.util.module_from_spec(spec)
spec.loader.exec_module(metas)


def se(xs):
    return st.stdev(xs) / math.sqrt(len(xs)) if len(xs) > 1 else float('nan')


def c1(C, lo, hi):
    rows = [c for c in C if lo <= int(c['seed']) <= hi]
    r = metas.pair_delta(rows, 'coop+coop', 'ego+ego')
    return r['dt'], 1.96 * r['dt_se'], r['n']


def f4(C, lo, hi):
    bb = [c for c in C if c['pair'] == 'bot+bot' and c['node'] == 'kael' and c['attempt'] == 1 and lo <= int(c['seed']) <= hi]
    ra = [c['hp'] for c in bb if c['route'] == 'rastros']
    vi = [c['hp'] for c in bb if c['route'] == 'vila']
    d = st.mean(ra) - st.mean(vi)
    e = math.sqrt(st.variance(ra) / len(ra) + st.variance(vi) / len(vi))
    key = {(c['seed'], c['camp'], c['route']): c['hp'] for c in bb}
    dif = [key[(s, cm, 'rastros')] - key[(s, cm, 'vila')] for (s, cm, r) in key if r == 'rastros' and (s, cm, 'vila') in key]
    return d, 1.96 * e, len(ra), len(vi), st.mean(dif), 1.96 * se(dif), len(dif)


def main():
    a = sys.argv[1:]
    d, variants = a[0], a[1].split(',')
    nd = a[a.index('--noise-dir') + 1] if '--noise-dir' in a else None
    split = int(a[a.index('--split') + 1]) if '--split' in a else 600
    for v in variants:
        C, _ = metas.load(d, v)
        C = [c for c in C if c['pair'] in metas.PAIRS14]
        top = max(int(c['seed']) for c in C)
        print(f'## {v} (seeds 1..{top})')
        for name, lo, hi in (('1..%d' % top, 1, top), ('1..%d' % split, 1, split), ('%d..%d' % (split + 1, top), split + 1, top)):
            m, h, n = c1(C, lo, hi)
            print(f'- C1 seeds {name}: {m:.4f} +- {h:.4f}  IC95 [{m - h:.4f}; {m + h:.4f}]  (n={n})  faixa <= -0,50: {"dentro" if m <= -0.5 else "FORA"}')
        for name, lo, hi in (('1..%d' % top, 1, top), ('1..%d' % split, 1, split), ('%d..%d' % (split + 1, top), split + 1, top)):
            m, h, n1, n2, mp, hp, npar = f4(C, lo, hi)
            print(f'- F4 seeds {name}: {m:.4f} +- {h:.4f}  IC95 [{m - h:.4f}; {m + h:.4f}]  (n rastros={n1}, vila={n2}); pareado por seed/fogueira {mp:.4f} +- {hp:.4f} (n={npar})  faixa 6-15: {"dentro" if 6 <= m <= 15 else "FORA"}')
        if nd and os.path.exists(os.path.join(nd, f'combats_{v}_noise0.2.csv')):
            Cn, _ = metas.load(nd, v, '_noise0.2')
            Cn = [c for c in Cn if c['pair'] in metas.PAIRS14]
            topn = max(int(c['seed']) for c in Cn)
            for name, lo, hi in (('1..%d' % topn, 1, topn), ('1..%d' % split, 1, split), ('%d..%d' % (split + 1, topn), split + 1, topn)):
                m, h, n = c1(Cn, lo, hi)
                print(f'- C3 (ruido 20%) seeds {name}: {m:.4f} +- {h:.4f}  IC95 [{m - h:.4f}; {m + h:.4f}]  (n={n})  faixa <= -0,30: {"dentro" if m <= -0.3 else "FORA"}')
        print()


main()
