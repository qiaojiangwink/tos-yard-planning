package com.wink.back.controller;

import com.wink.back.dto.YardBayDTO;
import com.wink.back.service.YardBayService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/yard-bay")
@RequiredArgsConstructor
@CrossOrigin(origins = {"http://localhost:5173", "*"})
public class YardBayController {

    private final YardBayService yardBayService;

    @PostMapping("/save/{yardName}")
    public Map<String, Object> save(@PathVariable String yardName, @RequestBody List<YardBayDTO> bays){
        yardBayService.saveBays(yardName, bays);
        Map<String,Object> resp = new HashMap<>();
        resp.put("success", true);
        return resp;
    }

    @GetMapping("/list/{yardName}")
    public List<YardBayDTO> list(@PathVariable String yardName){
        return yardBayService.listBays(yardName);
    }
}