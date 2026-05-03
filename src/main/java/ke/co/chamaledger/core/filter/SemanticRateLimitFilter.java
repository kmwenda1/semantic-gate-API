package ke.co.chamaledger.core.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ke.co.chamaledger.core.context.TenantContext;
import ke.co.chamaledger.core.extractor.CostExtractor;
import ke.co.chamaledger.core.extractor.CostExtractorFactory;
import ke.co.chamaledger.core.model.CostPolicy;
import ke.co.chamaledger.core.model.Tenant;
import ke.co.chamaledger.core.ratelimit.RateLimitResult;
import ke.co.chamaledger.core.ratelimit.RateLimitService;
import ke.co.chamaledger.core.repository.CostPolicyRepository;
import ke.co.chamaledger.core.service.UsageRecordService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Set;

@Component
@Order(2)
@RequiredArgsConstructor
@Slf4j
public class SemanticRateLimitFilter extends OncePerRequestFilter {

    private static final String USER_ID_HEADER = "X-User-Id";
    private static final Set<String> SKIP_REQUEST_HEADERS = Set.of(
            "host", "transfer-encoding", "content-length", "authorization"
    );
    private static final Set<String> SKIP_RESPONSE_HEADERS = Set.of(
            "transfer-encoding", "connection"
    );

    @Value("${app.openai.api-key}")
    private String upstreamApiKey;

    private final WebClient webClient;
    private final CostPolicyRepository costPolicyRepository;
    private final CostExtractorFactory extractorFactory;
    private final RateLimitService rateLimitService;
    private final UsageRecordService usageRecordService;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getRequestURI().startsWith("/actuator");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        Tenant tenant = TenantContext.get();
        if (tenant == null) {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized");
            return;
        }

        CostPolicy policy = costPolicyRepository.findByTenantId(tenant.getId()).orElse(null);
        if (policy == null) {
            sendError(response, HttpServletResponse.SC_FORBIDDEN, "No cost policy configured for tenant");
            return;
        }

        String userId = request.getHeader(USER_ID_HEADER);
        String endpoint = request.getRequestURI();
        byte[] requestBody = request.getInputStream().readAllBytes();

        ResponseEntity<byte[]> upstreamResponse;
        try {
            upstreamResponse = proxyToUpstream(request, policy, requestBody);
        } catch (WebClientResponseException ex) {
            writeResponse(response, ex.getStatusCode().value(), ex.getHeaders(),
                    ex.getResponseBodyAsByteArray());
            return;
        } catch (Exception ex) {
            log.error("Upstream proxy error for tenant={}: {}", tenant.getId(), ex.getMessage());
            sendError(response, HttpServletResponse.SC_BAD_GATEWAY, "Upstream unreachable");
            return;
        }

        byte[] responseBodyBytes = upstreamResponse.getBody() != null ? upstreamResponse.getBody() : new byte[0];
        String responseBodyStr = new String(responseBodyBytes, StandardCharsets.UTF_8);

        CostExtractor extractor = extractorFactory.getExtractor(policy.getExtractorType());
        long cost = extractor.extract(responseBodyStr);

        RateLimitResult result = rateLimitService.tryConsume(tenant.getId(), userId, cost, policy);
        if (!result.allowed()) {
            log.warn("Rate limit exceeded: tenant={} user={} cost={}", tenant.getId(), userId, cost);
            response.setStatus(429);
            response.setContentType("application/json");
            response.setHeader("X-RateLimit-Remaining", "0");
            response.getWriter().write("{\"error\":\"rate_limit_exceeded\",\"message\":\"Token budget exhausted\"}");
            return;
        }

        usageRecordService.saveRecord(tenant.getId(), userId, cost, policy.getCostUnit().name(), endpoint);

        writeResponse(response, upstreamResponse.getStatusCode().value(),
                upstreamResponse.getHeaders(), responseBodyBytes);
    }

    private ResponseEntity<byte[]> proxyToUpstream(HttpServletRequest request,
                                                    CostPolicy policy,
                                                    byte[] requestBody) {
        String path = request.getRequestURI();
        String query = request.getQueryString();
        String targetUri = policy.getUpstreamUrl() + path + (query != null ? "?" + query : "");

        WebClient.RequestBodySpec requestSpec = webClient
                .method(HttpMethod.valueOf(request.getMethod()))
                .uri(targetUri)
                .headers(httpHeaders -> {
                    Collections.list(request.getHeaderNames()).forEach(name -> {
                        if (!SKIP_REQUEST_HEADERS.contains(name.toLowerCase())) {
                            httpHeaders.add(name, request.getHeader(name));
                        }
                    });
                    httpHeaders.set(HttpHeaders.AUTHORIZATION, "Bearer " + upstreamApiKey.trim());
                });

        if (requestBody.length > 0) {
            return requestSpec
                    .bodyValue(requestBody)
                    .retrieve()
                    .toEntity(byte[].class)
                    .block();
        }
        return requestSpec
                .retrieve()
                .toEntity(byte[].class)
                .block();
    }

    private void writeResponse(HttpServletResponse response, int status,
                                HttpHeaders headers, byte[] body) throws IOException {
        response.setStatus(status);
        if (headers != null) {
            headers.forEach((name, values) -> {
                if (!SKIP_RESPONSE_HEADERS.contains(name.toLowerCase())) {
                    values.forEach(value -> response.addHeader(name, value));
                }
            });
        }
        if (body != null && body.length > 0) {
            response.getOutputStream().write(body);
        }
    }

    private void sendError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.getWriter().write("{\"error\":\"" + message + "\"}");
    }
}
