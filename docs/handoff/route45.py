"""Validate observations, never infer successful progression from the scripted input."""
import re
import sys
from pathlib import Path

def check(path):
    log = path.read_text(encoding="utf8",errors="replace")
    assert not re.search(r"QA02 \d+ (FALLBACK|FAULT|java\.)|Signal story paused:",log)
    assert "picked 1 whiteout:fuel_canister" in log
    assert log.count("PULL true ")==3 and log.count("PULL false ")==5
    for value in ["thermosTaken true","stage 11","reserveKey true","reserveUnlocked true","tracksFound true","finalPhase 3"]:
        assert "LAKE "+value in log, value
    starts = re.findall(r"ROUTE (\d+) begin actual=(\d+)",log)
    assert starts == [(str(n),str(n)) for n in range(1,11)], starts
    exits = re.findall(r"ROUTE (\d+) (?:cross|knock) actual=(\d+) step=(\d+) done=(\d+)",log)
    assert len(exits)==10, exits
    for n,(cycle,actual,step,count) in enumerate(exits):
        assert int(cycle)==int(actual)==n+1
        assert int(step)==[0,2,2,3,2,3,2,2,3,1][n], exits[n]
        assert int(count)==[1,3,2,2,3,2,2,3,2,2][n], exits[n]
    assert "USE 2 clue15 Block{minecraft:chiseled_stone_bricks}" in log
    assert "USE 3 clue146 Block{minecraft:lever}" in log
    # Assert return to the authored spawn after the title, independently of
    # how long the client remains in the lobby before the test is closed.
    title = log.index("dev.whiteout.power.EndTitle@")
    assert re.search(r"QA02 [0-9]+ \(7837\.5, 66\.0[0-9]*, 8284\.5\)",log[title:])
    print("SOLO route OK", exits)

if __name__=="__main__":
    check(Path(sys.argv[1]))
