package com.route.assistant.api;

import com.route.assistant.service.AssistService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AssistController {

    private final AssistService assistService;

    @PostMapping("/internal/assist")
    public AssistResponse assist(@Valid @RequestBody AssistRequest request) {
        return new AssistResponse(assistService.handle(request));
    }
}
