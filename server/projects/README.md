# Parliament data fetchers

This directory contains Python modules that fetch proposal and voting data from parliament APIs and store it in the database. The Java app invokes these via `DownloadJob` on a scheduled interval.

## Structure

```
projects/
  sweden/       — Riksdag (Swedish parliament)
  eu/           — European Parliament
  logging_setup.py
```

Each sub-package exposes a `get_chronjob.py` with a `run()` function that the Java process calls via subprocess.

## Sweden

Polls the [Riksdag open data API](https://data.riksdagen.se/) for new proposals (*betänkanden*, *motioner*, *propositioner*) and their associated votes. Progress is tracked in `scripts/offset.txt` so restarts resume where they left off.

## EU

Polls the [EU Parliament open data API](https://data.europarl.europa.eu/api/v2) for plenary decisions and their vote breakdowns. Progress is tracked in `scripts/offset-eu.txt` (format `year:offset`).

## Configuration

The fetchers read database credentials and other settings from the `.env` file at the repository root (via `python-dotenv`). The `PARLIAMENT` variable in `.env` determines which fetcher the Java app runs.

## Running manually

```
cd server
python3 -m projects.sweden.get_chronjob   # or projects.eu.get_chronjob
```
