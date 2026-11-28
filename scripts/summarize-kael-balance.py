"""Aggregate the deterministic CSV probe using only Python's standard library.

Usage: python scripts/summarize-kael-balance.py INPUT.csv OUTPUT.json
Each parameter/policy group is descriptive; paired seeds are not independent players.
"""
import csv
import json
import statistics
import sys
from collections import defaultdict
from pathlib import Path


def summarize(path):
    groups = defaultdict(list)
    with Path(path).open(encoding="utf-8", newline="") as stream:
        for row in csv.DictReader(stream):
            groups[int(row["hp"]), row["policy"]].append(row)
    summaries = []
    for (hp, policy), rows in sorted(groups.items()):
        reached = [row for row in rows if row["kaelOutcome"] != "NOT_REACHED"]
        wins = [row for row in reached if row["kaelOutcome"] == "VICTORY"]
        turns = [int(row["turns"]) for row in wins]
        def median_nonempty(field):
            values = [int(row[field]) for row in reached if row[field]]
            return statistics.median(values) if values else None
        summaries.append(dict(
            hp=hp, policy=policy, adventures=len(rows), reached=len(reached), wins=len(wins),
            median_win_turns=statistics.median(turns) if turns else None,
            min_win_turns=min(turns) if turns else None, max_win_turns=max(turns) if turns else None,
            wins_in_7_to_9_turns=sum(7 <= turn <= 9 for turn in turns),
            rhen_ready_count=sum(bool(row["rhenReady"]) for row in reached),
            ilsa_ready_count=sum(bool(row["ilsaReady"]) for row in reached),
            rhen_used_count=sum(bool(row["rhenUsed"]) for row in reached),
            ilsa_used_count=sum(bool(row["ilsaUsed"]) for row in reached),
            median_rhen_ready_turn=median_nonempty("rhenReady"),
            median_ilsa_ready_turn=median_nonempty("ilsaReady"),
            resonance_count=sum(row["resonance"] == "true" for row in reached),
            resonance_rate=sum(row["resonance"] == "true" for row in reached) / max(1, len(reached)),
            any_fallen_count=sum(row["fallen"] == "true" for row in reached),
            eligible_hero_turns=sum(int(row["eligibleHeroTurns"]) for row in reached),
            two_spark_hero_turns=sum(int(row["twoSparkHeroTurns"]) for row in reached),
            failed_actions=sum(int(row["failedActions"]) for row in reached),
        ))
        for metric in ["rhenMoveSparks", "rhenBridgeSparks", "ilsaBridgeSparks", "bridgeSends", "bridgeMerges", "bridgeFailures", "rhenSparks", "ilsaSparks"]:
            if reached and metric in reached[0]:
                summaries[-1][metric] = sum(int(row[metric]) for row in reached)
    return summaries


if __name__ == "__main__":
    result = summarize(sys.argv[1])
    Path(sys.argv[2]).write_text(json.dumps(result, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    for group in result:
        print(f"HP {group['hp']} {group['policy']}: {group['wins']}/{group['adventures']} wins; "
              f"median {group['median_win_turns']}; resonance {group['resonance_count']}/{group['reached']}")
