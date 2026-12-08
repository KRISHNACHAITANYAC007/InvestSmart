package com.example.investsmart.trading;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
/** Covers denied requests before authentication as well as successful financial responses. */
@Component @Order(Ordered.HIGHEST_PRECEDENCE+10)
public class AfterMarketNoStoreFilter extends OncePerRequestFilter {
    @Override protected boolean shouldNotFilter(HttpServletRequest request){String path=request.getRequestURI(),base=request.getContextPath()+"/orders/after-market";String baskets=request.getContextPath()+"/orders/baskets";return !(path.equals(base)||path.startsWith(base+"/")||path.equals(baskets)||path.startsWith(baskets+"/"));}
    @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)throws ServletException,IOException{
        response.setHeader("Cache-Control","no-store");response.setHeader("Pragma","no-cache");chain.doFilter(request,response);
    }
}
