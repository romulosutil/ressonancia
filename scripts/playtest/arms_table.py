"""Tabela compacta braco x metricas-chave (numeros do metas.py). Uso: python -I -X utf8 arms_table.py <dir> <v1,v2,...> [--noise-dir d] [--probe d]"""
import sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import metas
from metas import frac

d, variants = sys.argv[1], sys.argv[2].split(',')
nd = sys.argv[sys.argv.index('--noise-dir') + 1] if '--noise-dir' in sys.argv else None
pd = sys.argv[sys.argv.index('--probe') + 1] if '--probe' in sys.argv else None
Ms = {v: metas.metrics(d, v, nd, pd) for v in variants}
pp = lambda t, dec=2: f'{100 * frac(t):.{dec}f}%'
rows = [
    ('A1 nov+nov derrota 1a', lambda M: pp(M['A1'])),
    ('A2 nov+coop / nov+bot / caut+nov', lambda M: ' / '.join(pp(M['A2'][k]) for k in ('nov+coop', 'nov+bot', 'caut+nov'))),
    ('A3 competentes derrota 1a', lambda M: pp(M['A3'])),
    ('A4 egoistas Caido / derrota', lambda M: f"{pp(M['A4']['fall'])} / {pp(M['A4']['loss'])}"),
    ('A5 Caido Kael todos', lambda M: pp(M['A5'])),
    ('A6 Vida perdida bot/coop/ego/nov', lambda M: '/'.join(f"{M['A6'][k]:.1f}" for k in ('bot+bot', 'coop+coop', 'ego+ego', 'nov+nov'))),
    ('A7 arcos nao concluidos', lambda M: f"{M['A7'][0]} ({pp(M['A7'], 3)})"),
    ('B1 Kael turnos comp med(p90) / nov med', lambda M: f"{M['B1']['comp_med']:g}({M['B1']['comp_p90']}) / {M['B1']['nov_med']:g}"),
    ('B2 Furia exec todos / comp / lentos', lambda M: f"{pp(M['B2']['all'])} / {pp(M['B2']['comp'])} / {pp(M['B2']['slow'])}"),
    ('B3 >=2 intencoes F2', lambda M: pp(M['B3'], 1)),
    ('B4h T4 sem dano (harness todos/bot+bot)', lambda M: f"{pp(M['B4h'], 1)} / {pp(M['B4h_bot'], 1)}"),
    ('Juizo executado / cancelado (% dos anunciados)', lambda M: f"{100 * M['Juizo']['exe'] / max(1, M['Juizo']['ann']):.1f}% / {100 * M['Juizo']['can'] / max(1, M['Juizo']['ann']):.1f}%"),
    ('B5 Kael cancelado %turnos', lambda M: pp(M['B5'], 1)),
    ('B6 ego-caut Vida', lambda M: f"{M['B6']:+.1f}"),
    ('C1 coop-ego dTurnos', lambda M: f"{M['C1']['dt']:+.2f}"),
    ('C2 coop mais rapido / lento', lambda M: f"{100 * M['C1']['faster']:.1f}% / {100 * M['C1']['slower']:.1f}%"),
    ('C3 (ruido 20%)', lambda M: f"{M['C3']['dt']:+.2f}" if 'C3' in M else '-'),
    ('C4 coop-ego dVida', lambda M: f"{M['C4']:+.1f}"),
    ('C5 coop+ego / ego+coop dTurnos', lambda M: f"{M['C5']['coop+ego']['dt']:+.2f} / {M['C5']['ego+coop']['dt']:+.2f}"),
    ('C6 coopnb-coop dTurnos', lambda M: f"{M['C6']['dt']:+.2f}" if M['C6'] else '-'),
    ('C7 Ressonancia dano coop+coop / todos', lambda M: f"{100 * M['C7']['coop']:.1f}% / {100 * M['C7']['all']:.1f}%"),
    ('Ressonancia usada coop / ego / nov', lambda M: ' / '.join(pp(M['res_use'][k], 0) for k in ('coop+coop', 'ego+ego', 'nov+nov'))),
    ('F1 Ponte-Descansar dTurnos (mais rapida/lenta)', lambda M: f"{M['F1']['dt']:+.2f} ({100 * M['F1']['faster']:.0f}%/{100 * M['F1']['slower']:.0f}%)"),
    ('F2 cura cobre perda do encontro', lambda M: pp(M['F2'], 1)),
    ('F3 derrotas Kael Descansar:Ponte', lambda M: f"{M['F3']['descansar']}:{M['F3']['ponte']}"),
    ('F4 rastros-vila Vida (bot+bot)', lambda M: f"{M['F4']:+.1f}"),
    ('E1 Supremo do Rhen nov+nov (Kael 1a) / 1o U bot+bot media (min)', lambda M: f"{pp(M['E1']['nov'], 1)} / T{M['E1']['fu_mean']:.2f} (T{M['E1']['fu_min']})"),
    ('E1b Impeto por luta bot+bot / U do bot antes do T4', lambda M: f"{M['E1']['impeto_per_fight']:.2f} / {M['E1']['fu_lt4']} de {M['E1']['fu_n']}"),
    ('E2 coopne-coop dTurnos / promocoes invalidas por luta', lambda M: f"{M['E2']['dt']['dt']:+.2f} / {frac(M['E2']['inv_all']):.2f}" if M['E2']['dt'] else '-'),
    ('E3 coopni-coop dTurnos / dVida', lambda M: f"{M['E3']['dt']['dt']:+.2f} / {M['E3']['dt']['dh']:+.1f}" if M['E3']['dt'] else '-'),
    ('G6 encontro 3-4 turnos / Caido', lambda M: f"{pp(M['G6']['t34'], 1)} / {M['G6']['fall'][0]}"),
    ('aventuras com >=1 / >=2 repeticoes', lambda M: f"{pp((M['retries']['ge1'], M['nAdv']), 1)} / {pp((M['retries']['ge2'], M['nAdv']), 2)}"),
]
if any('probe' in M for M in Ms.values()):
    rows += [
        ('B4 sonda: T4 sem dano (Kael)', lambda M: f"{100 * M['probe']['B4']:.1f}%" if 'probe' in M else '-'),
        ('D1 sonda: sem dano com inimigos agindo vila/rastros/Kael', lambda M: '/'.join(f"{100 * M['probe']['D1'][k]:.1f}%" for k in ('vila', 'rastros', 'kael')) if 'probe' in M else '-'),
        ('D2 sonda: 2 lobos vivos sem dano', lambda M: f"{M['probe']['D2']} de {M['probe']['D2n']}" if 'probe' in M else '-'),
        ('D3 sonda: parcela Rhen vila/rastros/Kael', lambda M: '/'.join(f"{100 * M['probe']['D3'][k]:.1f}%" for k in ('vila', 'rastros', 'kael')) if 'probe' in M else '-'),
        ('D4 sonda: alvo principal repete', lambda M: f"{100 * M['probe']['D4']:.1f}% (Kael {100 * M['probe']['D4kael']:.1f}%)" if 'probe' in M else '-'),
    ]
print('| metrica | ' + ' | '.join(variants) + ' |')
print('|---|' + '---|' * len(variants))
for name, fn in rows:
    cells = []
    for v in variants:
        try: cells.append(fn(Ms[v]))
        except Exception as e: cells.append('-')
    print(f'| {name} | ' + ' | '.join(cells) + ' |')
