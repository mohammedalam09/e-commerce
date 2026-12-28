#!/usr/bin/env python3
"""Local read-only Git whitespace checks. Does not test application code."""
from pathlib import Path
import subprocess
import sys
def main():
    root=Path(__file__).resolve().parents[2]
    failed=False
    for args in (["git","diff","--check"],["git","diff","--cached","--check"]):
        print("$ "+" ".join(args),flush=True)
        try:
            result=subprocess.run(args,cwd=root,check=False)
        except OSError as e:
            print(f"NOT RUN: {e}")
            return 2
        print(f"exit={result.returncode}")
        failed |= result.returncode!=0
    print("Untracked files and application tests are NOT checked. Review scope and run actual build/test commands separately.")
    return int(failed)
if __name__=="__main__":
    sys.exit(main())
