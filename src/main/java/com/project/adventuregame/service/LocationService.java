package com.project.adventuregame.service;

import com.project.adventuregame.entity.*;
import com.project.adventuregame.repository.ExitRepository;
import com.project.adventuregame.repository.GameWorldStateRepository;
import com.project.adventuregame.repository.LocationRepository;
import com.project.adventuregame.repository.LocationTemplateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationContext;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;


@Service
@RequiredArgsConstructor
public class LocationService {

    @Autowired
    private LocationRepository locationRepository;

    @Autowired
    private ExitRepository exitRepository;

    @Autowired
    private LocationTemplateRepository templateRepository;

    @Autowired
    private GameWorldStateRepository worldStateRepository;

    private final Random random = new Random();

    private final ApplicationContext applicationContext;


    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        LocationService proxy = applicationContext.getBean(LocationService.class);
        proxy.initializeLocations();
    }

    @Transactional
    public void initializeLocations() {
        if (locationRepository.findAll().isEmpty()) {
            setupTemplates();
            generateRandomMap(5, 5);
        }
    }



    @Transactional
    private void setupTemplates() {
        if(templateRepository.findAll().isEmpty()) {

            List<LocationTemplate> templates = new ArrayList<>();

            templates.add(new LocationTemplate("forest",
                    new ArrayList<>(Arrays.asList("Dense forest", "Sunny clearing", "Dark woods", "Ancient trees")),
                    40, -1, false, false, false));

            templates.add(new LocationTemplate("plains",
                    new ArrayList<>(Arrays.asList("Rolling hills", "Grassy meadow", "Open field", "Windswept plains")),
                    35, -1, false, false, false));

            templates.add(new LocationTemplate("cave",
                    new ArrayList<>(Arrays.asList("Dark cave", "Underground chamber", "Rocky cavern")),
                    20, 8, false, false, true));

            templates.add(new LocationTemplate("ruins",
                    new ArrayList<>(Arrays.asList("Ancient ruins", "Crumbling temple", "Old fortress")),
                    15, 5, false, false, false));

            templates.add(new LocationTemplate("village",
                    new ArrayList<>(Arrays.asList("Cozy village", "Small settlement", "Peaceful hamlet")),
                    8, 3, false, false, false));

            templates.add(new LocationTemplate("hill",
                    new ArrayList<>(Arrays.asList("Rocky hill", "Grassy hilltop", "Steep slope")),
                    10, 6, false, false, false));

            templates.add(new LocationTemplate("shop",
                    new ArrayList<>(Arrays.asList("General store", "Trading post", "Merchant's shop")),
                    1, 1, true, false, false));

            templates.add(new LocationTemplate("danger_cave",
                    new ArrayList<>(Arrays.asList("Deep, dark cave", "Ominous cavern", "Treacherous depths")),
                    1, 1, false, true, false));

            templateRepository.saveAll(templates);
        }
    }

    @Transactional
    public void generateRandomMap(int width, int height) {
        System.out.println("Starting map generation for " + width + "x" + height + " grid...");
        Location[][] grid = new Location[width][height];
        List<LocationTemplate> availableTemplates = templateRepository.findAll();
        List<Location> locationsToSave = new ArrayList<>();

        // Reset template instances
        availableTemplates.forEach(template -> template.setCurrentInstances(0));

        // Find required templates from already loaded list
        LocationTemplate shopTemplate = availableTemplates.stream()
                .filter(LocationTemplate::isShop)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Shop template not found"));

        LocationTemplate forestTemplate = availableTemplates.stream()
                .filter(t -> "forest".equals(t.getType()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Forest template not found"));

        // Place shop FIRST at fixed position
        int shopX = width - 1;
        int shopY = height - 1;
        Location shopLocation = createLocationFromTemplate(shopTemplate);
        locationsToSave.add(shopLocation);
        grid[shopX][shopY] = shopLocation;

        // Place other locations
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (x == shopX && y == shopY) continue; // Skip shop position

                if (random.nextFloat() > 0.25f) {
                    LocationTemplate template = getRandomTemplate(availableTemplates);
                    if (template != null) {
                        Location location = createLocationFromTemplate(template);
                        locationsToSave.add(location);
                        grid[x][y] = location;
                    }
                }
            }
        }

        // Save all locations in a batch
        System.out.println("Saving " + locationsToSave.size() + " locations...");
        locationRepository.saveAll(locationsToSave);
        System.out.println("Locations saved successfully!");

        // Ensure starting location exists at center
        int centerX = width / 2;
        int centerY = height / 2;
        Long startingLocationId;
        if (grid[centerX][centerY] == null) {
            Location startLocation = createLocationFromTemplate(forestTemplate);
            locationRepository.save(startLocation);
            grid[centerX][centerY] = startLocation;
            startingLocationId = startLocation.getLocationId();
            System.out.println("Created starting location at center: " + startingLocationId);
        } else {
            startingLocationId = grid[centerX][centerY].getLocationId();
        }

        // Create connections
        System.out.println("Creating connections between locations...");
        createConnections(grid, width, height);
        System.out.println("Map generation completed successfully!");

        // Get actual shop ID after persistence
        Long actualShopId = shopLocation.getLocationId();

        // Save world state
        GameWorldState worldState = new GameWorldState();
        worldState.setStartingLocationId(startingLocationId);
        worldState.setShopLocationId(actualShopId);
        worldState.setDangerAreaLocationId(null); // Not used in your game
        worldState.setCreatedAt(LocalDateTime.now());
        worldStateRepository.save(worldState);

        // Log actual IDs after persistence
        System.out.println("World state saved: " +
                "\n  Start: " + startingLocationId +
                "\n  Shop: " + actualShopId +
                "\n  Danger: null");
    }

    private LocationTemplate getRandomTemplate(List<LocationTemplate> templates) {
        List<LocationTemplate> available = templates.stream()
                .filter(t -> t.getMaxInstances() == -1 || t.getCurrentInstances() < t.getMaxInstances())
                .toList();

        if (available.isEmpty()) {
            // Fallback to any template if none available
            return templates.get(random.nextInt(templates.size()));
        }

        int totalWeight = available.stream().mapToInt(LocationTemplate::getWeight).sum();
        int randomWeight = random.nextInt(totalWeight);
        int currentWeight = 0;

        for (LocationTemplate template : available) {
            currentWeight += template.getWeight();
            if (randomWeight < currentWeight) {
                template.setCurrentInstances(template.getCurrentInstances() + 1);
                return template;
            }
        }
        return available.getFirst();
    }

    public Long getStartingLocationId() {
        return worldStateRepository.findTopByOrderByCreatedAtDesc()
                .map(GameWorldState::getStartingLocationId)
                .orElse(null);
    }

    public Long getShopLocationId() {
        return worldStateRepository.findTopByOrderByCreatedAtDesc()
                .map(GameWorldState::getShopLocationId)
                .orElse(null);
    }

    public Long getDangerAreaLocationId() {
        return worldStateRepository.findTopByOrderByCreatedAtDesc()
                .map(GameWorldState::getDangerAreaLocationId)
                .orElse(null);
    }

    private Location createLocationFromTemplate(LocationTemplate template) {
        if (template.getPossibleDescriptions() == null || template.getPossibleDescriptions().isEmpty()) {
            throw new IllegalStateException("No descriptions available for template: " + template.getType());
        }
        String description = template.getPossibleDescriptions()
                .get(random.nextInt(template.getPossibleDescriptions().size()));
        Location location = new Location();
        location.setDescription(description);
        return location;
    }

    private long generateLocationId() {
        return System.currentTimeMillis() + random.nextInt(1000);
    }

    private void createConnections(Location[][] grid, int width, int height) {
        List<Exit> exitsToSave = new ArrayList<>();
        String[] directions = {"N", "S", "E", "W"};
        int[][] deltas = {{0, -1}, {0, 1}, {1, 0}, {-1, 0}};

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (grid[x][y] != null) {
                    Location current = grid[x][y];

                    for (int i = 0; i < 4; i++) {
                        int newX = x + deltas[i][0];
                        int newY = y + deltas[i][1];

                        // Check if neighbor exists
                        if (newX >= 0 && newX < width && newY >= 0 && newY < height) {
                            Location neighbor = grid[newX][newY];
                            if (neighbor != null) {
                                String dir = directions[i];
                                String opposite = directions[i ^ 1]; // 0->1, 1->0, 2->3, 3->2

                                // Only create if doesn't exist
                                if (!exitExists(current.getLocationId(), dir)) {
                                    exitsToSave.add(new Exit(
                                            current.getLocationId(),
                                            dir,
                                            neighbor.getLocationId()
                                    ));

                                    exitsToSave.add(new Exit(
                                            neighbor.getLocationId(),
                                            opposite,
                                            current.getLocationId()
                                    ));
                                }
                            }
                        }
                    }
                }
            }
        }

        // Save exits
        System.out.println("Saving " + exitsToSave.size() + " exits...");
        if (!exitsToSave.isEmpty()) {
            exitRepository.saveAll(exitsToSave);
        }
        System.out.println("Exits saved!");
    }

    // Helper to check if exit already exists
    private boolean exitExists(long locationId, String direction) {
        return exitRepository.existsBySourceLocationIdAndDirection(locationId, direction);
    }

    private boolean connectionExists(long locationId, String direction) {
        return exitRepository.findBySourceLocationId(locationId)
                .stream()
                .anyMatch(exit -> exit.getDirection().equals(direction));
    }


    public Optional<Location> getLocationById(long locationId) {
        return locationRepository.findById(locationId);
    }

    public List<Exit> getExitsFromLocation(long locationId) {
        return exitRepository.findBySourceLocationId(locationId);
    }

    public boolean isValidMove(long currentLocationId, String direction) {
        return exitRepository.findBySourceLocationId(currentLocationId)
                .stream()
                .anyMatch(exit -> exit.getDirection().equals(direction));

    }

    public long getDestinationLocationId(long currentLocationId, String direction) {
        return  exitRepository.findBySourceLocationId(currentLocationId)
                .stream()
                .filter(exit -> exit.getDirection().equals(direction))
                .findFirst()
                .map(Exit::getDestinationLocationId)
                .orElseThrow();
    }
}
