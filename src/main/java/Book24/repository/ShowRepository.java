package Book24.repository;

import Book24.entity.Show;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface ShowRepository extends JpaRepository<Show, Long> {

    List<Show> findByScreenId(Long screenId);

    List<Show> findByScreenIdAndStartTimeBetweenOrderByStartTime(
            Long screenId, LocalDateTime from, LocalDateTime to);
}