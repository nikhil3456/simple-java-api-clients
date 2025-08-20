package clients;

import io.github.nikhil3456.clients.ProfileImageDownloader;
import io.github.nikhil3456.dtos.User;
import io.github.nikhil3456.exceptions.ApiClientException;
import okhttp3.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProfileImageDownloaderTest {

    @Mock
    private OkHttpClient mockHttpClient;

    private ProfileImageDownloader profileImageDownloader;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() throws Exception {
        profileImageDownloader = new ProfileImageDownloader(tempDir.toString());

        Field clientField = ProfileImageDownloader.class.getDeclaredField("client");

        clientField.setAccessible(true);

        clientField.set(profileImageDownloader, mockHttpClient);
    }

    private void mockApiResponse(String url, int code, ResponseBody body) throws IOException {
        Call mockCall = mock(Call.class);
        Response mockResponse = new Response.Builder()
                .request(new Request.Builder().url(url).build())
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message("OK")
                .body(body)
                .build();

        when(mockHttpClient.newCall(any(Request.class))).thenReturn(mockCall);
        when(mockCall.execute()).thenReturn(mockResponse);
    }

    @Test
    void getUsers_shouldReturnUserList_whenApiCallIsSuccessful() throws IOException {
        String userJson = """
                [
                    {"id": 1, "username": "Bret", "website": "hildegard.org"},
                    {"id": 2, "username": "Antonette", "website": "anastasia.net"}
                ]
                """;
        ResponseBody responseBody = ResponseBody.create(userJson, MediaType.get("application/json"));
        mockApiResponse("https://jsonplaceholder.typicode.com/users", 200, responseBody);

        List<User> users = profileImageDownloader.getUsers();

        assertThat(users).isNotNull().hasSize(2);
        assertThat(users.get(0).username()).isEqualTo("Bret");
    }

    @Test
    void getUsers_shouldThrowApiClientException_whenApiReturnsError() throws IOException {
        // Arrange
        ResponseBody responseBody = ResponseBody.create("Server Error", null);
        mockApiResponse("https://jsonplaceholder.typicode.com/users", 500, responseBody);

        // Act & Assert
        assertThatThrownBy(() -> profileImageDownloader.getUsers())
                .isInstanceOf(ApiClientException.class)
                .hasMessageContaining("Status: 500");
    }
}
