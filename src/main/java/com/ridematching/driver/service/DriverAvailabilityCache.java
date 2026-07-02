package com.ridematching.driver.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ridematching.driver.dto.DriverLocationCacheEntry;
import com.ridematching.ride.dto.ActiveRideCacheEntry;
import java.util.Collections;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import com.ridematching.matching.NearbyDriver;
import java.util.List;
import org.springframework.data.redis.domain.geo.GeoReference;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResult;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.geo.Metrics;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
@Service
public class DriverAvailabilityCache {

    public static final String AVAILABLE_DRIVERS_KEY = "drivers:available";
    public static final String DRIVERS_GEO_KEY = "drivers:geo";
    private static final Logger log = LoggerFactory.getLogger(DriverAvailabilityCache.class);
    private static final String DRIVER_LOCATION_PREFIX = "driver:location:";
    private static final String ACTIVE_RIDE_PREFIX = "ride:active:";
    private static final String DRIVER_ACTIVE_RIDE_PREFIX = "driver:active-ride:";
    private static final String RIDER_ACTIVE_RIDE_PREFIX = "rider:active-ride:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public DriverAvailabilityCache(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    public void markAvailable(UUID driverId) {
        redisTemplate.opsForSet().add(AVAILABLE_DRIVERS_KEY, driverId.toString());
    }

    public void markUnavailable(UUID driverId) {
        redisTemplate.opsForSet().remove(AVAILABLE_DRIVERS_KEY, driverId.toString());
    }

    public Set<UUID> getAvailableDriverIds() {
    Set<String> driverIds = redisTemplate.opsForSet().members(AVAILABLE_DRIVERS_KEY);
    if (driverIds == null) {
        return Collections.emptySet();
    }

    return driverIds.stream()
            .map(UUID::fromString)
            .collect(Collectors.toSet());
}
// to be removed
    public void cacheLocation(DriverLocationCacheEntry location) {
        try {
            redisTemplate.opsForValue().set(locationKey(location.driverId()), objectMapper.writeValueAsString(location));
        } catch (JsonProcessingException exception) {
            log.error("Failed to serialize driver location for driverId={}", location.driverId(), exception);
            throw new IllegalStateException("Failed to cache driver location", exception);
        }
    }
    public void updateDriverLocation(
        UUID driverId,
        double latitude,
        double longitude) {

    redisTemplate.opsForGeo().add(
            DRIVERS_GEO_KEY,
            new Point(longitude, latitude),
            driverId.toString()
    );
}
public List<NearbyDriver> findNearbyDrivers(
        double latitude,
        double longitude,
        double radiusKm) {

    GeoResults<RedisGeoCommands.GeoLocation<String>> results =
            redisTemplate.opsForGeo().search(
                    DRIVERS_GEO_KEY,
                    GeoReference.fromCoordinate(longitude, latitude),
                    new Distance(radiusKm, Metrics.KILOMETERS),
                    RedisGeoCommands.GeoSearchCommandArgs.newGeoSearchArgs()
                            .includeDistance()
                            .sortAscending()
            );

    if (results == null) {
        return List.of();
    }

    Set<UUID> availableDrivers = getAvailableDriverIds();

      return results.getContent().stream()
        .map(result -> new NearbyDriver(
                UUID.fromString(result.getContent().getName()),
                result.getDistance().getValue()
        ))
        .filter(driver -> availableDrivers.contains(driver.driverId()))
        .toList();
}

    public Optional<DriverLocationCacheEntry> getLocation(UUID driverId) {
        String value = redisTemplate.opsForValue().get(locationKey(driverId));
        if (value == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(objectMapper.readValue(value, DriverLocationCacheEntry.class));
        } catch (JsonProcessingException exception) {
            log.warn("Ignoring unreadable cached driver location for driverId={}", driverId, exception);
            return Optional.empty();
        }
    }

    public void cacheActiveRide(ActiveRideCacheEntry activeRide) {
        try {
            String payload = objectMapper.writeValueAsString(activeRide);
            redisTemplate.opsForValue().set(ACTIVE_RIDE_PREFIX + activeRide.rideId(), payload);
            redisTemplate.opsForValue().set(DRIVER_ACTIVE_RIDE_PREFIX + activeRide.driverId(), activeRide.rideId().toString());
            redisTemplate.opsForValue().set(RIDER_ACTIVE_RIDE_PREFIX + activeRide.riderId(), activeRide.rideId().toString());
        } catch (JsonProcessingException exception) {
            log.error("Failed to serialize active ride for rideId={}", activeRide.rideId(), exception);
            throw new IllegalStateException("Failed to cache active ride", exception);
        }
    }

    public void clearActiveRide(UUID rideId, UUID riderId, UUID driverId) {
        redisTemplate.delete(ACTIVE_RIDE_PREFIX + rideId);
        redisTemplate.delete(RIDER_ACTIVE_RIDE_PREFIX + riderId);
        if (driverId != null) {
            redisTemplate.delete(DRIVER_ACTIVE_RIDE_PREFIX + driverId);
        }
    }

    private String locationKey(UUID driverId) {
        return DRIVER_LOCATION_PREFIX + driverId;
    }
}
