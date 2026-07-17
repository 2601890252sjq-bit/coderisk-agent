package com.coderisk.vcs;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class VcsAdapterRegistry {
    private final List<VcsAdapter> adapters;

    public VcsAdapterRegistry(List<VcsAdapter> adapters) {
        this.adapters = adapters;
    }

    public VcsAdapter getAdapter(String provider) {
        return adapters.stream()
                .filter(adapter -> adapter.supports(provider))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unsupported VCS provider: " + provider));
    }
}
