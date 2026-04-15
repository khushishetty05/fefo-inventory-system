package com.fefo.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * PageController
 * ─────────────────────────────────────────────────────────────────
 * Serves HTML pages (as opposed to JSON API responses).
 *
 * Uses @Controller (not @RestController) so that return values
 * are treated as view names / redirects rather than JSON bodies.
 *
 * Mappings:
 *   GET /       → redirect to /index.html (the dashboard)
 *   GET /login  → forward to the static login.html page
 */
@Controller
public class PageController {

    /**
     * Root URL → redirect to the dashboard.
     * Spring Security will intercept this redirect and send
     * unauthenticated users to /login instead.
     */
    @GetMapping("/")
    public String root() {
        return "redirect:/index.html";
    }

    /**
     * Login page.
     * Returns a forward to the static login.html file so that
     * Spring Security can use /login as the custom login page URL.
     *
     * "forward:" keeps the URL as /login in the browser's address bar
     * while serving the content of /login.html from the static folder.
     */
    @GetMapping("/login")
    public String loginPage() {
        return "forward:/login.html";
    }
}
