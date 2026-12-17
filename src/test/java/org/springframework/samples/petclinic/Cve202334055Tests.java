/*
 * CVE-2023-34055 characterization test.
 *
 * This deliberately checks the affected dependency behavior without sending
 * network traffic or attempting resource exhaustion. In affected Spring Boot
 * versions, arbitrary HTTP method tokens become distinct metric tag values.
 * A patched version maps non-standard methods to "UNKNOWN" instead.
 */
package org.springframework.samples.petclinic;

import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.boot.actuate.metrics.web.servlet.WebMvcTags;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.samples.petclinic.util.Cve202334055DemoConfiguration.RawMethodMetricsFilter;

import static org.assertj.core.api.Assertions.assertThat;

class Cve202334055Tests {

    @Test
    void nonStandardHttpMethodsCreateDistinctMetricTags() {
        assertThat(methodTag("CVE_TEST_METHOD_A")).isEqualTo("CVE_TEST_METHOD_A");
        assertThat(methodTag("CVE_TEST_METHOD_B")).isEqualTo("CVE_TEST_METHOD_B");
        assertThat(methodTag("CVE_TEST_METHOD_C")).isEqualTo("CVE_TEST_METHOD_C");
    }

    @Test
    void demoFilterCreatesOneMeterForEachRawMethodToken() throws Exception {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        RawMethodMetricsFilter filter = new RawMethodMetricsFilter(registry);

        filter.doFilter(requestWithMethod("CVE_TEST_METHOD_A"), new MockHttpServletResponse(), new MockFilterChain());
        filter.doFilter(requestWithMethod("CVE_TEST_METHOD_B"), new MockHttpServletResponse(), new MockFilterChain());
        filter.doFilter(requestWithMethod("CVE_TEST_METHOD_C"), new MockHttpServletResponse(), new MockFilterChain());

        assertThat(registry.find("petclinic.cve202334055.http.server.requests").counters()).hasSize(3);
    }

    private String methodTag(String method) {
        MockHttpServletRequest request = requestWithMethod(method);
        Tag tag = WebMvcTags.method(request);
        return tag.getValue();
    }

    private MockHttpServletRequest requestWithMethod(String method) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod(method);
        return request;
    }
}
