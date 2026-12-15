import matplotlib.pyplot as plt
from common import RESULTS, build, run
from statistics import mean

PARTITIONS = [1, 2, 4, 8]

build()
for level in (1, 2):
    times = []
    for p in PARTITIONS:
        ms = mean(run(level, p)[0] for _ in range(3))
        times.append(ms)
        print(f"Level {level}, P={p}: {ms:.1f} ms", flush=True)
    plt.plot(PARTITIONS, times, marker="o", label=f"Level {level}")

plt.xticks(PARTITIONS)
plt.xlabel("partitions")
plt.ylabel("ms")
plt.ylim(bottom=0)
plt.legend()
plt.savefig(RESULTS / "time.png")
