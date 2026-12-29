package com.kfp.aams.security;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Iterator;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.MethodParameter;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/**
 * REST API(/api/**) GET(SELECT) 응답 마스킹 어드바이스.
 * JPA/QueryDSL 등 MyBatis 외 경로로 조회된 데이터에서도 현재 회사그룹(corp_gr)이 1700인 경우
 * enc_acct_no / fund_nm 값을 앞 1자리만 노출하고 나머지는 '*'로 마스킹한다.
 * (EncryptedResponseBodyAdvice보다 먼저 실행되도록 HIGHEST_PRECEDENCE 지정)
 */
@Slf4j
@ControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
public class Corp1700MaskingResponseBodyAdvice implements ResponseBodyAdvice<Object> {

    private final ObjectMapper objectMapper;

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        if (!JacksonJsonHttpMessageConverter.class.isAssignableFrom(converterType)) {
            return false;
        }
        Class<?> paramType = returnType.getParameterType();
        return !byte[].class.isAssignableFrom(paramType) && !Resource.class.isAssignableFrom(paramType);
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter returnType, MediaType selectedContentType,
                                  Class<? extends HttpMessageConverter<?>> selectedConverterType,
                                  ServerHttpRequest request, ServerHttpResponse response) {
        if (body == null) {
            return null;
        }
        if (!HttpMethod.GET.equals(request.getMethod())) {
            return body;
        }
        String path = request.getURI().getPath();
        if (path == null || !path.startsWith("/api/")) {
            return body;
        }
        if (!Corp1700MaskingSupport.isCorpGr1700()) {
            return body;
        }

        try {
            JsonNode root = objectMapper.valueToTree(body);
            if (maskJsonNode(root)) {
                // Jackson 2 트리를 Jackson 3 HTTP 변환기에 직접 전달하면 JSON 구조가 바뀐다.
                try (JsonParser parser = root.traverse(objectMapper)) {
                    return objectMapper.readerFor(Object.class)
                            .with(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
                            .readValue(parser);
                }
            }
            return body;
        } catch (Exception e) {
            log.warn("[Corp1700MaskingResponseBodyAdvice] 응답 마스킹 중 예외 발생 ({}): {}", path, e.getMessage());
            return body;
        }
    }

    private boolean maskJsonNode(JsonNode node) {
        if (node == null) {
            return false;
        }
        boolean modified = false;
        if (node instanceof ObjectNode objNode) {
            Iterator<Map.Entry<String, JsonNode>> fields = objNode.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> entry = fields.next();
                String key = entry.getKey();
                JsonNode val = entry.getValue();
                if (Corp1700MaskingSupport.isMaskTargetField(key) && val != null && val.isTextual()) {
                    String original = val.asText();
                    String masked = Corp1700MaskingSupport.maskKeepFirstChar(original);
                    if (!original.equals(masked)) {
                        objNode.put(key, masked);
                        modified = true;
                    }
                } else if (maskJsonNode(val)) {
                    modified = true;
                }
            }
        } else if (node instanceof ArrayNode arrNode) {
            for (JsonNode item : arrNode) {
                if (maskJsonNode(item)) {
                    modified = true;
                }
            }
        }
        return modified;
    }
}
