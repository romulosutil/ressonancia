"""Compara os CSV do harness restaurado com os arquivados do T2-PT3 (colunas originais, linha a linha).
Uso: python -I -X utf8 identity_check.py <csv-novo> <csv-arquivado>
As colunas novas do T.3 ficam no fim do cabecalho novo; so as colunas do arquivado sao comparadas.
Pares extras (por exemplo coopnb+coopnb) do novo arquivo sao ignorados quando nao existem no arquivado."""
import csv, sys

new, old = sys.argv[1], sys.argv[2]
rn = list(csv.reader(open(new, encoding='utf-8')))
ro = list(csv.reader(open(old, encoding='utf-8')))
hn, ho = rn[0], ro[0]
n = len(ho)
assert hn[:n] == ho, 'cabecalho original diferente'
pairs_old = {r[0] for r in ro[1:]}
sel = [r[:n] for r in rn[1:] if r[0] in pairs_old]
orig = [r[:n] for r in ro[1:]]
same = sel == orig
print(f'{new}: linhas novas (pares do arquivado) {len(sel)}, arquivadas {len(orig)}, identicas: {same}')
if not same:
    for i, (a, b) in enumerate(zip(sel, orig)):
        if a != b:
            diff = [(ho[j], a[j], b[j]) for j in range(n) if a[j] != b[j]]
            print('primeira diferenca na linha', i + 2, diff[:6])
            break
sys.exit(0 if same else 1)
