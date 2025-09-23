package com.project.adventuregame.service;

import com.project.adventuregame.entity.Item;
import com.project.adventuregame.entity.Location;
import com.project.adventuregame.entity.Player;
import com.project.adventuregame.repository.ItemRepository;
import com.project.adventuregame.repository.LocationRepository;
import com.project.adventuregame.repository.PlayerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Random;

@Service
public class ItemService {

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private PlayerRepository playerRepository;

    @Autowired
    private LocationRepository locationRepository;

    public List<Item> getItemsFromLocation(Long locationId) {
        return itemRepository.findByLocationId(locationId);
    }

    public List<Item> getItemsFromPlayer(Long playerId) {
        return itemRepository.findByPlayerId(playerId);
    }

    public String pickUpItems(long itemId, long playerId) {
        Item item = itemRepository.findById(itemId).orElseThrow();
        if(item.getLocationId() != null && item.getPlayerId() == null) {
            item.setLocationId(null);
            item.setPlayerId(playerId);
            itemRepository.save(item);
            return "Picked up " + item.getName();
        }
        return item.getName() + " not available";
    }

    public String dropItems(long itemId, long playerId) {
        Item item = itemRepository.findById(itemId).orElseThrow();
        Player player = playerRepository.findById(playerId).orElseThrow();

        if(item.getLocationId() == null && item.getPlayerId().equals(playerId)) {
            item.setLocationId((long) player.getCurrentLocationId());
            item.setPlayerId(null);
            itemRepository.save(item);
            return "Dropped " + item.getName();
        }
        return item.getName() + " can't be dropped";
    }

}
