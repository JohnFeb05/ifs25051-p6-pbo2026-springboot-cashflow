package org.delcom.ifs25051springbootcashflow.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Memberi cache panjang untuk aset build Vaadin yang namanya memakai hash
 * (/VAADIN/build/*), supaya Lighthouse tidak menandai "efficient cache policy".
 */
@Component
public class StaticCacheFilter extends OncePerRequestFilter {

    private static final String CACHE_VALUE = "public, max-age=31536000, immutable";

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return !(path.startsWith("/VAADIN/build/")
                && (path.endsWith(".js") || path.endsWith(".css") || path.endsWith(".woff2")));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        // Wrapper agar header dari handler berikutnya tidak menimpa nilai cache ini.
        HttpServletResponse wrapped = new HttpServletResponseWrapper(response) {
            @Override
            public void setHeader(String name, String value) {
                if (!"Cache-Control".equalsIgnoreCase(name)) {
                    super.setHeader(name, value);
                }
            }

            @Override
            public void addHeader(String name, String value) {
                if (!"Cache-Control".equalsIgnoreCase(name)) {
                    super.addHeader(name, value);
                }
            }
        };
        response.setHeader("Cache-Control", CACHE_VALUE);
        chain.doFilter(request, wrapped);
    }
}
