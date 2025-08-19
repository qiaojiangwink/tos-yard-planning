package com.wink.back.controller;

import com.wink.back.entity.YardPlanRegion;
import com.wink.back.service.YardPlanRegionService;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/yard-plan")
@CrossOrigin(origins = "http://localhost:5173")
 public class YardPlanRegionController {

    private final YardPlanRegionService service;

    public YardPlanRegionController(YardPlanRegionService service) {
        this.service = service;
    }

    @PostMapping("/save")
    public Map<String, Object> save(@RequestBody YardPlanRegion region){
        service.save(region);
        Map<String, Object> res = new HashMap<>();
        res.put("success", true);
        return res;
    }

    @GetMapping("/list")
    public List<YardPlanRegion> list(@RequestParam("designId") String designId){
        return service.listByDesign(designId);
    }

    @DeleteMapping("/delete")
    public Map<String, Object> delete(@RequestParam("id") Long id){
        service.delete(id);
        Map<String, Object> res = new HashMap<>();
        res.put("success", true);
        return res;
    }
}