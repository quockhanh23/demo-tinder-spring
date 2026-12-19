package com.example.tinder.services.impl;

import com.example.tinder.dto.address.DataLocation;
import com.example.tinder.dto.address.LocationDTO;
import com.example.tinder.services.AddressService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.text.Normalizer;
import java.util.*;

/**
 * Danh sách tỉnh / huyện / xã Việt Nam (mã theo Tổng cục Thống kê: tỉnh 2 số, huyện 3 số, xã 5 số).
 * Dữ liệu lưu sẵn trong resources/address/vn-units.json và nạp 1 lần lúc khởi động,
 * không gọi dịch vụ bên ngoài (dịch vụ cũ open.oapi.vn đã ngừng hoạt động).
 * Nguồn: provinces.open-api.vn (bản v1, trước đợt sắp xếp đơn vị hành chính 2025).
 */
@Slf4j
@Service
public class AddressServiceImpl implements AddressService {

    private static final String DATA_FILE = "address/vn-units.json";

    private final List<DataLocation> provinces = new ArrayList<>();
    private final Map<String, List<DataLocation>> districtsByProvince = new HashMap<>();
    private final Map<String, List<DataLocation>> wardsByDistrict = new HashMap<>();

    public AddressServiceImpl(ObjectMapper objectMapper) {
        try (InputStream in = new ClassPathResource(DATA_FILE).getInputStream()) {
            int wardCount = 0;
            for (JsonNode p : objectMapper.readTree(in)) {
                String provinceId = p.get("id").asText();
                provinces.add(location(p, null, null));
                List<DataLocation> districts = new ArrayList<>();
                for (JsonNode d : p.get("districts")) {
                    String districtId = d.get("id").asText();
                    districts.add(location(d, provinceId, null));
                    List<DataLocation> wards = new ArrayList<>();
                    for (JsonNode w : d.get("wards")) {
                        wards.add(location(w, provinceId, districtId));
                    }
                    wardsByDistrict.put(districtId, List.copyOf(wards));
                    wardCount += wards.size();
                }
                districtsByProvince.put(provinceId, List.copyOf(districts));
            }
            log.info("Đã nạp {} tỉnh, {} huyện, {} xã", provinces.size(), wardsByDistrict.size(), wardCount);
        } catch (IOException e) {
            throw new UncheckedIOException("Không đọc được dữ liệu địa chỉ " + DATA_FILE, e);
        }
    }

    @Override
    public LocationDTO getAllProvince() {
        return response(provinces, null);
    }

    @Override
    public LocationDTO getAllDistrict(String provinceId, String query) {
        return response(districtsByProvince.getOrDefault(provinceId, List.of()), query);
    }

    @Override
    public LocationDTO getAllWard(String districtId, String query) {
        return response(wardsByDistrict.getOrDefault(districtId, List.of()), query);
    }

    private static DataLocation location(JsonNode node, String provinceId, String districtId) {
        String name = node.get("name").asText();
        DataLocation location = new DataLocation();
        location.setId(node.get("id").asText());
        location.setName(name);
        location.setProvinceId(provinceId);
        location.setDistrictId(districtId);
        location.setSlug(normalize(name));
        return location;
    }

    // Tìm theo từ khoá không phân biệt hoa thường / có dấu hay không ("cau giay" khớp "Quận Cầu Giấy")
    private static LocationDTO response(List<DataLocation> list, String query) {
        List<DataLocation> data = list;
        if (query != null && !query.isBlank()) {
            String q = normalize(query);
            data = list.stream().filter(l -> l.getSlug().contains(q)).toList();
        }
        return new LocationDTO(data.size(), data, "success", null);
    }

    private static String normalize(String text) {
        String noAccent = Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return noAccent.replace('đ', 'd').replace('Đ', 'D').toLowerCase(Locale.ROOT).trim();
    }
}
