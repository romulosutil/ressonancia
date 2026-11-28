"""Metas da jornada 0.3.0 (docs/jornada-0.3.0-calibracao.md) a partir dos combats.csv do JourneyPlaytestHarness.

Uso:
  python -I -X utf8 scripts/playtest/journey_metas.py <dir_sem_ruido> [--brief] [--cards] [--probe <dir_sonda>] [<dir_ruido20> ...]

Cada <dir> tem combats.csv. "1a tentativa" = attempt 1. "Vida perdida %" = soma da Vida perdida dos dois herois / soma das Vidas max.
"Degrau" = Vida perdida % em Kael / Vida perdida % no ato 4 (todas as rotas juntas, e so a Sentinela Ancestral).
"""
import csv
import math
import statistics as st
import sys
from collections import defaultdict


def load(d):
    rows = []
    with open(f"{d}/combats.csv", encoding="utf-8") as f:
        for r in csv.DictReader(f):
            for k in ("seed", "act", "attempt", "turns", "hpLossRhen", "hpLossIlsa", "maxRhen", "maxIlsa", "rhenEnd", "ilsaEnd"):
                r[k] = int(r[k])
            parts = r["scenario"].split("/")
            r["pair"], r["mode"], r["deck"], r["owned"] = parts[:4]
            r["kael"] = parts[4][5:] if len(parts) > 4 else None  # sonda de bencaos: conjunto forcado em Kael
            r["lossPct"] = 100.0 * (r["hpLossRhen"] + r["hpLossIlsa"]) / (r["maxRhen"] + r["maxIlsa"])
            r["cards"] = set((r["deckRhen"] + "|" + r["deckIlsa"]).split("|"))
            r["perkset"] = set(r["perks"].split("|"))
            rows.append(r)
    return rows


def wilson(k, n, z=1.96):
    if n == 0:
        return (0, 0)
    p = k / n
    d = 1 + z * z / n
    c = (p + z * z / (2 * n)) / d
    h = z * math.sqrt(p * (1 - p) / n + z * z / (4 * n * n)) / d
    return (max(0.0, 100 * (c - h)), 100 * (c + h))


def q(xs, p):
    xs = sorted(xs)
    return xs[int((len(xs) - 1) * p)] if xs else float("nan")


def sel(rows, **kw):
    return [r for r in rows if all(r[k] == v for k, v in kw.items())]


FIGHTS = [(1, "vila"), (1, "rastros"), (2, "caravana"), (4, "ravinas"), (4, "sentinela"), (5, "kael")]


def fight_table(rows, pairs, title, **flt):
    print(f"\n### {title}\n")
    print("| par | luta | N | turnos mediana (p10-p90) | média | derrota 1a [IC95] | Vida perdida % (média) |")
    print("|---|---|---|---|---|---|---|")
    for p in pairs:
        for act, key in FIGHTS:
            f = sel(rows, pair=p, act=act, combat=key, attempt=1, **flt)
            if not f:
                continue
            t = [r["turns"] for r in f]
            d = sum(r["outcome"] != "V" for r in f)
            lo, hi = wilson(d, len(f))
            print(f"| {p} | {key} | {len(f)} | {q(t,.5)} ({q(t,.1)}-{q(t,.9)}) | {st.mean(t):.2f} | {100*d/len(f):.1f}% [{lo:.1f}; {hi:.1f}] | {st.mean(r['lossPct'] for r in f):.1f}% |")


def act_table(rows, pairs, title, **flt):
    print(f"\n### {title}\n")
    print("| par | ato 1 | ato 2 | ato 4 (todas) | ato 4 sentinela | ato 5 Kael | degrau Kael/ato 4 | degrau Kael/sentinela | monotônico |")
    print("|---|---|---|---|---|---|---|---|---|")
    for p in pairs:
        L = {}
        for a in (1, 2, 4, 5):
            f = sel(rows, pair=p, act=a, attempt=1, **flt)
            L[a] = st.mean(r["lossPct"] for r in f) if f else float("nan")
        s = sel(rows, pair=p, act=4, combat="sentinela", attempt=1, **flt)
        L["s"] = st.mean(r["lossPct"] for r in s)
        mono = L[1] <= L[2] <= L[4] <= L[5]
        print(f"| {p} | {L[1]:.1f}% | {L[2]:.1f}% | {L[4]:.1f}% | {L['s']:.1f}% | {L[5]:.1f}% | {L[5]/L[4]:.2f} | {L[5]/L['s']:.2f} | {'sim' if mono else 'NÃO'} |")


def deck_tables(rows, pairs):
    print("\n### Decks e coleção: turnos médios por luta (1a tentativa) e variação sobre o deck padrão da coleção base\n")
    print("| par | luta | padrão/base | aleatório/base | padrão/todas | aleatório/todas |")
    print("|---|---|---|---|---|---|")
    for p in pairs:
        for act, key in FIGHTS:
            cells = []
            base = None
            for deck, owned in (("default", "base"), ("random", "base"), ("default", "all"), ("random", "all")):
                f = sel(rows, pair=p, act=act, combat=key, attempt=1, deck=deck, owned=owned)
                m = st.mean(r["turns"] for r in f) if f else float("nan")
                if base is None:
                    base = m
                    cells.append(f"{m:.2f}")
                else:
                    cells.append(f"{m:.2f} ({100*(m/base-1):+.1f}%)")
            print(f"| {p} | {key} | " + " | ".join(cells) + " |")


def card_table(rows, pairs):
    print("\n### Carta a carta: com a carta no deck do dono vs. sem ela (mesma luta, 1a tentativa, decks aleatórios, coleção toda)\n")
    print("| par | carta | N com | turnos delta (com - sem, % da média) | Vida perdida delta | sinal |")
    print("|---|---|---|---|---|---|")
    for p in pairs:
        f = sel(rows, pair=p, attempt=1, deck="random", owned="all")
        by = defaultdict(list)
        for r in f:
            by[(r["act"], r["combat"])].append(r)
        mt = {k: st.mean(r["turns"] for r in v) for k, v in by.items()}
        ml = {k: st.mean(r["lossPct"] for r in v) for k, v in by.items()}
        cards = sorted({c for r in f for c in r["cards"] if c})
        tm = st.mean(r["turns"] for r in f)
        for c in cards:
            w = [r for r in f if c in r["cards"]]
            o = [r for r in f if c not in r["cards"]]
            dt = st.mean(r["turns"] - mt[(r["act"], r["combat"])] for r in w) - st.mean(r["turns"] - mt[(r["act"], r["combat"])] for r in o)
            dl = st.mean(r["lossPct"] - ml[(r["act"], r["combat"])] for r in w) - st.mean(r["lossPct"] - ml[(r["act"], r["combat"])] for r in o)
            pct = 100 * dt / tm
            # domina = mais rapida que 3% E menos Vida perdida (>=1 pp), ou fora de +-10% de tempo de morte
            flag = "DOMINA" if (pct < -3 and dl <= -1) or abs(pct) > 10 else ""
            print(f"| {p} | {c} | {len(w)} | {pct:+.1f}% | {dl:+.1f} pp | {flag} |")


def perk_probe_table(rows):
    """Sonda pareada: mesma seed e mesmo caminho até o portão de Kael; só as bênçãos de Kael mudam (nenhuma vs. cada uma sozinha)."""
    print("\n### Bênçãos: efeito isolado de cada uma na luta de Kael (sonda pareada: cada bênção sozinha menos nenhuma; 1a tentativa)\n")
    print("| par | bênção | N | derrota 1a (nenhuma -> com) | delta pp [IC95] | turnos delta [IC95] | Vida perdida delta (pp) |")
    print("|---|---|---|---|---|---|---|")
    for p in sorted({r["pair"] for r in rows}):
        f = [r for r in rows if r["pair"] == p and r["act"] == 5 and r["attempt"] == 1 and r["kael"] is not None]
        key = lambda r: (r["mode"], r["deck"], r["owned"], r["seed"])
        base = {key(r): r for r in f if r["kael"] == "nenhuma"}
        for c in sorted({r["kael"] for r in f} - {"nenhuma"}):
            ds, dt, dl, n0, n1 = [], [], [], 0, 0
            for r in f:
                if r["kael"] != c:
                    continue
                b = base[key(r)]
                y0, y1 = int(b["outcome"] != "V"), int(r["outcome"] != "V")
                n0 += y0
                n1 += y1
                ds.append(y1 - y0)
                dt.append(r["turns"] - b["turns"])
                dl.append(r["lossPct"] - b["lossPct"])
            n = len(ds)

            def ci(xs):
                m = st.mean(xs)
                return m, (1.96 * st.stdev(xs) / math.sqrt(len(xs)) if len(xs) > 1 else 0)

            md, hd = ci(ds)
            mt, ht = ci(dt)
            ml, _ = ci(dl)
            print(f"| {p} | {c} | {n} | {100*n0/n:.1f}% -> {100*n1/n:.1f}% | {100*md:+.1f} [{100*(md-hd):+.1f}; {100*(md+hd):+.1f}] | {mt:+.2f} [{mt-ht:+.2f}; {mt+ht:+.2f}] | {ml:+.1f} |")


def coop_vs_ego(rows):
    print("\n### Kael por par (turnos, 1a tentativa, decks padrão, coleção base)\n")
    for p in sorted({r["pair"] for r in rows}):
        f = sel(rows, pair=p, act=5, attempt=1, deck="default", owned="base")
        if f:
            t = [r["turns"] for r in f]
            arr = [100.0 * (r["rhenEnd"] + r["hpLossRhen"] + r["ilsaEnd"] + r["hpLossIlsa"]) / (r["maxRhen"] + r["maxIlsa"]) for r in f]
            se = st.stdev(t) / math.sqrt(len(t))
            print(f"- {p}: turnos médios {st.mean(t):.2f} (EP {se:.2f}), mediana {q(t, .5)} (N={len(f)}), derrota 1a {100*sum(r['outcome']!='V' for r in f)/len(f):.1f}%, Vida na chegada {st.mean(arr):.0f}% (p10 {q(arr, .1):.0f}%)")


if __name__ == "__main__":
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    base = load(args[0])
    pairs = sorted({r["pair"] for r in base})
    fight_table(base, pairs, "Lutas por par (decks padrão, coleção base, solo+dupla)", deck="default", owned="base")
    act_table(base, pairs, "Vida perdida % por ato e degrau (decks padrão, coleção base)", deck="default", owned="base")
    coop_vs_ego(base)
    if "--brief" not in sys.argv:
        deck_tables(base, pairs)
    if "--cards" in sys.argv:
        card_table(base, pairs)
    rest = args[1:]
    if "--probe" in sys.argv:
        perk_probe_table(load(rest[0]))
        rest = rest[1:]
    for d in rest:
        n = load(d)
        ps = sorted({r["pair"] for r in n})
        fight_table(n, ps, f"Com ruído ({d})", deck="default", owned="base")
        act_table(n, ps, f"Vida perdida % com ruído ({d})", deck="default", owned="base")
