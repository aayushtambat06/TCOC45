import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

import org.json.JSONArray;
import org.json.JSONObject;

class Notification {

    String id;
    String type;
    String message;
    LocalDateTime timestamp;
    long priorityScore;

    public Notification(
            String id,
            String type,
            String message,
            String timestamp
    ) {

        this.id = id;
        this.type = type;
        this.message = message;

        DateTimeFormatter formatter =
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        this.timestamp =
                LocalDateTime.parse(timestamp, formatter);

        this.priorityScore = calculatePriority();
    }

    private long calculatePriority() {

        int weight = 0;

        switch (type) {

            case "Placement":
                weight = 3;
                break;

            case "Result":
                weight = 2;
                break;

            case "Event":
                weight = 1;
                break;
        }

        long timeValue =
                timestamp.atZone(
                        ZoneId.systemDefault()
                ).toEpochSecond();

        return (weight * 1000000000L) + timeValue;
    }

    @Override
    public String toString() {

        return "Type: " + type +
                " | Message: " + message +
                " | Time: " + timestamp;
    }
}

public class PriorityInbox {

    public static void main(String[] args) {

        try {

            String apiUrl =
                    "http://4.224.186.213/evaluation-service/notifications";

            String token = "YOUR_TOKEN_HERE";

            HttpClient client =
                    HttpClient.newHttpClient();

            HttpRequest request =
                    HttpRequest.newBuilder()
                            .uri(URI.create(apiUrl))
                            .header("Authorization", "Bearer " + token)
                            .GET()
                            .build();

            HttpResponse<String> response =
                    client.send(
                            request,
                            HttpResponse.BodyHandlers.ofString()
                    );

            System.out.println("API Response:\n");
            System.out.println(response.body());

            JSONObject jsonObject =
                    new JSONObject(response.body());

            JSONArray notificationsArray =
                    jsonObject.getJSONArray("notifications");

            PriorityQueue<Notification> minHeap =
                    new PriorityQueue<>(
                            Comparator.comparingLong(
                                    n -> n.priorityScore
                            )
                    );

            int TOP_K = 10;

            for (int i = 0; i < notificationsArray.length(); i++) {

                JSONObject obj =
                        notificationsArray.getJSONObject(i);

                Notification notification =
                        new Notification(
                                obj.getString("ID"),
                                obj.getString("Type"),
                                obj.getString("Message"),
                                obj.getString("Timestamp")
                        );

                minHeap.offer(notification);

                if (minHeap.size() > TOP_K) {
                    minHeap.poll();
                }
            }

            List<Notification> result =
                    new ArrayList<>(minHeap);

            result.sort((a, b) ->
                    Long.compare(
                            b.priorityScore,
                            a.priorityScore
                    )
            );

            System.out.println("\nTop 10 Priority Notifications:\n");

            for (Notification n : result) {
                System.out.println(n);
            }

        } catch (Exception e) {

            e.printStackTrace();
        }
    }
}