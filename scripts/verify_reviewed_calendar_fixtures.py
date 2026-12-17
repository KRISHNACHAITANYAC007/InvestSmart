"""Bounded, read-only regression guard for December 2026 NSE source-derived calendar fixtures."""
import csv
import hashlib
import io
import sys
from datetime import date, timedelta
from pathlib import Path

BASE = Path(__file__).resolve().parent.parent / 'docs' / 'preparation' / 'calendars'
FIXTURES = {
    'NSE_EQUITY_2026-12-01_to_2026-12-31_REVIEW_ONLY.csv': {
        'first': date(2026, 12, 1), 'last': date(2026, 12, 31),
        'trading': [1, 2, 3, 4, 7, 8, 9, 10, 11, 14, 15, 16, 17, 18, 21, 22, 23, 24, 28, 29, 30, 31], 'month': 12,
        'next': {'2026-12-01': '2026-12-02',
                 '2026-12-02': '2026-12-03',
                 '2026-12-03': '2026-12-04',
                 '2026-12-04': '2026-12-07',
                 '2026-12-07': '2026-12-08',
                 '2026-12-08': '2026-12-09',
                 '2026-12-09': '2026-12-10',
                 '2026-12-10': '2026-12-11',
                 '2026-12-11': '2026-12-14',
                 '2026-12-14': '2026-12-15',
                 '2026-12-15': '2026-12-16',
                 '2026-12-16': '2026-12-17',
                 '2026-12-17': '2026-12-18',
                 '2026-12-18': '2026-12-21',
                 '2026-12-21': '2026-12-22',
                 '2026-12-22': '2026-12-23',
                 '2026-12-23': '2026-12-24',
                 '2026-12-24': '2026-12-28',
                 '2026-12-28': '2026-12-29',
                 '2026-12-29': '2026-12-30',
                 '2026-12-30': '2026-12-31'},
        'sha256': 'c16d128457729a0474893af24fffd465c02255875f7605fc7401e4c10881e1d4',
    },
    'NSE_EQUITY_2026-11-13_to_2026-11-17_REVIEW_ONLY.csv': {
        'first': date(2026, 11, 13), 'last': date(2026, 11, 17),
        'trading': [13, 16, 17], 'month': 11,
        'next': {'2026-11-13': '2026-11-16', '2026-11-16': '2026-11-17'},
        'sha256': '11fa0d7118f755843f586fd9d021be466be26d1c043e794b8bae290b0299e395',
    },
    'NSE_FNO_2026-12-16_to_2026-12-30_REVIEW_ONLY.csv': {
        'first': date(2026, 12, 16), 'last': date(2026, 12, 30),
        'trading': [16, 17, 18, 21, 22, 23, 24, 28, 29, 30], 'month': 12,
        'next': {'2026-12-16': '2026-12-17', '2026-12-17': '2026-12-18',
                 '2026-12-18': '2026-12-21', '2026-12-21': '2026-12-22',
                 '2026-12-22': '2026-12-23', '2026-12-23': '2026-12-24',
                 '2026-12-24': '2026-12-28', '2026-12-28': '2026-12-29',
                 '2026-12-29': '2026-12-30'},
        'sha256': 'f857b8d4739c2bfcc972c782801378ee56640bb5320b11d8464a3079365dfad4',
    },
}

def verify(name, raw):
    cfg = FIXTURES[name]
    if hashlib.sha256(raw).hexdigest() != cfg['sha256']:
        raise AssertionError('Review-only fixture SHA-256 changed: ' + name)
    text = raw.decode('utf-8', errors='strict')
    if not text.endswith('\n') or '\r' in text:
        raise AssertionError('Expected reviewed LF UTF-8 file: ' + name)
    rows = list(csv.DictReader(io.StringIO(text, newline='')))
    if not rows or list(rows[0]) != ['date','trading_open','settlement_open','note']:
        raise AssertionError('Incompatible ReviewedCalendar header: ' + name)
    expected_count = (cfg['last'] - cfg['first']).days + 1
    if len(rows) != expected_count:
        raise AssertionError('Coverage mismatch: ' + name)
    opens = {date(2026, cfg['month'], x) for x in cfg['trading']}
    for i, row in enumerate(rows):
        day = date.fromisoformat(row['date'])
        expected_day = cfg['first'] + timedelta(days=i)
        expected_flag = str(day in opens).lower()
        if day != expected_day or row['trading_open'] != expected_flag or row['settlement_open'] != expected_flag or not row['note']:
            raise AssertionError('Date/flag/notes mismatch on row ' + str(i + 2))
    actual = {r['date']: r for r in rows}
    for trade, settlement in cfg['next'].items():
        assert actual[trade]['trading_open'] == 'true'
        assert actual[settlement]['settlement_open'] == 'true'
        dates = [r['date'] for r in rows if r['date'] > trade and r['settlement_open'] == 'true']
        if dates[0] != settlement:
            raise AssertionError('Trade/settlement pair mismatch: ' + trade)
    return len(rows), len(opens), len(cfg['next'])

def main():
    for name in FIXTURES:
        n, opened, links = verify(name, (BASE/name).read_bytes())
        print(f'PASS {name}: rows={n}, open={opened}, settlement pairs={links}, exact SHA-256 PASS')
    # The detector must reject changed file bytes; no mutable files are touched.
    for name in FIXTURES:
        altered = bytearray((BASE/name).read_bytes())
        altered[-2] ^= 1
        try:
            verify(name, bytes(altered))
        except AssertionError:
            print(f'PASS tamper rejection: {name}')
        else:
            raise AssertionError('Tampered fixture unexpectedly accepted')
    print('PASS: source-specific fixture checks, no database touched; source amendments/operator approval remain separate.')

if __name__ == '__main__':
    try: main()
    except Exception as exc:
        print('FAIL: ' + str(exc), file=sys.stderr)
        sys.exit(1)
