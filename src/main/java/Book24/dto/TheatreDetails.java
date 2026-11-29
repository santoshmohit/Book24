package Book24.dto;

import java.time.LocalDateTime;
import java.util.List;

public record TheatreDetails(
        Long id,
        String name,
        String city,
        int totalSeats,
        List<ScreenInfo> screens) {

    public record ScreenInfo(
            Long id,
            String name,
            int totalSeats,
            List<ShowInfo> shows) {
    }

    public record ShowInfo(
            Long id,
            String movieTitle,
            LocalDateTime startTime,
            Double price) {
    }
}