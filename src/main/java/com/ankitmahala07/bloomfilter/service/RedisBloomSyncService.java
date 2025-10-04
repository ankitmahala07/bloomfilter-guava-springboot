package com.ankitmahala07.bloomfilter.service;

import com.google.common.hash.BloomFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.stereotype.Service;

import java.nio.ByteBuffer;
import java.util.concurrent.atomic.AtomicLongArray;

@Service
public class RedisBloomSyncService {

    private static final String REDIS_KEY = "bloom_filter_bits";

    private final RedisTemplate<String, byte[]> redisTemplate;
    private final BloomFilter<String> localBloomFilter;

    @Autowired
    public RedisBloomSyncService(RedisTemplate<String, byte[]> redisTemplate,
                                 BloomFilter<String> bloomFilter) {
        this.redisTemplate = redisTemplate;
        this.localBloomFilter = bloomFilter;
        loadFromRedis();
    }

    public synchronized void add(String value) {
        localBloomFilter.put(value);
        persistToRedis();
    }

    public boolean mightContain(String value) {
        return localBloomFilter.mightContain(value);
    }

    /** Persist the local BloomFilter bits into Redis */
    private void persistToRedis() {
        try {
            byte[] bytes = extractBits(localBloomFilter);
            redisTemplate.opsForValue().set(REDIS_KEY, bytes);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** Load the bit array from Redis into the local BloomFilter */
    private void loadFromRedis() {
        try {
            ValueOperations<String, byte[]> ops = redisTemplate.opsForValue();
            byte[] data = ops.get(REDIS_KEY);

            if (data != null && data.length > 0) {
                restoreBits(localBloomFilter, data);
                System.out.println("Loaded BloomFilter from Redis");
            } else {
                System.out.println("No BloomFilter found in Redis, starting fresh.");
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** Extract bits from Guava BloomFilter */
    private byte[] extractBits(BloomFilter<String> filter) throws Exception {
        var field = filter.getClass().getDeclaredField("bits");
        field.setAccessible(true);
        Object lockFreeBitArray = field.get(filter);

        var dataField = lockFreeBitArray.getClass().getDeclaredField("data");
        dataField.setAccessible(true);
        AtomicLongArray atomicArray = (AtomicLongArray) dataField.get(lockFreeBitArray);

        // Convert AtomicLongArray to byte[]
        ByteBuffer buffer = ByteBuffer.allocate(Long.BYTES * atomicArray.length());
        for (int i = 0; i < atomicArray.length(); i++) {
            buffer.putLong(atomicArray.get(i));
        }
        return buffer.array();
    }

    /** Restore bits into Guava BloomFilter */
    private void restoreBits(BloomFilter<String> filter, byte[] bytes) throws Exception {
        if (bytes == null || bytes.length == 0) return;

        var field = filter.getClass().getDeclaredField("bits");
        field.setAccessible(true);
        Object lockFreeBitArray = field.get(filter);

        var dataField = lockFreeBitArray.getClass().getDeclaredField("data");
        dataField.setAccessible(true);
        AtomicLongArray atomicArray = (AtomicLongArray) dataField.get(lockFreeBitArray);

        ByteBuffer buffer = ByteBuffer.wrap(bytes);
        for (int i = 0; i < atomicArray.length() && buffer.remaining() >= Long.BYTES; i++) {
            atomicArray.set(i, buffer.getLong());
        }
    }
}
