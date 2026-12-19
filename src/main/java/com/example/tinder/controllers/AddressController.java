package com.example.tinder.controllers;

import com.example.tinder.dto.address.LocationDTO;
import com.example.tinder.services.AddressService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/address")
@RequiredArgsConstructor
public class AddressController {

    private final AddressService addressService;

    @GetMapping("/getAllProvince")
    public LocationDTO getAllProvince() {
        return addressService.getAllProvince();
    }

    @GetMapping("/getAllDistrict")
    public LocationDTO getAllDistrict(@RequestParam String idProvince,
                                      @RequestParam(defaultValue = "") String query) {
        return addressService.getAllDistrict(idProvince, query);
    }

    @GetMapping("/getAllWard")
    public LocationDTO getAllWard(@RequestParam String districtId,
                                  @RequestParam(defaultValue = "") String query) {
        return addressService.getAllWard(districtId, query);
    }
}
