"""Verify staged scares independently from the unmodified route in route45.py."""
import re
import sys
from pathlib import Path

log = Path(sys.argv[1]).read_text(encoding="utf8", errors="replace")
assert "FAULT " not in log
assert "dev.whiteout.power.lobby.BoardScreen@" in log
assert "REPLAY thermos Block{whiteout:story_thermos}" in log
samples = re.findall(r'SIGHT (\d+) \(([^)]+)\) seen=(true|false)',log)
for cycle, z, low, high in [(5,8708.5,560,790),(8,9093.5,800,1061)]:
    observations = []
    for tick, pos, seen in samples:
        if low <= int(tick) < high:
            x,y,w=map(float,pos.split(", "))
            observations.append((int(tick), ((x-8704.5)**2+(w-z)**2)**.5, seen == "true"))
    first = next(i for i, sample in enumerate(observations) if sample[2])
    if cycle == 5:
        assert observations[first][1] <= 8, observations
    else:
        # C8 can catch a stationary player and respawn between the 20-tick samples.
        # The story flag belongs to the scene, not the new actor.
        assert observations[0][1] > 8 and not observations[0][2]
        near = next(i for i,sample in enumerate(observations) if sample[1] <= 8)
        assert near <= first and not any(p[2] for p in observations[:near])
    print("C",cycle,"first sampled seen flag at",observations[first][0],"- verify visibility in the frames")
