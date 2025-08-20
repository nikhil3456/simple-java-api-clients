package io.github.nikhil3456;

import io.github.nikhil3456.clients.JsonPlaceholderApiClient;
import io.github.nikhil3456.dtos.Post;
import io.github.nikhil3456.exceptions.ApiClientException;

public class Main {
    public static void main(String[] args) {
        JsonPlaceholderApiClient apiClient = new JsonPlaceholderApiClient();
        System.out.println("--- Fetching Post with ID 1 ---");
        try {
            Post post = apiClient.getPostById(1);
            System.out.println("Successfully fetched post:");
            System.out.println("Title: " + post.title());
            System.out.println("Body: " + post.body());
        } catch (ApiClientException e) {
            System.err.println("Error fetching post: " + e.getMessage());
            e.printStackTrace();
        }

        System.out.println("--- Creating a new Post ---");
        try {
            // The API will fake the id and userId for this example
            Post postToCreate = new Post(101, null, "My New Post Title", "This is the body of my new post.");
            Post createdPost = apiClient.createPost(postToCreate);
            System.out.println("Successfully created post:");
            System.out.println("ID: " + createdPost.id()); // Should be a new ID, like 201
            System.out.println("Title: " + createdPost.title());
        } catch (ApiClientException e) {
            System.err.println("Error creating post: " + e.getMessage());
            e.printStackTrace();
        }
    }
}