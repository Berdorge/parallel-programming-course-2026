import re
import subprocess
from pathlib import Path
from time import perf_counter

ROOT = Path(__file__).resolve().parents[1]
RESULTS = ROOT / "results"


def build():
    subprocess.run(["./student-java/build.sh"], cwd=ROOT, check=True)
    RESULTS.mkdir(exist_ok=True)


def run(level, parts):
    start = perf_counter()
    output = subprocess.check_output(
        ["./student-java/run.sh", "--level", str(level), "--partitions", str(parts)],
        cwd=ROOT, text=True,
    )
    ms = (perf_counter() - start) * 1000
    shuffle = int(re.search(r"shuffle=(\d+)", output)[1])
    return ms, shuffle
