package org.yearup.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.concurrent.Semaphore;

@Component
public class OllamaClient
{
    private final RestClient restClient;
    private final String model;

    // Limit simultaneous AI requests to avoid overwhelming the local computer
    private final Semaphore requestLimit = new Semaphore(1);

    public OllamaClient(@Value("${ollama.base-url}") String baseUrl,
                        @Value("${ollama.model}") String model)
    {
        this.model = model;

        // Configure timeouts so the application does not wait indefinitely
        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(5000);
        factory.setReadTimeout(120000);

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }

    public String generate(String systemPrompt, String customerQuestion)
    {
        // Prevent multiple requests from overwhelming the local AI model
        if (!requestLimit.tryAcquire())
        {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "The shopping assistant is busy. Please try again shortly.");
        }

        try
        {
            // Prepare the instructions and customer question for the AI model
            Map<String, Object> request = Map.of(
                    "model", model,
                    "stream", false,
                    "messages", List.of(
                            Map.of("role", "system", "content", systemPrompt),
                            Map.of("role", "user", "content", customerQuestion)
                    ),
                    "options", Map.of(
                            "temperature", 0.2,
                            "num_ctx", 8192,
                            "num_predict", 350
                    )
            );

            // Send the request to the locally running Ollama server
            Map<?, ?> response = restClient.post()
                    .uri("/api/chat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(Map.class);

            // Extract the generated answer from the AI response
            if (response != null
                    && response.get("message") instanceof Map<?, ?> message
                    && message.get("content") instanceof String answer
                    && !answer.isBlank())
            {
                return answer;
            }

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "The shopping assistant returned an empty response.");
        }
        catch (RestClientException exception)
        {
            // Handle unavailable AI services without crashing EasyShop
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "The shopping assistant is temporarily unavailable.");
        }
        finally
        {
            requestLimit.release();
        }
    }
}
