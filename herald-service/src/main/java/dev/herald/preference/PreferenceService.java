package dev.herald.preference;

import org.springframework.stereotype.Service;

@Service
public class PreferenceService {

    private final PreferenceRepository repo;

    public PreferenceService(PreferenceRepository repo) {
        this.repo = repo;
    }

    public UserPreferences get(String userId) {
        return repo.find(userId).orElseGet(() -> UserPreferences.defaults(userId));
    }

    public UserPreferences save(UserPreferences prefs) {
        repo.upsert(prefs);
        return get(prefs.userId());
    }
}
