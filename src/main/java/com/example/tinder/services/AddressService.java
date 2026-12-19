package com.example.tinder.services;

import com.example.tinder.dto.address.LocationDTO;

public interface AddressService {

    LocationDTO getAllProvince();

    LocationDTO getAllDistrict(String provinceId, String query);

    LocationDTO getAllWard(String districtId, String query);
}
