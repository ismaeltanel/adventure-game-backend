package com.project.adventuregame.service;

import com.project.adventuregame.entity.Item;
import com.project.adventuregame.entity.Location;
import com.project.adventuregame.entity.Player;
import com.project.adventuregame.repository.ItemRepository;
import com.project.adventuregame.repository.LocationRepository;
import com.project.adventuregame.repository.PlayerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class ShopService {
    private final LocationRepository locationRepository;
    private final ItemRepository itemRepository;
    private final PlayerRepository playerRepository;
    private final LocationService locationService;

    @Autowired
    public ShopService(LocationRepository locationRepository,
                       ItemRepository itemRepository,
                       PlayerRepository playerRepository,
                       LocationService locationService) {
        this.locationRepository = locationRepository;
        this.itemRepository = itemRepository;
        this.playerRepository = playerRepository;
        this.locationService = locationService;
    }

    public String buyItem(long playerId) {
        Player player = playerRepository.findById(playerId).orElseThrow();
        Long shopLocationId = locationService.getShopLocationId();

        if (shopLocationId == null || shopLocationId <= 0) {
            return "No shop exists in this world";
        }

        Optional<Location> shopLocationOpt = locationRepository.findById(shopLocationId);
        if (shopLocationOpt.isEmpty()) {
            return "The shop seems to have disappeared!";
        }

        Location shopLocation = shopLocationOpt.get();

        if (!Objects.equals(player.getCurrentLocationId(), shopLocationId)) {
            return "You must be at '" + shopLocation.getDescription() + "' to buy items";
        }

        List<Item> coins = itemRepository.findByPlayerIdAndType(playerId, Item.ItemType.COIN);
        if (coins.isEmpty()) {
            return "Need a coin to buy light";
        }

        Item coin = coins.getFirst();
        itemRepository.delete(coin);

        Item light = new Item("Torch", Item.ItemType.LIGHT_SOURCE,
                null, "A wooden torch", playerId, null);
        itemRepository.save(light);

        return "Successfully bought " + light.getName();
    }
}
