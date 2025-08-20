package io.github.nikhil3456.clients;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.nikhil3456.dtos.User;
import io.github.nikhil3456.exceptions.ApiClientException;
import okhttp3.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ProfileImageDownloader {
    private static final Logger log = LoggerFactory.getLogger(ProfileImageDownloader.class);
    private static final String API_URL = "https://jsonplaceholder.typicode.com";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private static OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(Duration.ofSeconds(15))
            .readTimeout(Duration.ofSeconds(15))
            .build();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Path outputDirectory;

    public ProfileImageDownloader(String outputDirectoryPath) {
        outputDirectory = Paths.get(outputDirectoryPath);
    }

    public List<User> getUsers() {
        Request request = new Request.Builder()
                .url(API_URL + "/users")
                .header("Accept", "application/json")
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                log.error("Failed to request users with Status code: {}", response.code());
                throw new ApiClientException("Failed to request users. Status: " + response.code());
            }

            if (response.body() == null) {
                log.warn("Got none users.");
                return new ArrayList<>();
            }

            log.info("Successfully retrieved users");
            return objectMapper.readValue(response.body().string(), new TypeReference<List<User>>() {});

        } catch (IOException e) {
            log.error("An error occurred while requesting users: {}", e.getMessage());
            throw new ApiClientException("An error occurred while requesting users", e);
        }
    }

    public User createUser(User user) {
        try {

            RequestBody requestBody = RequestBody.create(objectMapper.writeValueAsString(user), JSON);

            Request request = new Request.Builder()
                    .url(API_URL + "/user")
                    .post(requestBody)
                    .header("Content-Type", "application/json; charset=utf-8")
                    .build();

            Response response = client.newCall(request).execute();

            if (!response.isSuccessful()) {
                log.error("Failed to create user with status: {}", response.code());
                throw new ApiClientException("Failed to create user. Status: " + response.code());
            }

            ResponseBody responseBody = Objects.requireNonNull(response.body(), "No body in response");
            return objectMapper.readValue(responseBody.string(), User.class);

        } catch (IOException e) {
            log.error("An error occurred while creating user: {}", user.toString());
            throw new ApiClientException("An error occurred while creating user", e);
        }
    }

    private void downloadImage(User user) {
        Request request = new Request.Builder()
                .url(user.website())
                .header("Accept", "application/json")
                .build();

        try(Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                log.error("Failed to get profile image for user with Status: {}", response.code());
                throw new ApiClientException("Failed to get profile image for user");
            }

            if (response.body() == null) {
                log.warn("No profile image exists for user: {}", user.id());
                return;
            }

            try (InputStream inputStream = response.body().byteStream()) {
                String filePath = String.format("profile_image_%s.jpeg", user.id());
                Files.copy(inputStream, outputDirectory.resolve(filePath));
            }

        } catch (IOException e) {
            log.error("An error occurred while getting profile image for user: {}", user.id());
            throw new ApiClientException("An error occurred while creating user", e);
        }
    }

    public void downloadAndSaveProfileImages() {

        try {
            Files.createDirectories(outputDirectory);
        } catch (IOException e) {
            log.error("Could not create output directory: {}", outputDirectory.toAbsolutePath(), e);
            return;
        }

        List<User> userList = getUsers();

        ExecutorService executor = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());

        List<CompletableFuture<Void>> futures = userList.stream().map(
                user -> CompletableFuture.runAsync(() -> {
                   downloadImage(user);
                }, executor).exceptionally(ex -> {
                    log.error("Failed to download image for a user. Error: {}", ex.getMessage());
                    return null;
                })
        ).toList();

        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        log.info("Profile images downloaded for users");
        executor.shutdown();
    }

}
