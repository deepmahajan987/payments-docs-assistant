package dev.deepmahajan.docsassistant.ask;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class AskController {

    record AskRequest(@NotBlank @Size(max = 1000) String question) {
    }

    private final AskService askService;

    AskController(AskService askService) {
        this.askService = askService;
    }

    @PostMapping("/api/ask")
    Answer ask(@Valid @RequestBody AskRequest request) {
        return askService.ask(request.question());
    }
}
