package com.wink.back.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wink.back.entity.YardDesignLayout;
import com.wink.back.mapper.YardDesignLayoutMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class YardDesignLayoutService {
    private final YardDesignLayoutMapper mapper;
    private final ObjectMapper objectMapper;

    public YardDesignLayoutService(YardDesignLayoutMapper mapper, ObjectMapper objectMapper) {
        this.mapper = mapper;
        this.objectMapper = objectMapper;
    }

    public List<YardDesignLayout> listAll(){
        return mapper.selectAll();
    }

    public YardDesignLayout getByName(String designName){
        return mapper.selectByName(designName);
    }

    public void saveOrUpdate(String designName, String description, Object layoutData, String createdBy){
        String json;
        try {
            json = (layoutData instanceof String) ? (String) layoutData : objectMapper.writeValueAsString(layoutData);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("布局数据序列化失败", e);
        }
        YardDesignLayout exist = mapper.selectByName(designName);
        if (exist == null){
            YardDesignLayout layout = new YardDesignLayout(designName, description, json, createdBy);
            mapper.insert(layout);
        } else {
            exist.setDescription(description);
            exist.setLayoutData(json);
            exist.setCreatedBy(createdBy);
            mapper.update(exist);
        }
    }

    public void rename(String oldName, String newName){
        if (oldName == null || newName == null || oldName.trim().isEmpty() || newName.trim().isEmpty()) {
            throw new IllegalArgumentException("名称不能为空");
        }
        // 若新名称已存在，可以抛错或覆盖；这里先简单抛错，避免误覆盖
        YardDesignLayout exist = mapper.selectByName(newName);
        if (exist != null) {
            throw new RuntimeException("新名称已存在");
        }
        mapper.rename(oldName, newName);
    }
}