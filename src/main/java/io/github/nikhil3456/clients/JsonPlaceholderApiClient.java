package io.github.nikhil3456.clients;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.nikhil3456.dtos.Post;
import io.github.nikhil3456.exceptions.ApiClientException;
import okhttp3.*;

import java.io.IOException;
import java.time.Duration;
import java.util.Objects;

public class JsonPlaceholderApiClient {
    // create singleton instance of OkHttpClient and ObjectMapper for efficiency
    // They are thread-safe and designed to be reused
    private static final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(Duration.ofSeconds(10))
            .readTimeout(Duration.ofSeconds(10))
            .writeTimeout(Duration.ofSeconds(10))
            .build();
    private static final ObjectMapper objectMapper = new ObjectMapper();
    private static final String BASE_URL = "https://jsonplaceholder.typicode.com";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    /**
     * Fetches a single post by its ID.
     * @param postId The ID of the post to fetch.
     * @return The Post object.
     * @throws ApiClientException if the API call fails or the post is not found.
     */
    public Post getPostById(int postId) {
        Request request = new Request.Builder()
                .url(BASE_URL + "/posts/" + postId)
                .header("Accept", "application/json")
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new ApiClientException("Failed to fetch post. Status code: " + response.code());
            }

            ResponseBody responseBody = response.body();
            if (responseBody == null) {
                throw new ApiClientException("Received an empty response body.");
            }

            return objectMapper.readValue(responseBody.string(), Post.class);

        } catch (IOException e) {
            throw new ApiClientException("An error occurred during the API call.", e);
        }
    }

    /**
     * Creates a new post.
     * @param newPost The Post object to create.
     * @return The created Post object as returned by the API (often includes the new ID).
     * @throws ApiClientException if the API call fails.
     */
    public Post createPost(Post newPost) {
        try {
            String jsonBody = objectMapper.writeValueAsString(newPost);
            RequestBody requestBody = RequestBody.create(jsonBody, JSON);

            Request request = new Request.Builder()
                    .url(BASE_URL + "/posts")
                    .post(requestBody)
                    .header("Content-Type", "application/json: charset=UTF-8")
                    .build();

            try (Response response = client.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    String errorBody = response.body() != null ? response.body().string() : "No error body";
                    throw new ApiClientException("Failed to create post. Status: " + response.code());
                }

                ResponseBody responseBody = Objects.requireNonNull(response.body(), "Response body is null");
                return objectMapper.readValue(responseBody.string(), Post.class);
            }

        } catch (IOException e) {
            throw new ApiClientException("An error occurred while creating a post.", e);
        }
    }
}