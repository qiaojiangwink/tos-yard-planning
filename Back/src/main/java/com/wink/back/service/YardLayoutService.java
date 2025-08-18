package com.wink.back.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wink.back.dto.YardLayoutDTO;
import com.wink.back.entity.YardLayout;
import com.wink.back.mapper.YardLayoutMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class YardLayoutService {
    @Autowired
    private YardLayoutMapper mapper;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Transactional
    public void save(YardLayoutDTO dto) {
        YardLayout existed = mapper.selectByName(dto.getYardName());
        YardLayout e = new YardLayout();
        e.setYardName(dto.getYardName());
        e.setRows(dto.getRows());
        e.setCols(dto.getCols());
        e.setTiers(dto.getTiers());
        e.setCellSize(dto.getCellSize());
        e.setViewMode(dto.getViewMode());
        try {
            e.setActive(objectMapper.writeValueAsString(dto.getActive() == null ? Collections.emptyList() : dto.getActive()));
            e.setBlocked(objectMapper.writeValueAsString(dto.getBlocked() == null ? Collections.emptyList() : dto.getBlocked()));
        } catch (JsonProcessingException ex) {
            throw new RuntimeException(ex);
        }
        if (existed == null) mapper.insert(e); else mapper.updateByName(e);
    }

    public YardLayoutDTO get(String yardName) {
        YardLayout e = mapper.selectByName(yardName);
        if (e == null) return null;
        return toDTO(e);
    }

    public List<YardLayoutDTO> list() {
        return mapper.selectAll().stream().map(this::toDTO).collect(Collectors.toList());
    }

    private YardLayoutDTO toDTO(YardLayout e) {
        YardLayoutDTO d = new YardLayoutDTO();
        d.setYardName(e.getYardName());
        d.setRows(e.getRows());
        d.setCols(e.getCols());
        d.setTiers(e.getTiers());
        d.setCellSize(e.getCellSize());
        d.setViewMode(e.getViewMode());
        try {
            d.setActive(objectMapper.readValue(e.getActive() == null ? "[]" : e.getActive(), objectMapper.getTypeFactory().constructCollectionType(java.util.List.class, String.class)));
            d.setBlocked(objectMapper.readValue(e.getBlocked() == null ? "[]" : e.getBlocked(), objectMapper.getTypeFactory().constructCollectionType(java.util.List.class, String.class)));
        } catch (IOException ex) {
            throw new RuntimeException(ex);
        }
        return d;
    }
}