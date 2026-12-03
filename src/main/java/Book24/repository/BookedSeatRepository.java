package Book24.repository;

import Book24.entity.BookedSeat;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface BookedSeatRepository extends JpaRepository<BookedSeat, Long> {

    List<BookedSeat> findByShowId(Long showId);

    List<BookedSeat> findByBookingId(Long bookingId);

    boolean existsByShowIdAndSeatIdIn(Long showId, Collection<Long> seatIds);
}