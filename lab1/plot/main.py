import matplotlib.pyplot as plt
import subprocess
import sys
from pathlib import Path

CWD = Path(__file__).resolve().parent.parent
THREADS = [1, 2, 4, 6, 8, 12]

modes = sys.argv[1:] or ["baseline", "mutex", "empty_lock", "striped", "tlc", "dbuf"]

for mode in modes:
    rates = []
    for t in THREADS:
        out = subprocess.run(
            ["./gradlew", "-q", "--console=plain", "bench", f"-Pmode={mode}", f"-Pthreads={t}"],
            cwd=CWD, capture_output=True, text=True, check=True,
        ).stdout
        rate = float(out.strip().splitlines()[-1]) / 1e6
        print(f"{mode}, {t} threads: {rate:.2f} M ops/s", flush=True)
        rates.append(rate)
    plt.plot(THREADS, rates, marker="o", label=mode)

plt.xlabel("Threads")
plt.ylabel("Million ops/s")
plt.xticks(THREADS)
plt.grid(True)
plt.legend()

out_dir = CWD / "results"
out_dir.mkdir(exist_ok=True)
path = out_dir / ("_vs_".join(modes) + ".png")
plt.savefig(path)
print(f"Saved {path}")
