package dev.enodia.spaces.demo;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Generated from the pinned scenario by export-orbit-fixture.py.
final class OrbitFixture {
    static final String NAME = "Orbit";
    static final Map<String, List<String>> SCOPES;

    static {
        Map<String, List<String>> scopes = new LinkedHashMap<>();
        scopes.put("creator-studio", Collections.unmodifiableList(Arrays.asList("world-books-rules")));
        SCOPES = Collections.unmodifiableMap(scopes);
    }

    private OrbitFixture() {}
}
