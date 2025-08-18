package com.wink.back.controller;

import com.wink.back.entity.YardDesignLayout;
import com.wink.back.service.YardDesignLayoutService;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/yard-design")
public class YardDesignLayoutController {

    private final YardDesignLayoutService service;

    public YardDesignLayoutController(YardDesignLayoutService service) {
        this.service = service;
    }

    @PostMapping("/save")
    public Map<String, Object> save(@RequestBody Map<String, Object> body){
        String name = (String) body.getOrDefault("name", "未命名布局");
        String description = (String) body.getOrDefault("description", "");
        Object layout = body.get("layout");
        String createdBy = (String) body.getOrDefault("createdBy", "system");
        service.saveOrUpdate(name, description, layout, createdBy);
        Map<String, Object> res = new HashMap<>();
        res.put("success", true);
        return res;
    }

    @GetMapping("/list")
    public List<YardDesignLayout> list(){
        return service.listAll();
    }

    @GetMapping("/get")
    public YardDesignLayout get(@RequestParam("name") String name){
        return service.getByName(name);
    }

    @PostMapping("/rename")
    public Map<String, Object> rename(@RequestBody Map<String, String> body){
        String oldName = body.get("oldName");
        String newName = body.get("newName");
        service.rename(oldName, newName);
        Map<String, Object> res = new HashMap<>();
        res.put("success", true);
        return res;
    }
}