package io.github.nikhil3456.clients;

import io.github.nikhil3456.dtos.Coordinate;
import io.github.nikhil3456.exceptions.ImageDownloadException;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MapImageDownloader {

    private static final Logger log = LoggerFactory.getLogger(MapImageDownloader.class);

    private static final String API_BASE_URL = "https://maps.googleapis.com/maps/api/staticmap";
    private final OkHttpClient client;
    private final String apiKey;
    private final Path outputDirectory;

    public MapImageDownloader(String apiKey, String outputDirectoryPath) {
        client = new OkHttpClient.Builder()
                .connectTimeout(Duration.ofSeconds(15))
                .readTimeout(Duration.ofSeconds(15))
                .build();

        this.apiKey = apiKey;
        this.outputDirectory = Paths.get(outputDirectoryPath);
    }

    /**
     * Downloads map images for all given coordinates in parallel.
     * @param coordinates The list of coordinates to download
     */
    public void downloadImagesInParallel(List<Coordinate> coordinates) {
        try {
            Files.createDirectories(outputDirectory);
        } catch (IOException e) {
            log.error("Could not create output directory: {}", outputDirectory, e);
            return;
        }

        ExecutorService executor = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());

        List<CompletableFuture<Void>> futures = coordinates.stream()
                .map(coord -> CompletableFuture.runAsync(() -> downloadAndSaveImage(coord), executor)
                        .exceptionally(ex -> {
                            log.error("Failed to process coordinate {}: {}", coord, ex.getMessage());
                            return null;
                        })
                ).toList();

        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        System.out.println("All downloads completed.");
        executor.shutdown();

    }

    /**
     * Downloads and saves a single map image. This method is designed to be run concurrently.
     * @param coordinate The coordinate for the map image.
     */
    private void downloadAndSaveImage(Coordinate coordinate) {
        String url = String.format("%s?center=%s&zoom=14&size=600x400&maptype=roadmap&key=%s",
                API_BASE_URL, coordinate.toString(), apiKey);

        Request request = new Request.Builder()
                .url(url)
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new ImageDownloadException("API request failed with status code: " + response.code());
            }

            ResponseBody body = response.body();
            if (body == null) {
                throw new ImageDownloadException("Received an empty response body.");
            }

            String fileName = String.format("map_%.4f_%.4f.png", coordinate.latitude(), coordinate.longitude());
            Path outputPath = outputDirectory.resolve(fileName);

            try (InputStream inputStream = body.byteStream()) {
                Files.copy(inputStream, outputPath, StandardCopyOption.REPLACE_EXISTING);
                log.info("Successfully saved map for {} to {}", coordinate, outputPath);
            }
        } catch (IOException e) {
            throw new ImageDownloadException("File I/O or network error for coordinate " + coordinate, e);
        }
    }
}
