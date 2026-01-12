package com.campost.dmp.referentiel.controller;


import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.campost.dmp.referentiel.entity.AppMenu;
import com.campost.dmp.referentiel.repository.AppMenuRepository;

import java.util.List;

@RestController
@RequestMapping("/api/menus")
public class MenusController {
    private final AppMenuRepository repo;

    public MenusController(AppMenuRepository repo) { this.repo = repo; }

    @GetMapping
    public List<AppMenu> list() { return repo.findAll(); }
}
