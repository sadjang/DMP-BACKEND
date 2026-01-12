package com.campost.dmp.config;

import com.campost.dmp.referentiel.entity.AppMenu;
import com.campost.dmp.referentiel.entity.Groupe;
import com.campost.dmp.referentiel.entity.GroupePermission;
import com.campost.dmp.referentiel.repository.AppMenuRepository;
import com.campost.dmp.referentiel.repository.GroupePermissionRepository;
import com.campost.dmp.referentiel.repository.GroupeRepository;
import com.campost.dmp.security.annotation.MenuCode;
import com.campost.dmp.security.service.MenuRegistryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.*;

@Component
public class AutoPermissionRegistrar implements ApplicationListener<ContextRefreshedEvent> {
    private static final Logger log = LoggerFactory.getLogger(AutoPermissionRegistrar.class);

    private final RequestMappingHandlerMapping mappings;
    private final MenuRegistryService menuRegistry;
    private final GroupeRepository groupeRepository;
    private final AppMenuRepository appMenuRepository;
    private final GroupePermissionRepository gpRepository;

    public AutoPermissionRegistrar(RequestMappingHandlerMapping mappings,
                                   MenuRegistryService menuRegistry,
                                   GroupeRepository groupeRepository,
                                   AppMenuRepository appMenuRepository,
                                   GroupePermissionRepository gpRepository) {
        this.mappings = mappings;
        this.menuRegistry = menuRegistry;
        this.groupeRepository = groupeRepository;
        this.appMenuRepository = appMenuRepository;
        this.gpRepository = gpRepository;
    }

    @Override
    public void onApplicationEvent(ContextRefreshedEvent event) {
        try {
            Set<String> discoveredMenuCodes = new HashSet<>();
            Map<RequestMappingInfo, HandlerMethod> handlerMethods = mappings.getHandlerMethods();
            for (Map.Entry<RequestMappingInfo, HandlerMethod> e : handlerMethods.entrySet()) {
                HandlerMethod hm = e.getValue();
                String menuCode = extractMenuCode(hm, e.getKey());
                if (menuCode == null || menuCode.isBlank()) continue;
                discoveredMenuCodes.add(menuCode);
            }
            // ensure menus
            for (String code : discoveredMenuCodes) {
                AppMenu m = menuRegistry.ensureMenu(code, humanize(code));
            }
            // grant all to ADMIN
            groupeRepository.findByCode("ADMIN").ifPresent(admin -> grantAllToGroup(admin));
            log.info("AutoPermissionRegistrar: registered menus {}", discoveredMenuCodes);
        } catch (Exception ex) {
            log.warn("AutoPermissionRegistrar failed: {}: {}", ex.getClass().getSimpleName(), ex.getMessage());
        }
    }

    private String extractMenuCode(HandlerMethod hm, RequestMappingInfo info) {
        // 1) From annotation on controller
        MenuCode mc = hm.getBeanType().getAnnotation(MenuCode.class);
        if (mc != null && mc.value() != null && !mc.value().isBlank()) return mc.value().trim();
        // 2) From first path segment of /api/<segment>
        Set<String> patterns = info.getPatternValues();
        if (patterns == null || patterns.isEmpty()) return null;
        for (String p : patterns) {
            if (p == null) continue;
            String s = p;
            if (!s.startsWith("/")) s = "/" + s;
            if (!s.startsWith("/api/")) continue;
            String rest = s.substring("/api/".length());
            String first = rest.split("/", 2)[0];
            if (first == null || first.isBlank()) continue;
            // normalize to code style
            return first.toUpperCase().replace('-', '_');
        }
        return null;
    }

    private void grantAllToGroup(Groupe g) {
        List<AppMenu> all = appMenuRepository.findAll();
        List<GroupePermission> toSave = new ArrayList<>();
        for (AppMenu m : all) {
            GroupePermission gp = gpRepository.findByGroupeAndMenu(g, m).orElseGet(() -> {
                GroupePermission x = new GroupePermission();
                x.setGroupe(g);
                x.setMenu(m);
                return x;
            });
            gp.setCanView(true);
            gp.setCanAdd(true);
            gp.setCanEdit(true);
            gp.setCanDelete(true);
            gp.setCanValidate(true);
            gp.setCanPrint(true);
            toSave.add(gp);
        }
        if (!toSave.isEmpty()) gpRepository.saveAll(toSave);
    }

    private String humanize(String code) {
        try {
            return Arrays.stream(code.split("[_-]"))
                    .filter(s -> !s.isBlank())
                    .map(s -> s.substring(0,1).toUpperCase() + s.substring(1).toLowerCase())
                    .reduce((a,b) -> a + " " + b)
                    .orElse(code);
        } catch (Exception ignored) { return code; }
    }
}
