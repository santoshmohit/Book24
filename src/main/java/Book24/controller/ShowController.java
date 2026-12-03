package Book24.controller;

import Book24.dto.BookingDtos.SeatStatus;
import Book24.entity.Show;
import Book24.repository.BookedSeatRepository;
import Book24.repository.SeatRepository;
import Book24.repository.ShowRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/shows")
public class ShowController {

    private final ShowRepository showRepository;
    private final SeatRepository seatRepository;
    private final BookedSeatRepository bookedSeatRepository;

    public ShowController(ShowRepository showRepository,
                          SeatRepository seatRepository,
                          BookedSeatRepository bookedSeatRepository) {
        this.showRepository = showRepository;
        this.seatRepository = seatRepository;
        this.bookedSeatRepository = bookedSeatRepository;
    }

    @GetMapping
    public List<Show> getAllShows() {
        return showRepository.findAll();
    }

    @PostMapping("/bulk")
    public List<Show> addShows(@RequestBody List<Show> shows) {
        return showRepository.saveAll(shows);
    }

    @GetMapping("/{showId}/seats")
    public List<SeatStatus> getSeats(@PathVariable Long showId) {
        Show show = showRepository.findById(showId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Show not found"));
        Set<Long> bookedIds = bookedSeatRepository.findByShowId(showId).stream()
                .map(b -> b.getSeat().getId())
                .collect(Collectors.toSet());
        return seatRepository.findByScreenIdOrderByRowLabelAscSeatNumberAsc(show.getScreen().getId())
                .stream()
                .map(s -> new SeatStatus(s.getId(), s.getRowLabel(), s.getSeatNumber(), bookedIds.contains(s.getId())))
                .toList();
    }
}