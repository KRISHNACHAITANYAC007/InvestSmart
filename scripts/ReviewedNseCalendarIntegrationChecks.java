package com.example.investsmart.settlement;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Map;

/** Exact production-parser and CLI preflight on immutable, review-only NSE fixtures. No DB. */
public final class ReviewedNseCalendarIntegrationChecks {
    private static int checks;
    private static void check(boolean ok) { if (!ok) throw new AssertionError("Calendar integration check " + (checks + 1)); checks++; }
    private static void verify(Path path, String segment, String expectedSha, String source,
                               String trade, String expectedSettlement, int expectedRows) throws Exception {
        String[] args = {"--file", path.toString(), "--exchange", "NSE", "--segment", segment,
                         "--source", source, "--validate", "--sha256", expectedSha};
        Map<String, String> opts = CalendarImportReview.options(args);
        ReviewedCalendar cal = CalendarImportReview.read(opts);
        check(cal.exchange().equals("NSE") && cal.segment().equals(segment));
        check(cal.checksum().equals(expectedSha));
        check(cal.days().size() == expectedRows);
        check(cal.days().getFirst().date().equals(LocalDate.parse(trade)) || segment.equals("FNO"));
        LocalDate td = LocalDate.parse(trade), settlement = LocalDate.parse(expectedSettlement);
        check(cal.days().stream().anyMatch(d -> d.date().equals(td) && d.tradingOpen()));
        check(cal.days().stream().filter(d -> d.date().isAfter(td) && d.settlementOpen())
                .findFirst().orElseThrow().date().equals(settlement));
        Path changed = Files.createTempFile("nse-calendar-parser-tamper-", ".csv");
        try {
            byte[] mutated = Files.readAllBytes(path); mutated[mutated.length - 2] ^= 1;
            Files.write(changed, mutated);
            String[] altered = args.clone(); altered[1] = changed.toString();
            try { CalendarImportReview.read(CalendarImportReview.options(altered));
                  throw new AssertionError("Tampered calendar was accepted"); }
            catch (IllegalArgumentException expected) { checks++; }
        } finally { Files.deleteIfExists(changed); }
        String[] reviewed = {"--file", path.toString(), "--exchange", "NSE", "--segment", segment,
                "--source", source, "--reviewed", "--sha256", expectedSha,
                "--reason", "Synthetic parser compatibility only; not approval"};
        check(CalendarImportReview.read(CalendarImportReview.options(reviewed)).checksum().equals(expectedSha));
    }
    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Provide the repository root path.");
        Path root = Path.of(args[0]);
        verify(root.resolve("docs/preparation/calendars/NSE_EQUITY_2026-11-13_to_2026-11-17_REVIEW_ONLY.csv"),
                "EQUITY", "11fa0d7118f755843f586fd9d021be466be26d1c043e794b8bae290b0299e395",
                "https://nsearchives.nseindia.in/content/circulars/CMPT76729.pdf",
                "2026-11-13", "2026-11-16", 5);
        verify(root.resolve("docs/preparation/calendars/NSE_FNO_2026-12-16_to_2026-12-30_REVIEW_ONLY.csv"),
                "FNO", "f857b8d4739c2bfcc972c782801378ee56640bb5320b11d8464a3079365dfad4",
                "https://www.archive.nseclearing.in/content/circulars/CMPT77279.pdf",
                "2026-12-29", "2026-12-30", 15);
        verify(root.resolve("docs/preparation/calendars/NSE_EQUITY_2026-12-01_to_2026-12-31_REVIEW_ONLY.csv"),
                "EQUITY", "c16d128457729a0474893af24fffd465c02255875f7605fc7401e4c10881e1d4",
                "https://nsearchives.nseindia.com/content/circulars/CMPT77281.pdf",
                "2026-12-01", "2026-12-02", 31);
        System.out.println("PASS: " + checks + " exact-byte NSE parser/import-preflight compatibility checks; no database accessed");
    }
}
