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
last_run = {"time": None, "saved": 0, "bad": 0, "mailed": 0, "error": None}


def one_cycle():
    """The real work: runs in a background thread."""
    saved, skipped, bad = run_sync()
    sent, failed = run_mail_sync() if SEND_MAIL else (0, 0)
    return len(saved), len(bad), sent


async def run_once():
    async with lock:                       # never run two cycles at the same time
        try:
            saved, bad, mailed = await asyncio.to_thread(one_cycle)
            last_run.update(time=datetime.now().isoformat(timespec="seconds"),
                            saved=saved, bad=bad, mailed=mailed, error=None)
            if saved or mailed:
                print(f"{datetime.now():%H:%M:%S}  saved={saved}  bad={bad}  mailed={mailed}")
        except Exception as e:             # one failure must not stop the loop
            last_run.update(time=datetime.now().isoformat(timespec="seconds"), error=str(e))
            print("SYNC ERROR:", e)


async def loop():
    while True:
        await run_once()
        await asyncio.sleep(INTERVAL)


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
    await run_once()
    return last_run