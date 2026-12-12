package dev.herald.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import dev.herald.api.dto.PreferencesRequest;
import dev.herald.preference.PreferenceService;
import dev.herald.preference.UserPreferences;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/v1/users/{userId}/preferences")
class PreferenceController {

    private final PreferenceService preferences;

    PreferenceController(PreferenceService preferences) {
        this.preferences = preferences;
    }

    @GetMapping
    UserPreferences get(@PathVariable String userId) {
        return preferences.get(userId);
    }

    @PutMapping
    UserPreferences put(@PathVariable String userId, @Valid @RequestBody PreferencesRequest req) {
        return preferences.save(req.toPreferences(userId));
    }
}
