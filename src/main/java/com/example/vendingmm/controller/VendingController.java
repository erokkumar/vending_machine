package com.example.vendingmm.controller;

import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Autowired;
import com.example.vendingmm.service.SerialService;

@RestController
@RequestMapping("/api/v1/vend")
public class VendingController {

    @Autowired
    private SerialService service;

    @GetMapping("/{sel}/{amount}")
    public String vend(@PathVariable int sel, @PathVariable int amount) {
        return service.vend(sel, amount);
    }
}
