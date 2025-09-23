package com.project.adventuregame.service;

import com.project.adventuregame.entity.Enemy;
import com.project.adventuregame.entity.Item;
import com.project.adventuregame.entity.Location;
import com.project.adventuregame.entity.Player;
import com.project.adventuregame.repository.*;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class GameService {

    @Autowired
    private LocationService locationService;

    @Autowired
    private PlayerRepository playerRepository;

    @Autowired
    private ItemService itemService;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private EnemyService enemyService;

    @Autowired
    private GameWorldStateRepository worldStateRepository;

    @Autowired
    private EnemyRepository enemyRepository;

    @Autowired
    private LocationRepository locationRepository;

    @Autowired
    private ExitRepository exitRepository;

    public Player startNewGame(String playerName) {
        Long startingLocationId = locationService.getStartingLocationId();
        Player player = new Player(playerName,startingLocationId,1);
        return playerRepository.save(player);
    }

    public String movePlayer(Long playerId, String direction) {
        direction = direction.toUpperCase();
        Player player = playerRepository.findById(playerId).orElseThrow();

        if(locationService.isValidMove(player.getCurrentLocationId(), direction)){
            long destination = locationService.getDestinationLocationId(player.getCurrentLocationId(), direction);
            List<Enemy> enemies = enemyService.getEnemiesFromLocation(destination);

            if(!enemies.isEmpty()) {
                if (!player.isWarning()) {
                    player.setWarning(true);
                    playerRepository.save(player);
                    return "There's an enemy ahead. Do you want to continue?";
                } else {
                    player.setWarning(false);
                    playerRepository.save(player);
                }

                return enemyService.enemyEncounter(playerId, enemies.getFirst().getId());
            }

            Long dangerAreaId = locationService.getDangerAreaLocationId();
            if(dangerAreaId != null && destination == dangerAreaId) {

                List<Item> inventory = itemService.getItemsFromPlayer(playerId);
                boolean hasLight = inventory.stream()
                        .anyMatch(item -> item.getType().equals(Item.ItemType.LIGHT_SOURCE));

                if (!hasLight) {
                    if (!player.isWarning()) {
                        player.setWarning(true);
                        playerRepository.save(player);
                        return "Are you sure you want to continue without a light? Click again to continue.";
                    } else {
                        player.setWarning(false);
                        playerRepository.save(player);
                    }
                }

                String result = dangerAreaEntry(playerId);
                if(result.contains("died")) {
                    return result;
                }

                player.setCurrentLocationId(destination);
                playerRepository.save(player);
                return result;
            }



            player.setCurrentLocationId(destination);
            playerRepository.save(player);
            return locationService.getLocationById(destination)
                    .map(Location::getDescription)
                    .orElse("Location not found");
        }else {
            return "You cannot go in that direction";
        }

    }

    public boolean isPlayerAtShop(long playerId) {
        Player player = playerRepository.findById(playerId).orElseThrow();
        Long shopLocationId = locationService.getShopLocationId();

        if (shopLocationId == null) {
            return false;
        }

        return player.getCurrentLocationId().equals(shopLocationId);
    }

    public String dangerAreaEntry(long playerId) {
        List<Item> inventory = itemService.getItemsFromPlayer(playerId);


        boolean hasLight = inventory
                .stream()
                .anyMatch(item -> item.getType().equals(Item.ItemType.LIGHT_SOURCE));

        if(!hasLight) {
            if(Math.random() < 0.95) {
                return "You fell into a chasm and died!";
            }
            return "It's dark and you can't see anything";
        }

        return "You found a hidden treasure!";

    }

    @Transactional
    public String resetGame(long playerId) {
        Player player = playerRepository.findById(playerId).orElseThrow();

        // Clear existing state
        itemRepository.deleteAll();
        enemyRepository.deleteAll();
        locationRepository.deleteAll();
        exitRepository.deleteAll();
        worldStateRepository.deleteAll();

        // Generate new map
        locationService.generateRandomMap(15, 15);

        // Get new starting location
        Long startingLocationId = locationService.getStartingLocationId();
        if (startingLocationId != null) {
            player.setCurrentLocationId(startingLocationId);
            playerRepository.save(player);
        }

        // Initialize enemies and items
        enemyService.initializeEnemies();
        placeInitialCoin();  // Initialize coins here

        return "Game reset successfully with new map";
    }

    public void placeInitialCoin() {
        List<Location> allLocations = locationRepository.findAll();

        if (!allLocations.isEmpty()) {
            // Place coins in 20% of locations
            int coinsToPlace = Math.max(1, allLocations.size() / 5);
            Random random = new Random();

            for (int i = 0; i < coinsToPlace; i++) {
                Location randomLocation = allLocations.get(random.nextInt(allLocations.size()));
                Item coin = new Item("Coin", Item.ItemType.COIN, null, "a gold coin", null, randomLocation.getLocationId());
                itemRepository.save(coin);
            }
            System.out.println("Placed " + coinsToPlace + " coins in the world");
        }
    }

    public Map<String, Object> getCurrentPlayerLocation(Long playerId) {
        Player player = playerRepository.findById(playerId).orElseThrow();
        Optional<Location> locationOpt = locationRepository.findById(player.getCurrentLocationId());
        String description = "Location not found";
        boolean atShop = false;

        if (locationOpt.isPresent()) {
            Location location = locationOpt.get();
            description = location.getDescription();

            // Get shop location from world state
            Long shopLocationId = locationService.getShopLocationId();
            if (shopLocationId != null && shopLocationId > 0) {
                atShop = Objects.equals(location.getLocationId(), shopLocationId);
            }
        }

        Map<String, Object> response = new HashMap<>();
        response.put("locationId", player.getCurrentLocationId());
        response.put("description", description);
        response.put("atShop", atShop);
        return response;
    }

    public Optional<Player> getPlayerById(Long playerId) {
        return playerRepository.findById(playerId);
    }


}
