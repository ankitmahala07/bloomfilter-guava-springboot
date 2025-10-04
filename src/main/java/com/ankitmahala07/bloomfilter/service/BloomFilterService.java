package com.ankitmahala07.bloomfilter.service;

import org.springframework.stereotype.Service;

@Service
public class BloomFilterService {

    private final RedisBloomSyncService bloomFilter;

    public BloomFilterService(RedisBloomSyncService bloomFilter) {
        this.bloomFilter = bloomFilter;
    }

    public void addUsername(String username) {
        bloomFilter.add(username);
    }

    public boolean mightContain(String username) {
        return bloomFilter.mightContain(username);
    }
}
