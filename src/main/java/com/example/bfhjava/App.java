package com.example.bfhjava;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import reactor.core.publisher.Mono;

import java.util.Map;

@SpringBootApplication
public class App {

  private static final String NAME  = "Koushik Reddy";
  private static final String REGNO = "22Bce1766";
  private static final String EMAIL = "koushikreddyg096@gmail.com";

  public static void main(String[] args) {
    SpringApplication.run(App.class, args);
  }

  @Bean
  WebClient webClient() {
    return WebClient.builder()
        .baseUrl("https://bfhldevapigw.healthrx.co.in")
        .build();
  }

  @Bean
  ApplicationRunner runner(WebClient client) {
    return args -> {
      try {
        var body = Map.of("name", NAME, "regNo", REGNO, "email", EMAIL);

        GenerateResp resp = client.post()
            .uri("/hiring/generateWebhook/JAVA")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(body)
            .retrieve()
            .bodyToMono(GenerateResp.class)
            .block();

        if (resp == null || resp.accessToken == null) {
          throw new RuntimeException("Failed: no token in response");
        }

        String finalSql = pickSqlByRegNo(REGNO);
        String webhook = resp.webhook != null && !resp.webhook.isBlank()
            ? resp.webhook
            : "https://bfhldevapigw.healthrx.co.in/hiring/testWebhook/JAVA";

        client.post()
            .uri(webhook)
            .header(HttpHeaders.AUTHORIZATION, resp.accessToken)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(Map.of("finalQuery", finalSql))
            .retrieve()
            .bodyToMono(SubmitResp.class)
            .onErrorResume(ex -> Mono.empty())
            .block();
      } catch (Exception e) {
        e.printStackTrace();
      }
    };
  }

  private static String pickSqlByRegNo(String regNo) {
    String digits = regNo.replaceAll("[^0-9]", "");
    if (digits.length() < 2) digits = String.format("%02d", Integer.parseInt(digits));
    int lastTwo = Integer.parseInt(digits.substring(digits.length() - 2));
    boolean odd = (lastTwo % 2) != 0;
    return odd ? sqlQ1() : sqlQ2();
  }

  private static String sqlQ1() {
    return """
      SELECT 
          p.AMOUNT AS SALARY,
          CONCAT(e.FIRST_NAME, ' ', e.LAST_NAME) AS NAME,
          TIMESTAMPDIFF(YEAR, e.DOB, CURDATE()) AS AGE,
          d.DEPARTMENT_NAME
      FROM PAYMENTS p
      JOIN EMPLOYEE e ON p.EMP_ID = e.EMP_ID
      JOIN DEPARTMENT d ON e.DEPARTMENT = d.DEPARTMENT_ID
      WHERE DAY(p.PAYMENT_TIME) <> 1
      ORDER BY p.AMOUNT DESC
      LIMIT 1;
      """;
  }

  private static String sqlQ2() {
    return """
      SELECT 
          e.EMP_ID,
          e.FIRST_NAME,
          e.LAST_NAME,
          d.DEPARTMENT_NAME,
          COUNT(e2.EMP_ID) AS YOUNGER_EMPLOYEES_COUNT
      FROM EMPLOYEE e
      JOIN DEPARTMENT d ON e.DEPARTMENT = d.DEPARTMENT_ID
      LEFT JOIN EMPLOYEE e2
          ON e.DEPARTMENT = e2.DEPARTMENT
          AND e2.DOB > e.DOB
      GROUP BY e.EMP_ID, e.FIRST_NAME, e.LAST_NAME, d.DEPARTMENT_NAME
      ORDER BY e.EMP_ID DESC;
      """;
  }

  @JsonIgnoreProperties(ignoreUnknown = true)
  static class GenerateResp {
    @JsonProperty("webhook") public String webhook;
    @JsonProperty("accessToken") public String accessToken;
  }

  @JsonIgnoreProperties(ignoreUnknown = true)
  static class SubmitResp {
    public String status;
    public String message;
  }
}
