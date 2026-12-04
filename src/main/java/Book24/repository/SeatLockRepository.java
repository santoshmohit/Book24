package Book24.repository;

import Book24.entity.SeatLock;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface SeatLockRepository extends JpaRepository<SeatLock, Long> {

    List<SeatLock> findByShowId(Long showId);

    List<SeatLock> findByShowIdAndSeatIdIn(Long showId, Collection<Long> seatIds);

    void deleteByExpiresAtBefore(LocalDateTime time);
}