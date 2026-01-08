package com.example.vendingmm.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

@Controller
@ConditionalOnProperty(name = "vending.mode", havingValue = "server")
public class PageController {

    @GetMapping("/")
    public String home() {
        return "vending"; // vending.html
    }
}
