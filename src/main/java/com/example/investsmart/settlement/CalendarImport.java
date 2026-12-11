package com.example.investsmart.settlement;

import java.time.Clock;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Deliberate operator command. Does not start the application or load local Spring configuration. */
public final class CalendarImport {
    private CalendarImport(){}
    public static void main(String[] args){
        try{
            Map<String,String> options=options(args);
            ReviewedCalendar calendar=CalendarImportReview.read(options);
            if(options.containsKey("--validate")){System.out.println("PASS: calendar CSV shape and contiguous dates. SHA-256: "+calendar.checksum()+". Source review is separate. No database changed.");return;}
            if(!options.containsKey("--reviewed"))throw new IllegalArgumentException("Import requires --reviewed after independently checking source and every date.");
            String url=required("DB_URL");if(!url.startsWith("jdbc:mysql:"))throw new IllegalArgumentException("Calendar import requires a MySQL database.");
            var source=new DriverManagerDataSource(url,required("DB_USERNAME"),required("DB_PASSWORD"));
            var service=new SettlementCalendar(new JdbcTemplate(source),Clock.systemUTC());
            String id=new TransactionTemplate(new DataSourceTransactionManager(source)).execute(status->service.activate(calendar,"OPERATOR_CLI",options.get("--reason")));
            System.out.println("Calendar activated: "+id+"; "+calendar.exchange()+"/"+calendar.segment()+"; "+calendar.days().getFirst().date()+" through "+calendar.days().getLast().date()+". Source review is operator-attested, not inferred from CSV shape.");
        }catch(IllegalArgumentException failure){System.err.println(failure.getMessage());System.exit(1);}
        catch(Exception failure){System.err.println("Calendar operation stopped. Inspect private configuration/schema and retry only after resolving the failure; no raw file/JDBC diagnostics are printed.");System.exit(1);}
    }
    static Map<String,String> options(String[] args){return CalendarImportReview.options(args);}
    private static String required(String name){String value=System.getenv(name);if(value==null||value.isBlank())throw new IllegalArgumentException("Required private setting: "+name);return value;}
}
