import matplotlib.pyplot as plt

from common import RESULTS, build, run

LEVELS = [1, 2, 4]

build()
records = []
for level in LEVELS:
    _, record = run(level, 4)
    records.append(record)
    print(f"Level {level}: records={record}")

bars = plt.bar([f"Level {level}" for level in LEVELS], records)
plt.bar_label(bars, padding=3)
plt.margins(y=0.12)
plt.ylabel("records")
plt.savefig(RESULTS / "records.png")
