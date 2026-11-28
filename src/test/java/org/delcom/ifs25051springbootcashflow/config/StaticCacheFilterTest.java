package org.delcom.ifs25051springbootcashflow.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StaticCacheFilterTest {

    private static final String CACHE_VALUE = "public, max-age=31536000, immutable";

    private final StaticCacheFilter filter = new StaticCacheFilter();

    private static MockHttpServletRequest request(String uri) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", uri);
        request.setRequestURI(uri);
        return request;
    }

    @Test
    void onlyHashedVaadinBuildAssetsAreFiltered() {
        assertFalse(filter.shouldNotFilter(request("/VAADIN/build/app-abc.js")));
        assertFalse(filter.shouldNotFilter(request("/VAADIN/build/app-abc.css")));
        assertFalse(filter.shouldNotFilter(request("/VAADIN/build/font-abc.woff2")));
        assertTrue(filter.shouldNotFilter(request("/VAADIN/build/image.png")));
        assertTrue(filter.shouldNotFilter(request("/other/app.js")));
        assertTrue(filter.shouldNotFilter(request("/")));
    }

    @Test
    void longCacheIsSetAndLaterCacheControlHeadersAreIgnored() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (req, res) -> {
            HttpServletResponse wrapped = (HttpServletResponse) res;
            wrapped.setHeader("Cache-Control", "no-cache");
            wrapped.addHeader("cache-control", "no-store");
            wrapped.setHeader("X-Test", "1");
            wrapped.addHeader("X-Test", "2");
        };

        filter.doFilter(request("/VAADIN/build/app-abc.js"), response, chain);

        assertEquals(CACHE_VALUE, response.getHeader("Cache-Control"));
        assertEquals(List.of(CACHE_VALUE), response.getHeaders("Cache-Control"));
        assertEquals(List.of("1", "2"), response.getHeaders("X-Test"));
    }

    @Test
    void otherPathsPassThroughUntouched() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (req, res) -> ((HttpServletResponse) res).setHeader("Cache-Control", "no-cache");

        filter.doFilter(request("/profile"), response, chain);

        assertEquals("no-cache", response.getHeader("Cache-Control"));
        assertNull(response.getHeader("X-Test"));
    }
}
