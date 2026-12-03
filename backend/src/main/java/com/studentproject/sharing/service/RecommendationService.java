package com.studentproject.sharing.service;

import com.studentproject.sharing.model.User;
import com.studentproject.sharing.payload.ProjectResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class RecommendationService {

    @Autowired
    private ProjectService projectService;

    @Autowired
    private com.studentproject.sharing.repository.UserRepository userRepository;

    public List<ProjectResponse> getRecommendations(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return Collections.emptyList();
        }
        String username = authentication.getName();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Set<String> userSkills   = parseSkills(user.getSkills());
        Set<String> userInterests = parseInterests(user.getInterests());
        Long userId = user.getId();

        // Show recommendations only when user has set up some skills or interests
        if (userSkills.isEmpty() && userInterests.isEmpty()) {
            return Collections.emptyList();
        }

        List<ProjectResponse> allProjects = projectService.getProjectsList(null, null, null);

        // Score every project, exclude own uploads
        List<Map.Entry<ProjectResponse, Integer>> scored = new ArrayList<>();
        for (ProjectResponse proj : allProjects) {
            if (proj.getUserId().equals(userId)) continue;
            double score = calculateMatchScore(proj, userSkills, userInterests);
            if (score > 0) {
                int pct = Math.min(100, (int) Math.round(score));
                scored.add(new AbstractMap.SimpleEntry<>(proj, pct));
            }
        }
        scored.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
        return scored.stream().map(Map.Entry::getKey).collect(Collectors.toList());
    }

    /**
     * Returns a score (0–100) representing relevance of a project to the user.
     * Components:
     *   tag ∩ skills          up to 50 pts
     *   category ≈ interest   up to 30 pts
     *   title/description keyword hit   up to 20 pts
     */
    double calculateMatchScore(ProjectResponse proj,
                               Set<String> userSkills,
                               Set<String> userInterests) {
        double score = 0.0;

        // — tag vs skills -------------------------------------------------
        Set<String> tags = proj.getTags() != null ? proj.getTags() : Collections.emptySet();
        long tagHits = tags.stream()
                .filter(t -> userSkills.contains(normalise(t)))
                .count();
        if (!userSkills.isEmpty()) {
            score += 50.0 * tagHits / userSkills.size();
        } else if (!tags.isEmpty()) {
            // Only interests set – give partial credit for any tag match
            score += 50.0 * 0.3;
        }

        // — category vs interests -----------------------------------------
        String cat = proj.getCategoryName();
        if (cat != null && !userInterests.isEmpty()) {
            boolean match = userInterests.stream()
                    .anyMatch(i -> i.equalsIgnoreCase(cat)
                                || cat.toLowerCase().contains(i.toLowerCase()));
            if (match) score += 30.0;
        }

        // — text search in title / description ----------------------------
        String txt = (proj.getTitle() + " " + proj.getDescription()).toLowerCase();
        if (!txt.isBlank() && !userSkills.isEmpty()) {
            long kwHits = userSkills.stream()
                    .filter(kw -> txt.contains(kw.toLowerCase()))
                    .count();
            score += 20.0 * Math.min(1.0, kwHits / Math.max(1, userSkills.size() / 2.0));
        }

        return score;
    }

    private Set<String> parseSkills(String raw) {
        if (raw == null || raw.isBlank()) return Collections.emptySet();
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(RecommendationService::normalise)
                .collect(Collectors.toSet());
    }

    private Set<String> parseInterests(String raw) {
        if (raw == null || raw.isBlank()) return Collections.emptySet();
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
    }

    static String normalise(String s) {
        return s.trim().toLowerCase();
    }
}
