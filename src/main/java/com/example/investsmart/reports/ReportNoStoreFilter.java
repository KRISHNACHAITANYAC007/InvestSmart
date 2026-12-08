package com.example.investsmart.reports;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Runs before authentication so denied financial-report requests also prohibit caching. */
@Component @Order(Ordered.HIGHEST_PRECEDENCE+10)
public class ReportNoStoreFilter extends OncePerRequestFilter {
    @Override protected boolean shouldNotFilter(HttpServletRequest request){String route=request.getRequestURI();String base=request.getContextPath()+"/reports/";String portfolio=request.getContextPath()+"/portfolio/";return !route.startsWith(portfolio+"saved-derivatives/")&&!java.util.Set.of(base+"journal-period",base+"combined-financial",base+"combined-financial/export",portfolio+"saved-listed",portfolio+"saved-funds",portfolio+"saved-combined").contains(route);}
    @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)throws ServletException,IOException{
        response.setHeader("Cache-Control","no-store");response.setHeader("Pragma","no-cache");chain.doFilter(request,response);
    }
}
