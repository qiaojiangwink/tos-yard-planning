package com.wink.back.service;

import com.wink.back.dto.YardBayDTO;
import com.wink.back.entity.YardBay;
import com.wink.back.mapper.YardBayMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class YardBayService {
    private final YardBayMapper yardBayMapper;

    public void saveBays(String yardName, List<YardBayDTO> bays){
        // 覆盖式保存：先删后插
        yardBayMapper.deleteByYard(yardName);
        if (bays == null) return;
        for (YardBayDTO dto : bays){
            YardBay y = new YardBay();
            y.setYardName(yardName);
            y.setBayNo(dto.getBayNo());
            y.setRows(dto.getRows());
            y.setCols(dto.getCols());
            y.setTiers(dto.getTiers());
            yardBayMapper.insert(y);
        }
    }

    public List<YardBayDTO> listBays(String yardName){
        List<YardBay> list = yardBayMapper.selectByYard(yardName);
        List<YardBayDTO> out = new ArrayList<>();
        for (YardBay y : list){
            YardBayDTO d = new YardBayDTO();
            d.setYardName(y.getYardName());
            d.setBayNo(y.getBayNo());
            d.setRows(y.getRows());
            d.setCols(y.getCols());
            d.setTiers(y.getTiers());
            out.add(d);
        }
        return out;
    }
}