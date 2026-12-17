/*
 * Intentionally vulnerable, opt-in demonstration of CVE-2023-34055.
 *
 * Do not enable this configuration outside an isolated local demo.
 */
package org.springframework.samples.petclinic.util;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Reproduces the vulnerable metric-tagging pattern behind CVE-2023-34055:
 * arbitrary HTTP method tokens are used directly as meter tags. Each distinct
 * token creates another meter and can therefore consume unbounded memory.
 */
@Configuration
@Profile("cve-2023-34055-demo")
@ConditionalOnProperty(name = "petclinic.cve-2023-34055-demo.enabled", havingValue = "true")
public class Cve202334055DemoConfiguration {

    @Bean
    FilterRegistrationBean<RawMethodMetricsFilter> cve202334055Filter(MeterRegistry meterRegistry) {
        FilterRegistrationBean<RawMethodMetricsFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new RawMethodMetricsFilter(meterRegistry));
        registration.setOrder(Integer.MIN_VALUE);
        return registration;
    }

    public static final class RawMethodMetricsFilter extends OncePerRequestFilter {

        private static final String METRIC_NAME = "petclinic.cve202334055.http.server.requests";

        private final MeterRegistry meterRegistry;

        public RawMethodMetricsFilter(MeterRegistry meterRegistry) {
            this.meterRegistry = meterRegistry;
        }

        @Override
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                FilterChain filterChain) throws ServletException, IOException {
            meterRegistry.counter(METRIC_NAME, "method", request.getMethod()).increment();
            filterChain.doFilter(request, response);
        }
    }
}
