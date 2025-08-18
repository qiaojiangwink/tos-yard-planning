package com.wink.back.controller;

import com.wink.back.dto.YardLayoutDTO;
import com.wink.back.entity.YardLayout;
import com.wink.back.service.YardLayoutService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/yard-layout")
public class YardLayoutController {

    @Autowired
    private YardLayoutService yardLayoutService;

    @PostMapping("/save")
    public boolean save(@RequestBody YardLayoutDTO dto) {
        yardLayoutService.save(dto);
        return true;
    }

    @GetMapping("/get")
    public YardLayoutDTO get(@RequestParam("name") String yardName) {
        return yardLayoutService.get(yardName);
    }

    @GetMapping("/list")
    public List<YardLayoutDTO> list() {
        return yardLayoutService.list();
    }
}