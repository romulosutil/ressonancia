"""Auditoria parcial do GDD v4.0.3; nao e um simulador de combate."""

import collections
import json
import random


def merge(hand):
    hand = list(hand)
    while True:
        for index in range(len(hand) - 1):
            left, right = hand[index : index + 2]
            if left[0] == right[0] and left[1] < 3 and right[1] < 3:
                hand[index : index + 2] = [(left[0], min(3, left[1] + right[1]))]
                break
        else:
            return hand


def opening_audit(samples=30_000, seed=20261019):
    rng = random.Random(seed)
    counts = collections.Counter()
    sizes = collections.Counter()
    for _ in range(samples):
        deck = [identity for identity in range(4) for _ in range(3)]
        rng.shuffle(deck)
        hand = []
        drawn = 0
        while len(hand) < 6 and deck:
            hand = merge(hand + [(deck.pop(), 1)])
            drawn += 1
        sizes[len(hand)] += 1
        counts['drawn'] += drawn
        counts['gold'] += any(rank == 3 for _, rank in hand)
        counts['ranked'] += any(rank > 1 for _, rank in hand)
        possible = False
        for source in range(len(hand)):
            rest = hand[:source] + hand[source + 1 :]
            for destination in range(len(rest) + 1):
                moved = rest[:destination] + [hand[source]] + rest[destination:]
                if len(merge(moved)) < len(hand):
                    possible = True
                    break
            if possible:
                break
        counts['free_merge'] += possible
    return {
        'scope': 'Somente compra inicial e existencia de um movimento que funde. Sem combate, PA pagos, Ponte, promocao, bot, passivas ou turnos seguintes.',
        'rules': 'Quatro identidades x tres copias, compra ate seis pilhas, fusao automatica esquerda-direita, soma de ranks limitada a tres, Ouro nao funde.',
        'seed': seed,
        'samples': samples,
        'mean_physical_cards_drawn': counts['drawn'] / samples,
        'gold_present_pct': counts['gold'] * 100 / samples,
        'ranked_present_pct': counts['ranked'] * 100 / samples,
        'free_move_merge_possible_pct': counts['free_merge'] * 100 / samples,
        'hand_size_counts': dict(sizes),
    }


def arithmetic_audit():
    pair_ai = 60 * 0.0036 * 5.5
    subscription_net = 14.9 * 0.76
    return {
        'rhen_corte_full_passive_bronze_silver_gold': [10 + 12, 16 + 12, 26 + 12],
        'rhen_three_bronze_vs_gold_raw_damage': [3 * (10 + 12), 26 + 12],
        'historical_economics_assumptions': {
            'episodes_per_active_pair_month': 60,
            'usd_per_episode': 0.0036,
            'brl_per_usd_assumed_not_live_fx': 5.5,
            'net_revenue_factor_assumed_not_tax_advice': 0.76,
            'subscription_brl': 14.9,
        },
        'monthly_ai_per_active_pair_brl': pair_ai,
        'monthly_net_revenue_per_subscribed_pair_brl': subscription_net,
        'paying_pair_fraction_to_cover_ai_only': pair_ai / subscription_net,
        'ai_cost_per_subscribed_pair_at_3pct_paying_brl': pair_ai / 0.03,
        'premium_net_revenue_per_install_at_3pct_buyers_29_and_39_brl': [price * 0.76 * 0.03 for price in [29, 39]],
        'flash_lite_explicit_3000_token_cache_storage_24h_usd': 3000 / 1_000_000 * 1 * 24,
        'free_moves_plus_paid_actions_per_pair_turn': 2 + 6,
    }


if __name__ == '__main__':
    # Casos de referencia do algoritmo parcial de fusao, sem pretender testar o jogo.
    assert merge([(0, 1), (0, 1), (0, 1)]) == [(0, 3)]
    assert merge([(0, 3), (0, 1)]) == [(0, 3), (0, 1)]
    assert merge([(0, 1), (1, 1), (0, 1)]) == [(0, 1), (1, 1), (0, 1)]
    assert merge([(0, 2), (0, 2)]) == [(0, 3)]
    print(json.dumps({'opening': opening_audit(), 'arithmetic': arithmetic_audit()}, ensure_ascii=False, indent=2))
