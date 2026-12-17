package com.brightforth.hakikisha.clients;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

/** Builds clients for calls to other Brightforth services. Timeouts are always set, and nothing is retried automatically. */
public final class HttpClients {
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);

    private HttpClients() {}

    /** For {@code /internal} endpoints. Every request carries the shared service key. */
    public static <T> T internal(Class<T> type, String baseUrl, String internalKey, Duration readTimeout) {
        HttpClient http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(CONNECT_TIMEOUT).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(readTimeout);
        RestClient client = RestClient.builder().baseUrl(baseUrl.replaceAll("/+$", "")).requestFactory(factory)
                .defaultHeader("X-Internal-Api-Key", internalKey).build();
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(client)).build().createClient(type);
    }
}
