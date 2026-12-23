package com.kfp.aams.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.http.converter.ByteArrayHttpMessageConverter;
import org.springframework.http.converter.HttpMessageConverters;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;

import com.kfp.aams.security.interceptor.ViewAccessInterceptor;
import com.kfp.aams.security.CompanyGroupAuthorizationInterceptor;
import com.kfp.aams.security.PastDateMutationLockInterceptor;
import com.kfp.aams.security.ProgramActionAuthorizationInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Web MVC & Jackson Configuration
 * Defines ObjectMapper Bean with JavaTimeModule (JSR-310) support for LocalDateTime/LocalDate,
 * and ensures ByteArrayHttpMessageConverter has the highest precedence to prevent byte[] responses
 * (such as HTML reports, PDF, Excel) from being serialized as Base64 JSON strings.
 */
@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final ViewAccessInterceptor viewAccessInterceptor;
    private final CompanyGroupAuthorizationInterceptor companyGroupAuthorizationInterceptor;
    private final ProgramActionAuthorizationInterceptor programActionAuthorizationInterceptor;
    private final PastDateMutationLockInterceptor pastDateMutationLockInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(viewAccessInterceptor)
                .addPathPatterns("/views/**", "/api/**")
                .excludePathPatterns("/views/common/**", "/api/common/security-config");
        registry.addInterceptor(companyGroupAuthorizationInterceptor)
                .addPathPatterns("/api/**");
        registry.addInterceptor(programActionAuthorizationInterceptor)
                .addPathPatterns("/api/**");
        registry.addInterceptor(pastDateMutationLockInterceptor)
                .addPathPatterns("/api/**");
    }

    @Bean
    @Primary
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        JavaTimeModule javaTimeModule = new JavaTimeModule();
        javaTimeModule.addDeserializer(java.time.LocalDate.class, new com.fasterxml.jackson.databind.JsonDeserializer<>() {
            @Override
            public java.time.LocalDate deserialize(com.fasterxml.jackson.core.JsonParser p, com.fasterxml.jackson.databind.DeserializationContext ctxt) throws java.io.IOException {
                return parseLocalDate(p.getText());
            }
        });
        mapper.registerModule(javaTimeModule);
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return mapper;
    }

    @Override
    public void addFormatters(org.springframework.format.FormatterRegistry registry) {
        registry.addConverter(new org.springframework.core.convert.converter.Converter<String, java.time.LocalDate>() {
            @Override
            public java.time.LocalDate convert(String source) {
                return parseLocalDate(source);
            }
        });
    }

    public static java.time.LocalDate parseLocalDate(String source) {
        if (source == null || source.trim().isEmpty()) {
            return null;
        }
        String clean = source.trim().replace(".", "-").replace("/", "-");
        if (clean.contains("-")) {
            String[] parts = clean.split("-");
            if (parts.length == 3) {
                try {
                    int year = Integer.parseInt(parts[0]);
                    int month = Integer.parseInt(parts[1]);
                    int day = Integer.parseInt(parts[2]);
                    return java.time.LocalDate.of(year, month, day);
                } catch (Exception ignored) {}
            }
            return java.time.LocalDate.parse(clean, java.time.format.DateTimeFormatter.ISO_LOCAL_DATE);
        }
        if (clean.length() == 8 && clean.chars().allMatch(Character::isDigit)) {
            return java.time.LocalDate.parse(clean, java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd"));
        }
        return java.time.LocalDate.parse(clean);
    }

    @Override
    public void configureMessageConverters(HttpMessageConverters.ServerBuilder builder) {
        // 1. ByteArrayHttpMessageConverter를 최상단(0순위)에 배치:
        // byte[] 응답(HTML 리포트, PDF, 엑셀 등)이 Jackson에 의해 Base64 인코딩 문자열로 변환되는 현상 원천 차단
        ByteArrayHttpMessageConverter byteArrayConverter = new ByteArrayHttpMessageConverter();
        List<MediaType> byteTypes = new ArrayList<>();
        byteTypes.add(MediaType.APPLICATION_OCTET_STREAM);
        byteTypes.add(MediaType.APPLICATION_PDF);
        byteTypes.add(MediaType.TEXT_HTML);
        byteTypes.add(new MediaType("text", "html", StandardCharsets.UTF_8));
        byteTypes.add(MediaType.ALL);
        byteArrayConverter.setSupportedMediaTypes(byteTypes);

        // 2. StringHttpMessageConverter (UTF-8 기본 적용)
        StringHttpMessageConverter stringConverter = new StringHttpMessageConverter(StandardCharsets.UTF_8);

        // 3. JacksonJsonHttpMessageConverter (Spring 7 / Jackson 3 표준 JSON 변환기) 설정
        SimpleModule localDateModule = new SimpleModule();
        localDateModule.addDeserializer(java.time.LocalDate.class, new ValueDeserializer<>() {
            @Override
            public java.time.LocalDate deserialize(JsonParser p, DeserializationContext ctxt) {
                return parseLocalDate(p.getString());
            }
        });
        JsonMapper jsonMapper = JsonMapper.builder()
                .addModule(localDateModule)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .build();

        JacksonJsonHttpMessageConverter jacksonConverter = new JacksonJsonHttpMessageConverter(jsonMapper);
        MediaType textHtmlUtf8 = new MediaType("text", "html", StandardCharsets.UTF_8);
        MediaType appJsonUtf8 = new MediaType("application", "json", StandardCharsets.UTF_8);

        List<MediaType> mediaTypes = new ArrayList<>(jacksonConverter.getSupportedMediaTypes());
        if (!mediaTypes.contains(MediaType.APPLICATION_JSON)) {
            mediaTypes.add(MediaType.APPLICATION_JSON);
        }
        if (!mediaTypes.contains(appJsonUtf8)) {
            mediaTypes.add(appJsonUtf8);
        }
        // DTO 객체 직렬화 호환을 위해 text/html 도 지원하되, byte[]는 앞선 ByteArrayHttpMessageConverter가 우선 처리
        if (!mediaTypes.contains(MediaType.TEXT_HTML)) {
            mediaTypes.add(MediaType.TEXT_HTML);
        }
        if (!mediaTypes.contains(textHtmlUtf8)) {
            mediaTypes.add(textHtmlUtf8);
        }
        jacksonConverter.setSupportedMediaTypes(mediaTypes);

        builder.withStringConverter(stringConverter)
                .withJsonConverter(jacksonConverter)
                .configureMessageConvertersList(converters -> {
                    converters.removeIf(ByteArrayHttpMessageConverter.class::isInstance);
                    converters.add(0, byteArrayConverter);
                });
    }
}
