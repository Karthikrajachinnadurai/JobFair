import asyncio
import os
from contextlib import asynccontextmanager
from datetime import datetime

from dotenv import load_dotenv
from fastapi import FastAPI

from sync import run_sync
from mail_sync import run_mail_sync

load_dotenv()

INTERVAL = int(os.getenv("SYNC_INTERVAL_SECONDS", "15"))
AUTO_SYNC = os.getenv("AUTO_SYNC_ENABLED", "true").lower() == "true"
SEND_MAIL = os.getenv("SEND_MAIL", "false").lower() == "true"

lock = asyncio.Lock()
last_run = {"time": None, "full": None, "saved": 0, "bad": 0, "mailed": 0, "error": None}


def one_cycle(full=False):
    """The real work: runs in a background thread."""
    saved, skipped, bad = run_sync(full)
    sent, failed = run_mail_sync() if SEND_MAIL else (0, 0)
    return len(saved), len(bad), sent


async def run_once(full=False):
    async with lock:                       # never run two cycles at the same time
        try:
            saved, bad, mailed = await asyncio.to_thread(one_cycle, full)
            last_run.update(time=datetime.now().isoformat(timespec="seconds"),
                            full=full, saved=saved, bad=bad, mailed=mailed, error=None)
            if saved or mailed or full:
                print(f"{datetime.now():%H:%M:%S}  full={full}  saved={saved}  "
                      f"bad={bad}  mailed={mailed}")
        except Exception as e:             # one failure must not stop the loop
            last_run.update(time=datetime.now().isoformat(timespec="seconds"),
                            full=full, error=str(e))
            print("SYNC ERROR:", e)


async def loop():
    await run_once(full=True)              # first run after start: full scan (catch-up)
    while True:
        await asyncio.sleep(INTERVAL)
        await run_once()                   # then: only new rows


@asynccontextmanager
async def lifespan(app):
    task = asyncio.create_task(loop()) if AUTO_SYNC else None
    yield
    if task:
        task.cancel()


app = FastAPI(lifespan=lifespan)


@app.get("/health")
def health():
    return {"status": "ok", "auto_sync": AUTO_SYNC, "send_mail": SEND_MAIL,
            "interval_seconds": INTERVAL, "last_run": last_run}


@app.post("/import/run")
async def import_now():
    await run_once(full=True)              # "Sync now" = full scan, picks up fixed bad rows
    return last_run