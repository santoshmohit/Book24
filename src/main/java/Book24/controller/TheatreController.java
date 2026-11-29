package Book24.controller;

import Book24.dto.TheatreDetails;
import Book24.entity.Theatre;
import Book24.repository.ScreenRepository;
import Book24.repository.ShowRepository;
import Book24.repository.TheatreRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/theatres")
public class TheatreController {

    private final TheatreRepository theatreRepository;
    private final ScreenRepository screenRepository;
    private final ShowRepository showRepository;

    public TheatreController(TheatreRepository theatreRepository,
                             ScreenRepository screenRepository,
                             ShowRepository showRepository) {
        this.theatreRepository = theatreRepository;
        this.screenRepository = screenRepository;
        this.showRepository = showRepository;
    }

    @GetMapping
    public List<Theatre> getAllTheatres() {
        return theatreRepository.findAll();
    }

    @PostMapping
    public Theatre addTheatre(@RequestBody Theatre theatre) {
        return theatreRepository.save(theatre);
    }

    @PostMapping("/bulk")
    public List<Theatre> addTheatres(@RequestBody List<Theatre> theatres) {
        return theatreRepository.saveAll(theatres);
    }

    @GetMapping("/details")
    public List<TheatreDetails> getTheatreDetails(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        LocalDate day = (date != null) ? date : LocalDate.now();
        LocalDateTime from = day.atTime(6, 0);
        LocalDateTime to = day.plusDays(1).atTime(2, 0);

        return theatreRepository.findAll().stream().map(theatre -> {
            List<TheatreDetails.ScreenInfo> screens =
                    screenRepository.findByTheatreId(theatre.getId()).stream().map(screen -> {
                        List<TheatreDetails.ShowInfo> shows =
                                showRepository.findByScreenIdAndStartTimeBetweenOrderByStartTime(
                                                screen.getId(), from, to).stream()
                                        .map(show -> new TheatreDetails.ShowInfo(
                                                show.getId(),
                                                show.getMovie().getTitle(),
                                                show.getStartTime(),
                                                show.getPrice()))
                                        .toList();
                        return new TheatreDetails.ScreenInfo(
                                screen.getId(), screen.getName(), screen.getTotalSeats(), shows);
                    }).toList();

            int totalSeats = screens.stream()
                    .mapToInt(TheatreDetails.ScreenInfo::totalSeats)
                    .sum();

            return new TheatreDetails(
                    theatre.getId(), theatre.getName(), theatre.getCity(), totalSeats, screens);
        }).toList();
    }
}