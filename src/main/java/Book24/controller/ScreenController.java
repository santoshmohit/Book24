package Book24.controller;

import Book24.entity.Screen;
import Book24.repository.ScreenRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/screens")
public class ScreenController {

    private final ScreenRepository screenRepository;

    public ScreenController(ScreenRepository screenRepository) {
        this.screenRepository = screenRepository;
    }

    @GetMapping
    public List<Screen> getAllScreens() {
        return screenRepository.findAll();
    }

    @PostMapping("/bulk")
    public List<Screen> addScreens(@RequestBody List<Screen> screens) {
        return screenRepository.saveAll(screens);
    }
}