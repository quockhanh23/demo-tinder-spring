package com.example.tinder.controllers;

import com.example.tinder.common.AddressConstants;
import com.example.tinder.dto.address.LocationDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

@RestController
@CrossOrigin("*")
@RequestMapping("/api/address")
@RequiredArgsConstructor
public class AddressController {

    private final RestTemplate restTemplate;

    @GetMapping("/getAllProvince")
    public LocationDTO getAllProvince() {
        return restTemplate.getForObject(AddressConstants.ADDRESS_DOMAIN + "/provinces?page=0&size=1000", LocationDTO.class);
    }

    @GetMapping("/getAllDistrict")
    public LocationDTO getAllDistrict(@RequestParam String idProvince,
                                      @RequestParam(defaultValue = "") String query) {
        return getLocation(AddressConstants.ADDRESS_DOMAIN + "/districts/{id}?page=0&size=1000", idProvince, query);
    }

    @GetMapping("/getAllWard")
    public LocationDTO getAllWard(@RequestParam String districtId,
                                  @RequestParam(defaultValue = "") String query) {
        return getLocation(AddressConstants.ADDRESS_DOMAIN + "/wards/{id}?page=0&size=1000", districtId, query);
    }

    // Chỉ thêm "&query=" khi người dùng có nhập từ khoá
    private LocationDTO getLocation(String url, String id, String query) {
        if (query.isBlank()) {
            return restTemplate.getForObject(url, LocationDTO.class, id);
        }
        return restTemplate.getForObject(url + "&query={q}", LocationDTO.class, id, query);
    }
}
