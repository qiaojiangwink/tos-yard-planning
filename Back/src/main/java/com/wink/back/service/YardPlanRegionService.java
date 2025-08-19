package com.wink.back.service;

import com.wink.back.entity.YardPlanRegion;
import com.wink.back.mapper.YardPlanRegionMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class YardPlanRegionService {

    private final YardPlanRegionMapper mapper;

    public YardPlanRegionService(YardPlanRegionMapper mapper) {
        this.mapper = mapper;
    }

    public void save(YardPlanRegion region){
        if (region.getId() == null){
            mapper.insert(region);
        }else{
            mapper.update(region);
        }
    }

    public List<YardPlanRegion> listByDesign(String designId){
        return mapper.listByDesign(designId);
    }

    public void delete(Long id){
        mapper.delete(id);
    }
}