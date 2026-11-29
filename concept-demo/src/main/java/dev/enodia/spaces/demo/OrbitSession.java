package dev.enodia.spaces.demo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class OrbitSession {
    static final class Exchange {
        final String questionId;
        final String time;

        Exchange(String questionId, String time) {
            this.questionId = questionId;
            this.time = time;
        }
    }

    private static final int MAX_EXCHANGES = 6;
    private final Map<String, List<Exchange>> history = new HashMap<>();

    List<Exchange> history(String spaceId) {
        return Collections.unmodifiableList(history.getOrDefault(spaceId, Collections.emptyList()));
    }

    void ask(String spaceId, String questionId, String time) {
        List<Exchange> exchanges = history.computeIfAbsent(spaceId, key -> new ArrayList<>());
        exchanges.add(new Exchange(questionId, time));
        if (exchanges.size() > MAX_EXCHANGES) {
            exchanges.remove(0);
        }
    }
}
