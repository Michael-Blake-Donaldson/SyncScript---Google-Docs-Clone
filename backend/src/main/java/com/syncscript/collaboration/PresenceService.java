package com.syncscript.collaboration;

import java.time.Duration;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class PresenceService {

    private static final Duration SESSION_TTL = Duration.ofMinutes(5);

    private final StringRedisTemplate redisTemplate;

    public PresenceService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void markPresent(UUID documentId, UUID userId) {
        String key = key(documentId);
        redisTemplate.opsForSet().add(key, userId.toString());
        redisTemplate.expire(key, SESSION_TTL);
    }

    public void markAbsent(UUID documentId, UUID userId) {
        redisTemplate.opsForSet().remove(key(documentId), userId.toString());
    }

    public Set<String> presentUsers(UUID documentId) {
        Set<String> values = redisTemplate.opsForSet().members(key(documentId));
        return values == null ? Set.of() : values;
    }

    private String key(UUID documentId) {
        return "presence:doc:" + documentId;
    }
}
