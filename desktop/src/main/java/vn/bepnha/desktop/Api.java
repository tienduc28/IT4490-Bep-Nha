package vn.bepnha.desktop;

import com.fasterxml.jackson.databind.*;
import java.net.*;
import java.net.http.*;
import java.time.*;
import java.util.*;

final class Api {
  final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
  final ObjectMapper json = new ObjectMapper();
  String token = "", email = "";
  boolean admin;

  JsonNode request(String method, String path, Object data, Integer version) throws Exception {
    var req =
        HttpRequest.newBuilder(URI.create("http://127.0.0.1:8080/api/v1/" + path))
            .timeout(Duration.ofSeconds(path.equals("recipes/create-with-gemini") ? 40 : 18))
            .header("Content-Type", "application/json")
            .header("Idempotency-Key", UUID.randomUUID().toString());
    if (!token.isEmpty()) req.header("Authorization", "Bearer " + token);
    if (version != null) req.header("X-Version", version.toString());
    req.method(
        method,
        data == null
            ? HttpRequest.BodyPublishers.noBody()
            : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(data)));
    var r = client.send(req.build(), HttpResponse.BodyHandlers.ofString());
    if (r.statusCode() == 401) {
      boolean had = !token.isEmpty();
      token = "";
      throw new Exception(
          had ? "Phiên đã hết hạn. Vui lòng đăng nhập lại." : "Email hoặc mật khẩu chưa đúng.");
    }
    if (r.statusCode() == 204) return json.nullNode();
    var result = json.readTree(r.body());
    if (r.statusCode() >= 400)
      throw new Exception(
          result.path("message").asText("Không thể lưu. Kiểm tra thông tin rồi tải lại dữ liệu."));
    return result;
  }

  JsonNode get(String path) throws Exception {
    return request("GET", path, null, null);
  }

  JsonNode post(String path, Object body) throws Exception {
    return request("POST", path, body, null);
  }

  void signIn(String mail, String pass, boolean create) throws Exception {
    var creds = Map.of("email", mail, "password", pass);
    if (create) post("auth/register", creds);
    var r = post("auth/login", creds);
    token = r.path("accessToken").asText();
    email = mail;
    admin = r.at("/profile/role").asText().equals("ADMIN");
  }
}
